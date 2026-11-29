-- ============================================================================
-- KỊCH BẢN KHỞI TẠO CƠ SỞ DỮ LIỆU TẬP TRUNG POSTGRESQL (DÙNG CHO API .NET)
-- Lưu ý: Khi chạy dự án ASP.NET Core Web API (backend-dotnet), API sẽ TỰ ĐỘNG
-- chạy lệnh khởi tạo các bảng này nếu chưa tồn tại. File này dùng để bạn mở
-- trên pgAdmin / DBeaver nộp kèm báo cáo cho giảng viên.
-- ============================================================================

CREATE TABLE IF NOT EXISTS app_users (
    email TEXT PRIMARY KEY,
    full_name TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    class_name TEXT NOT NULL DEFAULT 'Học sinh THCS',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS subjects (
    id TEXT PRIMARY KEY,
    user_email TEXT NOT NULL REFERENCES app_users(email) ON DELETE CASCADE,
    name TEXT NOT NULL,
    code TEXT NOT NULL,
    credits INTEGER NOT NULL DEFAULT 2,
    lecturer TEXT NOT NULL DEFAULT '',
    initials TEXT NOT NULL DEFAULT 'MH',
    color_index INTEGER NOT NULL DEFAULT 0,
    icon_code TEXT NOT NULL DEFAULT 'none',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_subjects_user_email ON subjects(user_email);

CREATE TABLE IF NOT EXISTS schedules (
    id TEXT PRIMARY KEY,
    user_email TEXT NOT NULL REFERENCES app_users(email) ON DELETE CASCADE,
    subject_id TEXT NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    day_of_week INTEGER NOT NULL CHECK (day_of_week BETWEEN 1 AND 7),
    start_time TEXT NOT NULL,
    end_time TEXT NOT NULL,
    room TEXT NOT NULL DEFAULT '',
    note TEXT NOT NULL DEFAULT '',
    reminder_minutes INTEGER NOT NULL DEFAULT 15,
    session_type TEXT NOT NULL DEFAULT 'NORMAL',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_schedules_user_email ON schedules(user_email);

CREATE TABLE IF NOT EXISTS notifications (
    id TEXT PRIMARY KEY,
    user_email TEXT NOT NULL REFERENCES app_users(email) ON DELETE CASCADE,
    title TEXT NOT NULL,
    message TEXT NOT NULL,
    time_ago TEXT NOT NULL DEFAULT 'Vừa xong',
    type INTEGER NOT NULL DEFAULT 0,
    unread BOOLEAN NOT NULL DEFAULT TRUE,
    schedule_id TEXT,
    sort_order BIGINT NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_notifications_user_email ON notifications(user_email);
