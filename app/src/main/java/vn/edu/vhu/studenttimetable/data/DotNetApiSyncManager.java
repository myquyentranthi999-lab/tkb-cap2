package vn.edu.vhu.studenttimetable.data;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import vn.edu.vhu.studenttimetable.model.NotificationItem;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;

/**
 * Bộ quản lý đồng bộ hai chiều giữa SQLite cục bộ (Offline) và Backend ASP.NET Core Web API + PostgreSQL (Online).
 */
public class DotNetApiSyncManager {

    public interface AuthCallback {
        void onResult(boolean success, String errorMessage);
    }

    private static DotNetApiSyncManager instance;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final MutableLiveData<String> syncStatus = new MutableLiveData<>("⚪ Đang kiểm tra kết nối API .NET...");
    private final MutableLiveData<Boolean> cloudConnected = new MutableLiveData<>(false);

    private Context appContext;
    private boolean networkCallbackRegistered = false;

    private DotNetApiSyncManager() {}

    public static synchronized DotNetApiSyncManager getInstance() {
        if (instance == null) {
            instance = new DotNetApiSyncManager();
        }
        return instance;
    }

    public LiveData<String> getSyncStatus() {
        return syncStatus;
    }

    public LiveData<Boolean> getCloudConnected() {
        return cloudConnected;
    }

    public synchronized void init(Context context) {
        if (context == null) return;
        this.appContext = context.getApplicationContext();

        if (!networkCallbackRegistered) {
            try {
                ConnectivityManager cm = (ConnectivityManager) appContext.getSystemService(Context.CONNECTIVITY_SERVICE);
                if (cm != null) {
                    cm.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
                        @Override
                        public void onAvailable(@NonNull Network network) {
                            // Tự động đẩy toàn bộ thay đổi Offline từ SQLite lên API .NET + PostgreSQL ngay khi có mạng!
                            if (TimetableRepository.getInstance().isLoggedIn()) {
                                syncCurrentUserAsync(null);
                            } else {
                                checkServerHealthAsync();
                            }
                        }

                        @Override
                        public void onLost(@NonNull Network network) {
                            cloudConnected.postValue(false);
                            syncStatus.postValue("🟠 Đang dùng Offline (SQLite) — Tự đồng bộ khi có mạng");
                        }
                    });
                    networkCallbackRegistered = true;
                }
            } catch (Exception ignored) {}
        }
    }

    public boolean hasNetworkConnection() {
        if (appContext == null) return true;
        try {
            ConnectivityManager cm = (ConnectivityManager) appContext.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network active = cm.getActiveNetwork();
            if (active == null) return false;
            NetworkCapabilities caps = cm.getNetworkCapabilities(active);
            return caps != null && (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    || caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                    || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
        } catch (Exception e) {
            return true;
        }
    }

    public void checkServerHealthAsync() {
        executor.execute(() -> {
            if (!hasNetworkConnection()) {
                cloudConnected.postValue(false);
                syncStatus.postValue("🟠 Chế độ Offline (SQLite) — Không có kết nối mạng");
                return;
            }
            try {
                HttpResponse res = sendJsonRequest("GET", "/api/health", null);
                if (res.code == 200) {
                    cloudConnected.postValue(true);
                    syncStatus.postValue("🟢 Đã kết nối API .NET + PostgreSQL (" + timeNow() + ")");
                } else {
                    cloudConnected.postValue(false);
                    syncStatus.postValue("🟠 API .NET phản hồi mã " + res.code + " — Đang dùng SQLite Offline");
                }
            } catch (Exception e) {
                cloudConnected.postValue(false);
                syncStatus.postValue("🟠 Đang chạy Offline trên SQLite (Chưa kết nối API .NET)");
            }
        });
    }

    /**
     * Đăng ký tài khoản: Ưu tiên tạo trên PostgreSQL qua API .NET, nếu đang mất mạng thì tạo Offline trên SQLite
     * và tự đồng bộ lên PostgreSQL ngay khi có mạng.
     */
    public void registerAccount(String email, String fullName, String password, AuthCallback callback) {
        executor.execute(() -> {
            String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
            String cleanName = fullName.trim();
            TimetableRepository repo = TimetableRepository.getInstance();

            if (hasNetworkConnection()) {
                try {
                    JSONObject body = new JSONObject();
                    body.put("email", cleanEmail);
                    body.put("fullName", cleanName);
                    body.put("password", password);
                    body.put("className", "Học sinh THCS");

                    HttpResponse res = sendJsonRequest("POST", "/api/auth/register", body.toString());
                    if (res.code == 200) {
                        cloudConnected.postValue(true);
                        syncStatus.postValue("🟢 Đã đăng ký & lưu trên PostgreSQL (" + timeNow() + ")");
                        mainHandler.post(() -> {
                            repo.applyAuthenticatedSessionFromServer(
                                    cleanEmail, cleanName, "Học sinh THCS", password, "",
                                    new ArrayList<>(), new ArrayList<>(), new ArrayList<>()
                            );
                            callback.onResult(true, null);
                        });
                        return;
                    } else if (res.code == 409) {
                        String msg = parseErrorMessage(res.body, "Email này đã được đăng ký. Vui lòng chuyển sang Đăng nhập.");
                        mainHandler.post(() -> callback.onResult(false, msg));
                        return;
                    }
                } catch (Exception ignored) {
                    // API .NET tạm thời chưa bật hoặc mạng chập chờn -> Chuyển sang tạo trên SQLite Offline
                }
            }

            // Fallback Offline trên SQLite
            cloudConnected.postValue(false);
            syncStatus.postValue("🟠 Đã tạo Offline trên SQLite — Tự đồng bộ PostgreSQL khi có mạng");
            mainHandler.post(() -> {
                boolean ok = repo.registerOfflineLocal(cleanEmail, cleanName, password);
                if (ok) {
                    callback.onResult(true, null);
                } else {
                    callback.onResult(false, "Email này đã được đăng ký trên máy. Vui lòng chuyển sang Đăng nhập.");
                }
            });
        });
    }

    /**
     * Đăng nhập:
     * 1. Nếu kết nối được API .NET -> Xác thực với PostgreSQL và tải trọn bộ Thời khóa biểu về SQLite (hỗ trợ đăng nhập từ máy mới!).
     * 2. Nếu tài khoản tạo lúc Offline chưa kịp đẩy lên PostgreSQL -> Đăng nhập từ SQLite rồi đẩy ngược lên PostgreSQL ngay!
     * 3. Nếu đang mất mạng -> Xác thực trực tiếp trên SQLite cục bộ để dùng Offline bình thường.
     */
    public void loginAccount(String email, String password, AuthCallback callback) {
        executor.execute(() -> {
            String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
            TimetableRepository repo = TimetableRepository.getInstance();

            if (hasNetworkConnection()) {
                try {
                    JSONObject body = new JSONObject();
                    body.put("email", cleanEmail);
                    body.put("password", password);

                    HttpResponse res = sendJsonRequest("POST", "/api/auth/login", body.toString());
                    if (res.code == 200) {
                        JSONObject json = new JSONObject(res.body);
                        String serverName = json.optString("fullName", "Học sinh");
                        String serverClass = json.optString("className", "Học sinh THCS");
                        String serverAvatar = json.optString("avatarBase64", "");
                        List<Subject> subjects = parseSubjects(json.optJSONArray("subjects"));
                        List<ScheduleItem> schedules = parseSchedules(json.optJSONArray("schedules"));
                        List<NotificationItem> notifications = parseNotifications(json.optJSONArray("notifications"));

                        cloudConnected.postValue(true);
                        syncStatus.postValue("🟢 Đã tải dữ liệu từ PostgreSQL (" + timeNow() + ")");

                        mainHandler.post(() -> {
                            repo.applyAuthenticatedSessionFromServer(
                                    cleanEmail, serverName, serverClass, password, serverAvatar,
                                    subjects, schedules, notifications
                            );
                            callback.onResult(true, null);
                        });
                        return;
                    } else if (res.code == 401) {
                        // Kiểm tra xem có phải tài khoản có sẵn trên SQLite cục bộ (VD: tạo lúc Offline hoặc tài khoản mẫu) chưa đồng bộ lên PostgreSQL không
                        boolean localMatched = repo.tryLoginLocalOnly(cleanEmail, password);
                        if (localMatched) {
                            syncCurrentUserAsync(null);
                            mainHandler.post(() -> callback.onResult(true, null));
                        } else {
                            mainHandler.post(() -> callback.onResult(false, "Email hoặc mật khẩu không chính xác"));
                        }
                        return;
                    }
                } catch (Exception ignored) {
                    // API .NET chưa kết nối được -> Fallback sang SQLite cục bộ
                }
            }

            // Fallback Offline SQLite
            cloudConnected.postValue(false);
            syncStatus.postValue("🟠 Đang đăng nhập Offline (SQLite) — Tự đồng bộ khi kết nối Server");
            mainHandler.post(() -> {
                boolean ok = repo.tryLoginLocalOnly(cleanEmail, password);
                if (ok) {
                    callback.onResult(true, null);
                } else {
                    callback.onResult(false, "Email hoặc mật khẩu không chính xác (đang ở chế độ Offline)");
                }
            });
        });
    }

    /**
     * Đồng bộ ngầm hai chiều toàn bộ môn học, lịch học & các mục xóa Offline của tài khoản hiện tại với API .NET + PostgreSQL.
     */
    public void syncCurrentUserAsync(Runnable onUiComplete) {
        executor.execute(() -> {
            TimetableRepository repo = TimetableRepository.getInstance();
            if (!repo.isLoggedIn() || repo.getRawStudentEmail() == null || repo.getRawStudentEmail().isEmpty()) {
                if (onUiComplete != null) mainHandler.post(onUiComplete);
                return;
            }

            if (!hasNetworkConnection()) {
                cloudConnected.postValue(false);
                syncStatus.postValue("🟠 Đang lưu trên SQLite Offline — Chờ mạng để đẩy lên PostgreSQL");
                if (onUiComplete != null) mainHandler.post(onUiComplete);
                return;
            }

            try {
                String email = repo.getRawStudentEmail();
                TimetableDatabaseHelper db = repo.getDbHelper();
                if (db == null) {
                    if (onUiComplete != null) mainHandler.post(onUiComplete);
                    return;
                }

                JSONObject payload = new JSONObject();
                payload.put("email", email);
                payload.put("fullName", repo.getStudentFullName());
                payload.put("className", repo.getStudentClassName());
                payload.put("avatarBase64", repo.getStudentAvatarBase64());
                payload.put("password", db.getUserStoredPassword(email));

                payload.put("deletedSubjectIds", new JSONArray(db.getPendingDeleteIds(email, "subject")));
                payload.put("deletedScheduleIds", new JSONArray(db.getPendingDeleteIds(email, "schedule")));
                payload.put("deletedNotificationIds", new JSONArray(db.getPendingDeleteIds(email, "notification")));

                JSONArray subArr = new JSONArray();
                for (Subject s : db.loadAllSubjects(email)) {
                    JSONObject o = new JSONObject();
                    o.put("id", s.getId());
                    o.put("name", s.getName());
                    o.put("code", s.getCode());
                    o.put("credits", s.getCredits());
                    o.put("lecturer", s.getLecturer());
                    o.put("initials", s.getInitials());
                    o.put("colorIndex", s.getColorIndex());
                    o.put("iconCode", s.getIconCode());
                    subArr.put(o);
                }
                payload.put("subjects", subArr);

                JSONArray schArr = new JSONArray();
                for (ScheduleItem item : db.loadAllSchedules(email)) {
                    JSONObject o = new JSONObject();
                    o.put("id", item.getId());
                    o.put("subjectId", item.getSubjectId());
                    o.put("dayOfWeek", item.getDayOfWeek());
                    o.put("startTime", item.getStartTime());
                    o.put("endTime", item.getEndTime());
                    o.put("room", item.getRoom());
                    o.put("note", item.getNote());
                    o.put("reminderMinutes", item.getReminderMinutes());
                    o.put("sessionType", item.getSessionType());
                    schArr.put(o);
                }
                payload.put("schedules", schArr);

                JSONArray notifArr = new JSONArray();
                List<NotificationItem> localNotifs = db.loadAllNotifications(email);
                for (int i = 0; i < localNotifs.size(); i++) {
                    NotificationItem n = localNotifs.get(i);
                    JSONObject o = new JSONObject();
                    o.put("id", n.getId());
                    o.put("title", n.getTitle());
                    o.put("message", n.getMessage());
                    o.put("timeAgo", n.getTimeAgo());
                    o.put("type", n.getType());
                    o.put("unread", n.isUnread());
                    o.put("scheduleId", n.getScheduleId());
                    o.put("sortOrder", System.currentTimeMillis() - i);
                    notifArr.put(o);
                }
                payload.put("notifications", notifArr);

                HttpResponse res = sendJsonRequest("POST", "/api/sync", payload.toString());
                if (res.code == 200) {
                    JSONObject json = new JSONObject(res.body);
                    List<Subject> mergedSubjects = parseSubjects(json.optJSONArray("subjects"));
                    List<ScheduleItem> mergedSchedules = parseSchedules(json.optJSONArray("schedules"));
                    List<NotificationItem> mergedNotifs = parseNotifications(json.optJSONArray("notifications"));

                    db.clearPendingDeletes(email);
                    db.replaceAllAccountDataFromServer(email, mergedSubjects, mergedSchedules, mergedNotifs);

                    cloudConnected.postValue(true);
                    syncStatus.postValue("🟢 Đã đồng bộ PostgreSQL (.NET API) lúc " + timeNow());

                    mainHandler.post(() -> {
                        repo.loadLocalData();
                        if (onUiComplete != null) onUiComplete.run();
                    });
                    return;
                } else {
                    cloudConnected.postValue(false);
                    syncStatus.postValue("🟠 Lỗi đồng bộ mã " + res.code + " — Dữ liệu an toàn trong SQLite");
                }
            } catch (Exception e) {
                cloudConnected.postValue(false);
                String detail = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
                syncStatus.postValue("🟠 Offline SQLite (" + detail + ")");
            }
            if (onUiComplete != null) mainHandler.post(onUiComplete);
        });
    }

    public void clearRemoteAccountAsync(String email) {
        executor.execute(() -> {
            if (!hasNetworkConnection() || email == null || email.isEmpty()) return;
            try {
                String encoded = URLEncoder.encode(email, "UTF-8");
                HttpResponse res = sendJsonRequest("DELETE", "/api/sync/clear?email=" + encoded, null);
                if (res.code == 200) {
                    TimetableDatabaseHelper db = TimetableRepository.getInstance().getDbHelper();
                    if (db != null) db.clearPendingDeletes(email);
                    cloudConnected.postValue(true);
                    syncStatus.postValue("🟢 Đã xóa dữ liệu trên PostgreSQL & SQLite (" + timeNow() + ")");
                }
            } catch (Exception ignored) {}
        });
    }

    // ================= HTTP & JSON HELPERS =================

    private static class HttpResponse {
        final int code;
        final String body;
        HttpResponse(int code, String body) {
            this.code = code;
            this.body = body;
        }
    }

    private HttpResponse sendJsonRequest(String method, String path, String jsonBody) throws Exception {
        String baseUrl = ApiConfig.getBaseUrl(appContext);
        URL url = new URL(baseUrl + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(8000);
        conn.setRequestProperty("Accept", "application/json");

        if (jsonBody != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(bytes);
                os.flush();
            }
        }

        int code = conn.getResponseCode();
        InputStream stream = (code >= 200 && code < 400) ? conn.getInputStream() : conn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
            }
        }
        conn.disconnect();
        return new HttpResponse(code, sb.toString());
    }

    private static String parseErrorMessage(String body, String fallback) {
        if (body == null || body.isEmpty()) return fallback;
        try {
            JSONObject obj = new JSONObject(body);
            String msg = obj.optString("message", "");
            return msg.isEmpty() ? fallback : msg;
        } catch (Exception e) {
            return fallback;
        }
    }

    private static List<Subject> parseSubjects(JSONArray arr) {
        List<Subject> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String name = o.optString("name", "Môn học");
            list.add(new Subject(
                    o.optString("id", ""),
                    name,
                    o.optString("code", Subject.computeInitials(name)),
                    o.optInt("credits", 2),
                    o.optString("lecturer", ""),
                    o.optString("initials", Subject.computeInitials(name)),
                    THCSPresets.resolveFixedColorIndex(name),
                    o.optString("iconCode", "none")
            ));
        }
        return list;
    }

    private static List<ScheduleItem> parseSchedules(JSONArray arr) {
        List<ScheduleItem> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            list.add(new ScheduleItem(
                    o.optString("id", ""),
                    o.optString("subjectId", ""),
                    o.optInt("dayOfWeek", 1),
                    o.optString("startTime", "07:00"),
                    o.optString("endTime", "07:45"),
                    o.optString("room", ""),
                    o.optString("note", ""),
                    o.optInt("reminderMinutes", 15),
                    o.optString("sessionType", ScheduleItem.SESSION_NORMAL)
            ));
        }
        return list;
    }

    private static List<NotificationItem> parseNotifications(JSONArray arr) {
        List<NotificationItem> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            String schId = o.isNull("scheduleId") ? null : o.optString("scheduleId", null);
            list.add(new NotificationItem(
                    o.optString("id", ""),
                    o.optString("title", ""),
                    o.optString("message", ""),
                    o.optString("timeAgo", "Vừa xong"),
                    o.optInt("type", 0),
                    o.optBoolean("unread", false),
                    schId
            ));
        }
        return list;
    }

    private static String timeNow() {
        return new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date());
    }
}
