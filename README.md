# 📚 TKB Cấp 2 — Kiến trúc 3 Tầng (SQLite Offline + ASP.NET Core Web API + PostgreSQL)

Ứng dụng quản lý Thời khóa biểu Học sinh THCS (Lớp 6 – 9, Chương trình GDPT 2018) hỗ trợ **vừa chạy Online tập trung vừa chạy Offline khi mất mạng**:

```text
[ Android App (Java MVVM + SQLite Offline) ]
                 ⇅  HTTP REST JSON (Tự đồng bộ 2 chiều & Hàng đợi Offline)
[ Backend ASP.NET Core Web API (.NET + Npgsql) ]  (thư mục: backend-dotnet/)
                 ⇅
[ Cơ sở dữ liệu tập trung PostgreSQL ]            (4 bảng: app_users, subjects, schedules, notifications)
```

---

## 🛠️ Cách 1: Chạy thử ngay trên máy tính (Localhost / Emulator)

### Bước 1: Kết nối PostgreSQL cho API .NET
Bạn có thể dùng **PostgreSQL cài trên máy** hoặc tạo **1 database PostgreSQL miễn phí 30 giây** trên [Neon.tech](https://neon.tech) / [Supabase](https://supabase.com):
- Mở file [`backend-dotnet/appsettings.json`](backend-dotnet/appsettings.json) và điền chuỗi kết nối PostgreSQL của bạn:
  ```json
  "ConnectionStrings": {
    "Postgres": "Host=localhost;Port=5432;Database=student_timetable;Username=postgres;Password=postgres"
  }
  ```
  *(Hoặc dán thẳng chuỗi `postgresql://...` từ Neon/Supabase vào đều được — API .NET tự động chuyển đổi và **tự động tạo 4 bảng SQL** ngay khi khởi động!)*

### Bước 2: Chạy Backend ASP.NET Core Web API
Mở Terminal trên máy Mac của bạn và chạy:
```bash
cd /Users/myquyen/AndroidStudioProjects/StudentTimetable/backend-dotnet
/usr/local/share/dotnet/dotnet restore
/usr/local/share/dotnet/dotnet run
```
- API .NET sẽ chạy tại **`http://localhost:5180`** (mở trên trình duyệt Chrome để xem ngay tổng số tài khoản & lịch học trong PostgreSQL!).
- Trên **Máy ảo Android Studio**, địa chỉ mặc định `http://10.0.2.2:5180` trong `ApiConfig.java` đã trỏ thẳng vào `localhost:5180` của máy Mac — bạn chỉ cần bấm **Run ▶️** là đồng bộ ngay!
- *(Nếu chưa bật API .NET hoặc tắt Wi-Fi trên máy ảo, ứng dụng vẫn chạy mượt 100% trên **SQLite Offline**, và ngay khi bật API/Wi-Fi lên sẽ tự đẩy dữ liệu vào PostgreSQL!)*

---

## 🌐 Cách 2: Đưa trọn bộ lên mạng cho TẤT CẢ mọi người tải về dùng chung 1 Database

1. **Tạo PostgreSQL miễn phí trên mây**: Tạo project trên [Neon.tech](https://neon.tech) (hoặc Render PostgreSQL), copy chuỗi `postgresql://...`.
2. **Đưa API .NET lên Render.com (Miễn phí)**:
   - Push toàn bộ dự án này lên GitHub.
   - Trên [Render.com](https://render.com) → chọn **New +** → **Web Service** → nối với kho GitHub của bạn:
     - **Root Directory**: `backend-dotnet`
     - **Environment**: `Docker` (sử dụng sẵn file `backend-dotnet/Dockerfile`)
     - Thêm biến môi trường (**Environment Variable**): `DATABASE_URL` = chuỗi `postgresql://...` ở bước 1.
   - Render sẽ cấp cho bạn địa chỉ HTTPS cố định, ví dụ: `https://tkb-cap2-api.onrender.com`.
3. **Đóng gói file `.APK` & Trang Web tải ứng dụng**:
   - Dán địa chỉ `https://tkb-cap2-api.onrender.com` vào hằng số `DEFAULT_API_BASE_URL` trong [`ApiConfig.java`](app/src/main/java/vn/edu/vhu/studenttimetable/data/ApiConfig.java).
   - Trong Android Studio chọn **Build → Build Bundle(s) / APK(s) → Build APK(s)** → copy file APK vào `docs/TKB-Cap2-v2.0.apk` và bật **GitHub Pages** cho thư mục `/docs`!
   - Giờ đây bất kỳ ai quét mã QR trên web [`docs/index.html`](docs/index.html) tải ứng dụng về đều dùng được cả **Online lẫn Offline**, và toàn bộ dữ liệu đều đổ về **cùng 1 PostgreSQL tập trung** của bạn!
