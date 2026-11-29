using System.Security.Cryptography;
using System.Text;
using Npgsql;
using StudentTimetable.Api.Models;

namespace StudentTimetable.Api.Data;

public class PostgresRepository
{
    private readonly string _connectionString;

    public PostgresRepository(IConfiguration config)
    {
        // Hỗ trợ cả DATABASE_URL (chuẩn Render / Railway / Neon / Supabase) lẫn ConnectionStrings:Postgres
        var envUrl = Environment.GetEnvironmentVariable("DATABASE_URL");
        if (!string.IsNullOrWhiteSpace(envUrl))
        {
            _connectionString = ConvertPostgresUriIfNeeded(envUrl.Trim());
        }
        else
        {
            var raw = config.GetConnectionString("Postgres")
                      ?? "Host=localhost;Port=5432;Database=student_timetable;Username=postgres;Password=postgres";
            _connectionString = ConvertPostgresUriIfNeeded(raw.Trim());
        }
    }

    public static string ConvertPostgresUriIfNeeded(string input)
    {
        if (!input.StartsWith("postgres://", StringComparison.OrdinalIgnoreCase) &&
            !input.StartsWith("postgresql://", StringComparison.OrdinalIgnoreCase))
        {
            return input;
        }

        var uri = new Uri(input);
        var userInfo = uri.UserInfo.Split(':', 2);
        var username = Uri.UnescapeDataString(userInfo[0]);
        var password = userInfo.Length > 1 ? Uri.UnescapeDataString(userInfo[1]) : "";
        var db = uri.AbsolutePath.Trim('/');
        var port = uri.Port > 0 ? uri.Port : 5432;

        var builder = new NpgsqlConnectionStringBuilder
        {
            Host = uri.Host,
            Port = port,
            Database = db,
            Username = username,
            Password = password,
            SslMode = uri.Host.Equals("localhost", StringComparison.OrdinalIgnoreCase)
                ? SslMode.Prefer
                : SslMode.Require
        };
        return builder.ConnectionString;
    }

    public static string Sha256(string raw)
    {
        var bytes = SHA256.HashData(Encoding.UTF8.GetBytes(raw ?? ""));
        return Convert.ToHexString(bytes).ToLowerInvariant();
    }

    private async Task EnsureDatabaseExistsAsync()
    {
        try
        {
            var csb = new NpgsqlConnectionStringBuilder(_connectionString);
            var targetDb = csb.Database;
            if (string.IsNullOrWhiteSpace(targetDb) ||
                targetDb.Equals("postgres", StringComparison.OrdinalIgnoreCase))
            {
                return;
            }

            var adminCsb = new NpgsqlConnectionStringBuilder(_connectionString)
            {
                Database = "postgres"
            };

            await using var adminConn = new NpgsqlConnection(adminCsb.ConnectionString);
            await adminConn.OpenAsync();

            await using var checkCmd = new NpgsqlCommand("SELECT 1 FROM pg_database WHERE datname = @db;", adminConn);
            checkCmd.Parameters.AddWithValue("db", targetDb);
            var exists = await checkCmd.ExecuteScalarAsync();
            if (exists == null)
            {
                var safeDbName = targetDb.Replace("\"", "\"\"");
                await using var createCmd = new NpgsqlCommand($"CREATE DATABASE \"{safeDbName}\";", adminConn);
                await createCmd.ExecuteNonQueryAsync();
                Console.WriteLine($"[TKB Cấp 2 .NET API] Đã tự động tạo database '{targetDb}' trên OrbStack PostgreSQL!");
            }
        }
        catch (Exception ex)
        {
            Console.WriteLine($"[Thông tin] Bỏ qua bước tự tạo DB mới (sử dụng DB sẵn có): {ex.Message}");
        }
    }

    public async Task InitializeSchemaAsync()
    {
        await EnsureDatabaseExistsAsync();

        await using var conn = new NpgsqlConnection(_connectionString);
        await conn.OpenAsync();

        const string sql = @"
            CREATE SCHEMA IF NOT EXISTS tkb_cap2;

            CREATE TABLE IF NOT EXISTS tkb_cap2.app_users (
                email TEXT PRIMARY KEY,
                full_name TEXT NOT NULL,
                password_hash TEXT NOT NULL,
                class_name TEXT NOT NULL DEFAULT 'Học sinh THCS',
                avatar_base64 TEXT NOT NULL DEFAULT '',
                created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
            );
            ALTER TABLE tkb_cap2.app_users ADD COLUMN IF NOT EXISTS avatar_base64 TEXT NOT NULL DEFAULT '';

            CREATE TABLE IF NOT EXISTS tkb_cap2.subjects (
                id TEXT PRIMARY KEY,
                user_email TEXT NOT NULL REFERENCES tkb_cap2.app_users(email) ON DELETE CASCADE,
                name TEXT NOT NULL,
                code TEXT NOT NULL,
                credits INTEGER NOT NULL DEFAULT 2,
                lecturer TEXT NOT NULL DEFAULT '',
                initials TEXT NOT NULL DEFAULT 'MH',
                color_index INTEGER NOT NULL DEFAULT 0,
                icon_code TEXT NOT NULL DEFAULT 'none',
                updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
            );
            CREATE INDEX IF NOT EXISTS idx_tkb_subjects_user_email ON tkb_cap2.subjects(user_email);

            CREATE TABLE IF NOT EXISTS tkb_cap2.schedules (
                id TEXT PRIMARY KEY,
                user_email TEXT NOT NULL REFERENCES tkb_cap2.app_users(email) ON DELETE CASCADE,
                subject_id TEXT NOT NULL REFERENCES tkb_cap2.subjects(id) ON DELETE CASCADE,
                day_of_week INTEGER NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
                start_time TEXT NOT NULL,
                end_time TEXT NOT NULL,
                room TEXT NOT NULL DEFAULT '',
                note TEXT NOT NULL DEFAULT '',
                reminder_minutes INTEGER NOT NULL DEFAULT 15,
                session_type TEXT NOT NULL DEFAULT 'NORMAL',
                updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
            );
            CREATE INDEX IF NOT EXISTS idx_tkb_schedules_user_email ON tkb_cap2.schedules(user_email);

            CREATE TABLE IF NOT EXISTS tkb_cap2.notifications (
                id TEXT PRIMARY KEY,
                user_email TEXT NOT NULL REFERENCES tkb_cap2.app_users(email) ON DELETE CASCADE,
                title TEXT NOT NULL,
                message TEXT NOT NULL,
                time_ago TEXT NOT NULL DEFAULT 'Vừa xong',
                type INTEGER NOT NULL DEFAULT 0,
                unread BOOLEAN NOT NULL DEFAULT TRUE,
                schedule_id TEXT,
                sort_order BIGINT NOT NULL DEFAULT 0,
                updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
            );
            CREATE INDEX IF NOT EXISTS idx_tkb_notifications_user_email ON tkb_cap2.notifications(user_email);
        ";

        await using var cmd = new NpgsqlCommand(sql, conn);
        await cmd.ExecuteNonQueryAsync();
    }

    public async Task<(int users, int subjects, int schedules)> GetGlobalStatsAsync()
    {
        await using var conn = new NpgsqlConnection(_connectionString);
        await conn.OpenAsync();
        await using var cmd = new NpgsqlCommand(@"
            SELECT
                (SELECT COUNT(*) FROM tkb_cap2.app_users),
                (SELECT COUNT(*) FROM tkb_cap2.subjects),
                (SELECT COUNT(*) FROM tkb_cap2.schedules);", conn);
        await using var r = await cmd.ExecuteReaderAsync();
        if (await r.ReadAsync())
        {
            return (r.GetInt32(0), r.GetInt32(1), r.GetInt32(2));
        }
        return (0, 0, 0);
    }

    public async Task<AccountDataResponse> RegisterAsync(RegisterRequest req)
    {
        var email = (req.Email ?? "").Trim().ToLowerInvariant();
        var fullName = (req.FullName ?? "").Trim();
        var className = string.IsNullOrWhiteSpace(req.ClassName) ? "Học sinh THCS" : req.ClassName.Trim();
        var passHash = Sha256(req.Password ?? "");

        await using var conn = new NpgsqlConnection(_connectionString);
        await conn.OpenAsync();

        await using (var checkCmd = new NpgsqlCommand("SELECT 1 FROM tkb_cap2.app_users WHERE email = @email", conn))
        {
            checkCmd.Parameters.AddWithValue("email", email);
            var exists = await checkCmd.ExecuteScalarAsync();
            if (exists != null)
            {
                return new AccountDataResponse
                {
                    Success = false,
                    Message = "Email này đã được đăng ký trên hệ thống."
                };
            }
        }

        await using (var insCmd = new NpgsqlCommand(@"
            INSERT INTO tkb_cap2.app_users (email, full_name, password_hash, class_name)
            VALUES (@email, @name, @hash, @cls);", conn))
        {
            insCmd.Parameters.AddWithValue("email", email);
            insCmd.Parameters.AddWithValue("name", fullName);
            insCmd.Parameters.AddWithValue("hash", passHash);
            insCmd.Parameters.AddWithValue("cls", className);
            await insCmd.ExecuteNonQueryAsync();
        }

        // Tài khoản mới hoàn toàn trống (0 môn học, 0 thời khóa biểu)
        return new AccountDataResponse
        {
            Success = true,
            Message = "Đăng ký tài khoản thành công",
            Email = email,
            FullName = fullName,
            ClassName = className
        };
    }

    public async Task<AccountDataResponse> LoginAsync(LoginRequest req)
    {
        var email = (req.Email ?? "").Trim().ToLowerInvariant();
        var passHash = Sha256(req.Password ?? "");

        await using var conn = new NpgsqlConnection(_connectionString);
        await conn.OpenAsync();

        string? fullName = null;
        string? className = null;
        string avatarBase64 = "";

        await using (var cmd = new NpgsqlCommand(@"
            SELECT full_name, class_name, COALESCE(avatar_base64, '')
            FROM tkb_cap2.app_users
            WHERE email = @email AND (password_hash = @hash OR password_hash = @raw);", conn))
        {
            cmd.Parameters.AddWithValue("email", email);
            cmd.Parameters.AddWithValue("hash", passHash);
            cmd.Parameters.AddWithValue("raw", req.Password ?? "");
            await using var r = await cmd.ExecuteReaderAsync();
            if (await r.ReadAsync())
            {
                fullName = r.GetString(0);
                className = r.GetString(1);
                avatarBase64 = r.GetString(2);
            }
        }

        if (fullName == null)
        {
            return new AccountDataResponse
            {
                Success = false,
                Message = "Email hoặc mật khẩu không chính xác"
            };
        }

        return await LoadAccountBundleAsync(conn, email, fullName, className ?? "Học sinh THCS", avatarBase64);
    }

    public async Task<AccountDataResponse> SyncAccountAsync(SyncRequest req)
    {
        var email = (req.Email ?? "").Trim().ToLowerInvariant();
        var fullName = string.IsNullOrWhiteSpace(req.FullName) ? "Học sinh" : req.FullName.Trim();
        var className = string.IsNullOrWhiteSpace(req.ClassName) ? "Học sinh THCS" : req.ClassName.Trim();

        await using var conn = new NpgsqlConnection(_connectionString);
        await conn.OpenAsync();
        await using var tx = await conn.BeginTransactionAsync();

        // 1. Đảm bảo user tồn tại (hỗ trợ cả tài khoản tạo lúc Offline đồng bộ lên lần đầu)
        var fallbackHash = Sha256(!string.IsNullOrEmpty(req.Password) ? req.Password : "offline_synced");
        var avatar = req.AvatarBase64 ?? "";
        await using (var userCmd = new NpgsqlCommand(@"
            INSERT INTO tkb_cap2.app_users (email, full_name, password_hash, class_name, avatar_base64, updated_at)
            VALUES (@email, @name, @hash, @cls, @avatar, NOW())
            ON CONFLICT (email) DO UPDATE SET
                full_name = EXCLUDED.full_name,
                class_name = EXCLUDED.class_name,
                avatar_base64 = EXCLUDED.avatar_base64,
                updated_at = NOW();", conn, tx))
        {
            userCmd.Parameters.AddWithValue("email", email);
            userCmd.Parameters.AddWithValue("name", fullName);
            userCmd.Parameters.AddWithValue("hash", fallbackHash);
            userCmd.Parameters.AddWithValue("cls", className);
            userCmd.Parameters.AddWithValue("avatar", avatar);
            await userCmd.ExecuteNonQueryAsync();
        }

        // 2. Thực thi các lệnh xóa đã thực hiện lúc Offline
        foreach (var delNotifId in req.DeletedNotificationIds)
        {
            await using var delCmd = new NpgsqlCommand(
                "DELETE FROM tkb_cap2.notifications WHERE id = @id AND user_email = @email;", conn, tx);
            delCmd.Parameters.AddWithValue("id", delNotifId);
            delCmd.Parameters.AddWithValue("email", email);
            await delCmd.ExecuteNonQueryAsync();
        }

        foreach (var delSchId in req.DeletedScheduleIds)
        {
            await using var delCmd = new NpgsqlCommand(
                "DELETE FROM tkb_cap2.schedules WHERE id = @id AND user_email = @email;", conn, tx);
            delCmd.Parameters.AddWithValue("id", delSchId);
            delCmd.Parameters.AddWithValue("email", email);
            await delCmd.ExecuteNonQueryAsync();
        }

        foreach (var delSubId in req.DeletedSubjectIds)
        {
            await using var delCmd = new NpgsqlCommand(
                "DELETE FROM tkb_cap2.subjects WHERE id = @id AND user_email = @email;", conn, tx);
            delCmd.Parameters.AddWithValue("id", delSubId);
            delCmd.Parameters.AddWithValue("email", email);
            await delCmd.ExecuteNonQueryAsync();
        }

        // 3. Upsert danh sách môn học từ client
        foreach (var s in req.Subjects)
        {
            await using var subCmd = new NpgsqlCommand(@"
                INSERT INTO tkb_cap2.subjects (id, user_email, name, code, credits, lecturer, initials, color_index, icon_code, updated_at)
                VALUES (@id, @email, @name, @code, @credits, @lecturer, @initials, @color, @icon, NOW())
                ON CONFLICT (id) DO UPDATE SET
                    name = EXCLUDED.name,
                    code = EXCLUDED.code,
                    credits = EXCLUDED.credits,
                    lecturer = EXCLUDED.lecturer,
                    initials = EXCLUDED.initials,
                    color_index = EXCLUDED.color_index,
                    icon_code = EXCLUDED.icon_code,
                    updated_at = NOW();", conn, tx);
            subCmd.Parameters.AddWithValue("id", s.Id);
            subCmd.Parameters.AddWithValue("email", email);
            subCmd.Parameters.AddWithValue("name", s.Name ?? "");
            subCmd.Parameters.AddWithValue("code", s.Code ?? "");
            subCmd.Parameters.AddWithValue("credits", s.Credits);
            subCmd.Parameters.AddWithValue("lecturer", s.Lecturer ?? "");
            subCmd.Parameters.AddWithValue("initials", s.Initials ?? "MH");
            subCmd.Parameters.AddWithValue("color", s.ColorIndex);
            subCmd.Parameters.AddWithValue("icon", s.IconCode ?? "none");
            await subCmd.ExecuteNonQueryAsync();
        }

        // 4. Upsert danh sách thời khóa biểu từ client
        foreach (var sch in req.Schedules)
        {
            await using var schCmd = new NpgsqlCommand(@"
                INSERT INTO tkb_cap2.schedules (id, user_email, subject_id, day_of_week, start_time, end_time, room, note, reminder_minutes, session_type, updated_at)
                VALUES (@id, @email, @subId, @day, @start, @end, @room, @note, @rem, @stype, NOW())
                ON CONFLICT (id) DO UPDATE SET
                    subject_id = EXCLUDED.subject_id,
                    day_of_week = EXCLUDED.day_of_week,
                    start_time = EXCLUDED.start_time,
                    end_time = EXCLUDED.end_time,
                    room = EXCLUDED.room,
                    note = EXCLUDED.note,
                    reminder_minutes = EXCLUDED.reminder_minutes,
                    session_type = EXCLUDED.session_type,
                    updated_at = NOW();", conn, tx);
            schCmd.Parameters.AddWithValue("id", sch.Id);
            schCmd.Parameters.AddWithValue("email", email);
            schCmd.Parameters.AddWithValue("subId", sch.SubjectId);
            schCmd.Parameters.AddWithValue("day", sch.DayOfWeek);
            schCmd.Parameters.AddWithValue("start", sch.StartTime ?? "07:00");
            schCmd.Parameters.AddWithValue("end", sch.EndTime ?? "07:45");
            schCmd.Parameters.AddWithValue("room", sch.Room ?? "");
            schCmd.Parameters.AddWithValue("note", sch.Note ?? "");
            schCmd.Parameters.AddWithValue("rem", sch.ReminderMinutes);
            schCmd.Parameters.AddWithValue("stype", sch.SessionType ?? "NORMAL");
            await schCmd.ExecuteNonQueryAsync();
        }

        // 5. Upsert thông báo từ client
        foreach (var n in req.Notifications)
        {
            await using var nCmd = new NpgsqlCommand(@"
                INSERT INTO tkb_cap2.notifications (id, user_email, title, message, time_ago, type, unread, schedule_id, sort_order, updated_at)
                VALUES (@id, @email, @title, @msg, @ago, @type, @unread, @schId, @sort, NOW())
                ON CONFLICT (id) DO UPDATE SET
                    unread = EXCLUDED.unread,
                    updated_at = NOW();", conn, tx);
            nCmd.Parameters.AddWithValue("id", n.Id);
            nCmd.Parameters.AddWithValue("email", email);
            nCmd.Parameters.AddWithValue("title", n.Title ?? "");
            nCmd.Parameters.AddWithValue("msg", n.Message ?? "");
            nCmd.Parameters.AddWithValue("ago", n.TimeAgo ?? "Vừa xong");
            nCmd.Parameters.AddWithValue("type", n.Type);
            nCmd.Parameters.AddWithValue("unread", n.Unread);
            nCmd.Parameters.AddWithValue("schId", (object?)n.ScheduleId ?? DBNull.Value);
            nCmd.Parameters.AddWithValue("sort", n.SortOrder);
            await nCmd.ExecuteNonQueryAsync();
        }

        await tx.CommitAsync();

        // Trả về dữ liệu hợp nhất mới nhất trên PostgreSQL
        return await LoadAccountBundleAsync(conn, email, fullName, className, avatar);
    }

    public async Task ClearAccountDataAsync(string email)
    {
        var cleanEmail = (email ?? "").Trim().ToLowerInvariant();
        await using var conn = new NpgsqlConnection(_connectionString);
        await conn.OpenAsync();
        await using var tx = await conn.BeginTransactionAsync();

        foreach (var table in new[] { "tkb_cap2.notifications", "tkb_cap2.schedules", "tkb_cap2.subjects" })
        {
            await using var cmd = new NpgsqlCommand($"DELETE FROM {table} WHERE user_email = @email;", conn, tx);
            cmd.Parameters.AddWithValue("email", cleanEmail);
            await cmd.ExecuteNonQueryAsync();
        }

        await tx.CommitAsync();
    }

    private static async Task<AccountDataResponse> LoadAccountBundleAsync(
        NpgsqlConnection conn, string email, string fullName, string className, string avatarBase64)
    {
        var res = new AccountDataResponse
        {
            Success = true,
            Message = "Đồng bộ thành công",
            Email = email,
            FullName = fullName,
            ClassName = className,
            AvatarBase64 = avatarBase64 ?? ""
        };

        await using (var subCmd = new NpgsqlCommand(@"
            SELECT id, name, code, credits, lecturer, initials, color_index, icon_code
            FROM tkb_cap2.subjects WHERE user_email = @email ORDER BY updated_at ASC;", conn))
        {
            subCmd.Parameters.AddWithValue("email", email);
            await using var r = await subCmd.ExecuteReaderAsync();
            while (await r.ReadAsync())
            {
                res.Subjects.Add(new SubjectDto
                {
                    Id = r.GetString(0),
                    Name = r.GetString(1),
                    Code = r.GetString(2),
                    Credits = r.GetInt32(3),
                    Lecturer = r.GetString(4),
                    Initials = r.GetString(5),
                    ColorIndex = r.GetInt32(6),
                    IconCode = r.GetString(7)
                });
            }
        }

        await using (var schCmd = new NpgsqlCommand(@"
            SELECT id, subject_id, day_of_week, start_time, end_time, room, note, reminder_minutes, session_type
            FROM tkb_cap2.schedules WHERE user_email = @email ORDER BY start_time ASC;", conn))
        {
            schCmd.Parameters.AddWithValue("email", email);
            await using var r = await schCmd.ExecuteReaderAsync();
            while (await r.ReadAsync())
            {
                res.Schedules.Add(new ScheduleDto
                {
                    Id = r.GetString(0),
                    SubjectId = r.GetString(1),
                    DayOfWeek = r.GetInt32(2),
                    StartTime = r.GetString(3),
                    EndTime = r.GetString(4),
                    Room = r.GetString(5),
                    Note = r.GetString(6),
                    ReminderMinutes = r.GetInt32(7),
                    SessionType = r.GetString(8)
                });
            }
        }

        await using (var nCmd = new NpgsqlCommand(@"
            SELECT id, title, message, time_ago, type, unread, schedule_id, sort_order
            FROM tkb_cap2.notifications WHERE user_email = @email ORDER BY sort_order DESC LIMIT 50;", conn))
        {
            nCmd.Parameters.AddWithValue("email", email);
            await using var r = await nCmd.ExecuteReaderAsync();
            while (await r.ReadAsync())
            {
                res.Notifications.Add(new NotificationDto
                {
                    Id = r.GetString(0),
                    Title = r.GetString(1),
                    Message = r.GetString(2),
                    TimeAgo = r.GetString(3),
                    Type = r.GetInt32(4),
                    Unread = r.GetBoolean(5),
                    ScheduleId = r.IsDBNull(6) ? null : r.GetString(6),
                    SortOrder = r.GetInt64(7)
                });
            }
        }

        return res;
    }
}
