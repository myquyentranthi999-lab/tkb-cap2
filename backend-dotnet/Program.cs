using System.Text.Json;
using StudentTimetable.Api.Data;
using StudentTimetable.Api.Models;
using StudentTimetable.Api.Services;

var builder = WebApplication.CreateBuilder(args);

builder.Services.ConfigureHttpJsonOptions(options =>
{
    options.SerializerOptions.PropertyNamingPolicy = JsonNamingPolicy.CamelCase;
    options.SerializerOptions.PropertyNameCaseInsensitive = true;
});

builder.Services.AddCors(options =>
{
    options.AddDefaultPolicy(policy =>
        policy.AllowAnyOrigin().AllowAnyHeader().AllowAnyMethod());
});

builder.Services.AddSingleton<PostgresRepository>();
builder.Services.AddSingleton<EmailNotificationService>();

var port = Environment.GetEnvironmentVariable("PORT") ?? "5288";
builder.WebHost.UseUrls($"http://0.0.0.0:{port}");

var app = builder.Build();
app.UseCors();

// Tự động khởi tạo bảng PostgreSQL ngay khi API .NET khởi động
var repo = app.Services.GetRequiredService<PostgresRepository>();
try
{
    await repo.InitializeSchemaAsync();
    Console.WriteLine("[TKB Cấp 2 .NET API] Đã kết nối PostgreSQL & kiểm tra đầy đủ 4 bảng tập trung!");
}
catch (Exception ex)
{
    Console.WriteLine($"[CẢNH BÁO] Chưa kết nối được PostgreSQL lúc khởi động: {ex.Message}");
    Console.WriteLine("Hãy kiểm tra chuỗi kết nối trong appsettings.json hoặc biến môi trường DATABASE_URL.");
}

// Trang kiểm tra trực quan trên trình duyệt
app.MapGet("/", async (PostgresRepository db) =>
{
    try
    {
        var (users, subjects, schedules) = await db.GetGlobalStatsAsync();
        return Results.Ok(new
        {
            service = "TKB Cấp 2 — ASP.NET Core Web API",
            database = "PostgreSQL (Connected)",
            totalUsers = users,
            totalSubjects = subjects,
            totalSchedules = schedules,
            endpoints = new[]
            {
                "GET  /api/health",
                "POST /api/auth/register",
                "POST /api/auth/login",
                "POST /api/sync",
                "DELETE /api/sync/clear?email=..."
            }
        });
    }
    catch (Exception ex)
    {
        return Results.Json(new
        {
            service = "TKB Cấp 2 — ASP.NET Core Web API",
            database = "Disconnected",
            error = ex.Message
        }, statusCode: 503);
    }
});

app.MapGet("/api/health", async (PostgresRepository db) =>
{
    try
    {
        var (users, subjects, schedules) = await db.GetGlobalStatsAsync();
        return Results.Ok(new
        {
            success = true,
            status = "online",
            database = "PostgreSQL",
            users,
            subjects,
            schedules
        });
    }
    catch (Exception ex)
    {
        return Results.Json(new { success = false, message = ex.Message }, statusCode: 503);
    }
});

app.MapPost("/api/auth/register", async (RegisterRequest req, PostgresRepository db, EmailNotificationService mailer) =>
{
    if (string.IsNullOrWhiteSpace(req.Email) || string.IsNullOrWhiteSpace(req.FullName) || string.IsNullOrWhiteSpace(req.Password))
    {
        return Results.BadRequest(new AccountDataResponse
        {
            Success = false,
            Message = "Vui lòng nhập đầy đủ họ tên, email và mật khẩu"
        });
    }

    var res = await db.RegisterAsync(req);
    if (res.Success)
    {
        mailer.SendRegisterNotificationInBackground(res.Email, res.FullName);
        return Results.Ok(res);
    }
    return Results.Conflict(res);
});

app.MapPost("/api/auth/login", async (LoginRequest req, PostgresRepository db, EmailNotificationService mailer) =>
{
    if (string.IsNullOrWhiteSpace(req.Email) || string.IsNullOrWhiteSpace(req.Password))
    {
        return Results.BadRequest(new AccountDataResponse
        {
            Success = false,
            Message = "Vui lòng nhập email và mật khẩu"
        });
    }

    var res = await db.LoginAsync(req);
    if (res.Success)
    {
        mailer.SendLoginNotificationInBackground(res.Email, res.FullName);
        return Results.Ok(res);
    }
    return Results.Unauthorized();
});

app.MapPost("/api/sync", async (SyncRequest req, PostgresRepository db) =>
{
    if (string.IsNullOrWhiteSpace(req.Email))
    {
        return Results.BadRequest(new AccountDataResponse
        {
            Success = false,
            Message = "Thiếu thông tin tài khoản đồng bộ"
        });
    }

    var res = await db.SyncAccountAsync(req);
    return Results.Ok(res);
});

app.MapDelete("/api/sync/clear", async (string email, PostgresRepository db) =>
{
    if (string.IsNullOrWhiteSpace(email))
    {
        return Results.BadRequest(new { success = false, message = "Thiếu email" });
    }
    await db.ClearAccountDataAsync(email);
    return Results.Ok(new { success = true });
});

app.Run();
