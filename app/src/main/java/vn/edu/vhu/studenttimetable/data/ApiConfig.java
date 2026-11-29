package vn.edu.vhu.studenttimetable.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Quản lý địa chỉ kết nối tới Backend ASP.NET Core Web API (.NET + PostgreSQL).
 *
 * - Khi chạy thử trên Máy ảo Android (Emulator): http://10.0.2.2:5180 tự động trỏ thẳng
 *   vào localhost:5180 trên máy tính đang chạy lệnh `dotnet run`.
 * - Khi đưa API .NET lên mạng (ví dụ Render / Railway): thay DEFAULT_API_BASE_URL thành
 *   đường dẫn HTTPS thực tế (VD: "https://tkb-cap2-api.onrender.com"), hoặc đổi trực tiếp
 *   ngay trong phần Hồ sơ & Cài đặt của ứng dụng!
 */
public class ApiConfig {

    public static final String DEFAULT_API_BASE_URL = "http://10.0.2.2:5288";

    private static final String PREFS_API = "dotnet_api_config";
    private static final String KEY_BASE_URL = "api_base_url";

    public static String getBaseUrl(Context context) {
        if (context != null) {
            SharedPreferences sp = context.getSharedPreferences(PREFS_API, Context.MODE_PRIVATE);
            String saved = sp.getString(KEY_BASE_URL, "");
            if (saved != null && !saved.trim().isEmpty()) {
                return stripTrailingSlash(saved.trim());
            }
        }
        return stripTrailingSlash(DEFAULT_API_BASE_URL);
    }

    public static void setBaseUrl(Context context, String url) {
        if (context == null) return;
        String clean = (url != null && !url.trim().isEmpty()) ? stripTrailingSlash(url.trim()) : DEFAULT_API_BASE_URL;
        context.getSharedPreferences(PREFS_API, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_BASE_URL, clean)
                .apply();
    }

    private static String stripTrailingSlash(String s) {
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
