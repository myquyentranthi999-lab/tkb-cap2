package vn.edu.vhu.studenttimetable.data;

import android.content.Context;

/**
 * Quản lý địa chỉ kết nối tới Backend ASP.NET Core Web API (.NET + PostgreSQL) trên Cloud.
 */
public class ApiConfig {

    public static final String DEFAULT_API_BASE_URL = "https://tkb-cap2.onrender.com";

    public static String getBaseUrl(Context context) {
        return stripTrailingSlash(DEFAULT_API_BASE_URL);
    }

    private static String stripTrailingSlash(String s) {
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        return s;
    }
}
