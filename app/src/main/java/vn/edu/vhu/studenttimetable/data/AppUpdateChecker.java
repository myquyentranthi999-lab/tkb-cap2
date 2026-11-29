package vn.edu.vhu.studenttimetable.data;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.pm.PackageInfoCompat;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/**
 * Tự động kiểm tra phiên bản mới từ GitHub Pages (docs/version.json).
 * Khi bạn nâng versionCode trong version.json lớn hơn bản đang cài,
 * ứng dụng sẽ tự hiện thông báo "Đã có phiên bản mới — Bấm để cập nhật".
 */
public final class AppUpdateChecker {

    public static final String VERSION_JSON_URL =
            "https://myquyentranthi999-lab.github.io/tkb-cap2/version.json";

    private static boolean checkedThisSession = false;

    private AppUpdateChecker() {}

    public static void checkForUpdates(Activity activity, boolean showUpToDateToast) {
        if (activity == null || activity.isFinishing()) return;
        if (!showUpToDateToast && checkedThisSession) return;
        checkedThisSession = true;

        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                PackageInfo pInfo = activity.getPackageManager()
                        .getPackageInfo(activity.getPackageName(), 0);
                long currentCode = PackageInfoCompat.getLongVersionCode(pInfo);
                String currentName = pInfo.versionName != null ? pInfo.versionName : "2.0";

                URL url = new URL(VERSION_JSON_URL + "?t=" + System.currentTimeMillis());
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty("Accept", "application/json");

                if (conn.getResponseCode() != 200) {
                    conn.disconnect();
                    return;
                }

                StringBuilder sb = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line);
                    }
                }
                conn.disconnect();

                JSONObject json = new JSONObject(sb.toString());
                long remoteCode = json.optLong("versionCode", currentCode);
                String remoteName = json.optString("versionName", currentName);
                String apkUrl = json.optString(
                        "apkUrl",
                        "https://myquyentranthi999-lab.github.io/tkb-cap2/TKB-Cap2-v2.0.apk"
                );
                String notes = json.optString(
                        "releaseNotes",
                        "Cải tiến hiệu năng và bổ sung tính năng mới."
                );

                new Handler(Looper.getMainLooper()).post(() -> {
                    if (activity.isFinishing() || activity.isDestroyed()) return;
                    if (remoteCode > currentCode) {
                        new AlertDialog.Builder(activity)
                                .setTitle("🚀 Đã có phiên bản mới (v" + remoteName + ")")
                                .setMessage(notes + "\n\nBấm \"Cập nhật ngay\" để tải bản mới về cài đè (giữ nguyên toàn bộ lịch học & tài khoản).")
                                .setNegativeButton("Để sau", null)
                                .setPositiveButton("Cập nhật ngay", (dialog, which) -> {
                                    try {
                                        Intent browserIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl));
                                        activity.startActivity(browserIntent);
                                    } catch (Exception e) {
                                        Toast.makeText(activity, "Không mở được link tải cập nhật", Toast.LENGTH_SHORT).show();
                                    }
                                })
                                .show();
                    } else if (showUpToDateToast) {
                        Toast.makeText(
                                activity,
                                "Bạn đang dùng phiên bản mới nhất (v" + currentName + ")!",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
            } catch (Exception ignored) {
                // Đang ngoại tuyến hoặc mạng chập chờn -> Bỏ qua im lặng không làm phiền người dùng
            }
        });
    }
}
