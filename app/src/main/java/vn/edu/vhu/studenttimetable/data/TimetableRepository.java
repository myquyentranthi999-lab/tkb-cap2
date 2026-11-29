package vn.edu.vhu.studenttimetable.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.model.NotificationItem;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;
import vn.edu.vhu.studenttimetable.notification.ReminderScheduler;

/**
 * Kho dữ liệu trung tâm dành cho ứng dụng Thời khóa biểu Học sinh THCS (Lớp 6 - 9).
 * Lưu trữ offline 100% trên thiết bị, sử dụng lịch ngày tháng thực tế của điện thoại.
 */
public class TimetableRepository {
    private static TimetableRepository instance;

    private static final String PREFS_NAME = "student_timetable_prefs";
    private static final String KEY_EMAIL = "student_email";
    private static final String KEY_FULL_NAME = "student_full_name";
    private static final String KEY_CLASS_NAME = "student_class_name";
    private static final String KEY_IS_LOGGED_IN = "student_logged_in";
    private static final String KEY_REMINDER_ENABLED = "reminder_enabled";
    private static final String KEY_DEFAULT_REMINDER_MINUTES = "default_reminder_minutes";
    private static final String KEY_TOMORROW_REMINDER_ENABLED = "tomorrow_reminder_enabled";
    private static final String KEY_VIEW_MODE = "timetable_view_mode";
    private static final String KEY_INITIALIZED = "app_initialized_auth_v3";

    private String studentEmail = "minhanh.thcs@tkbcap2.local";
    private String studentFullName = "Nguyễn Minh Anh";
    private String studentClassName = "Lớp 8A1";
    private String studentAvatarBase64 = "";
    private boolean isLoggedIn = false;
    private boolean reminderEnabled = true;
    private int defaultReminderMinutes = 15;
    private boolean tomorrowReminderEnabled = true;
    private String viewMode = "DAY";

    private Context appContext;
    private TimetableDatabaseHelper dbHelper;
    private SharedPreferences prefs;

    private final List<Subject> subjects = new ArrayList<>();
    private final List<ScheduleItem> schedules = new ArrayList<>();
    private final List<NotificationItem> notifications = new ArrayList<>();

    // Bảng 12 màu cố định dành riêng cho các môn học THCS
    public static final int[] PASTEL_BG_COLORS = new int[]{
            R.color.pastel_blue, R.color.pastel_green, R.color.pastel_orange,
            R.color.pastel_purple, R.color.pastel_pink, R.color.pastel_teal,
            R.color.pastel_indigo, R.color.pastel_amber, R.color.pastel_lime,
            R.color.pastel_cyan, R.color.pastel_fuchsia, R.color.pastel_rose
    };

    public static final int[] ACCENT_COLORS = new int[]{
            R.color.accent_blue, R.color.accent_green, R.color.accent_orange,
            R.color.accent_purple, R.color.accent_pink, R.color.accent_teal,
            R.color.accent_indigo, R.color.accent_amber, R.color.accent_lime,
            R.color.accent_cyan, R.color.accent_fuchsia, R.color.accent_rose
    };

    private TimetableRepository() {}

    public static synchronized TimetableRepository getInstance() {
        if (instance == null) {
            instance = new TimetableRepository();
        }
        return instance;
    }

    public synchronized void init(Context context) {
        if (dbHelper == null) {
            appContext = context.getApplicationContext();
            prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            dbHelper = new TimetableDatabaseHelper(appContext);

            boolean isFirstRun = !prefs.getBoolean(KEY_INITIALIZED, false);
            if (isFirstRun) {
                prefs.edit()
                        .putString(KEY_EMAIL, "")
                        .putString(KEY_FULL_NAME, "")
                        .putString(KEY_CLASS_NAME, "Học sinh THCS")
                        .putBoolean(KEY_IS_LOGGED_IN, false)
                        .putBoolean(KEY_REMINDER_ENABLED, prefs.getBoolean(KEY_REMINDER_ENABLED, true))
                        .putInt(KEY_DEFAULT_REMINDER_MINUTES, prefs.getInt(KEY_DEFAULT_REMINDER_MINUTES, 15))
                        .putBoolean(KEY_TOMORROW_REMINDER_ENABLED, prefs.getBoolean(KEY_TOMORROW_REMINDER_ENABLED, true))
                        .putString(KEY_VIEW_MODE, prefs.getString(KEY_VIEW_MODE, "DAY"))
                        .putBoolean(KEY_INITIALIZED, true)
                        .apply();
            }

            studentEmail = prefs.getString(KEY_EMAIL, "minhanh.thcs@tkbcap2.local");
            studentFullName = prefs.getString(KEY_FULL_NAME, "Nguyễn Minh Anh");
            studentClassName = prefs.getString("class_" + studentEmail, prefs.getString(KEY_CLASS_NAME, "Lớp 8A1"));
            isLoggedIn = prefs.getBoolean(KEY_IS_LOGGED_IN, false);
            reminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, true);
            defaultReminderMinutes = prefs.getInt(KEY_DEFAULT_REMINDER_MINUTES, 15);
            tomorrowReminderEnabled = prefs.getBoolean(KEY_TOMORROW_REMINDER_ENABLED, true);
            viewMode = prefs.getString(KEY_VIEW_MODE, "DAY");

            loadLocalData();
            DotNetApiSyncManager.getInstance().init(appContext);
            if (isLoggedIn) {
                DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
            } else {
                DotNetApiSyncManager.getInstance().checkServerHealthAsync();
            }
        }
    }

    public TimetableDatabaseHelper getDbHelper() {
        return dbHelper;
    }

    public void loadLocalData() {
        if (dbHelper != null && studentEmail != null && !studentEmail.isEmpty()) {
            subjects.clear();
            subjects.addAll(dbHelper.loadAllSubjects(studentEmail));

            schedules.clear();
            schedules.addAll(dbHelper.loadAllSchedules(studentEmail));

            notifications.clear();
            notifications.addAll(dbHelper.loadAllNotifications(studentEmail));

            studentAvatarBase64 = dbHelper.getUserAvatarBase64(studentEmail);
        }
    }

    public boolean isLoggedIn() {
        return isLoggedIn;
    }

    public boolean tryLoginLocalOnly(String email, String password) {
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        String name = dbHelper != null ? dbHelper.checkUserLogin(cleanEmail, password) : null;
        if (name != null) {
            this.studentEmail = cleanEmail;
            this.studentFullName = name;
            this.studentClassName = prefs != null ? prefs.getString("class_" + cleanEmail, "Học sinh THCS") : "Học sinh THCS";
            this.isLoggedIn = true;
            if (prefs != null) {
                prefs.edit()
                        .putString(KEY_EMAIL, this.studentEmail)
                        .putString(KEY_FULL_NAME, this.studentFullName)
                        .putString(KEY_CLASS_NAME, this.studentClassName)
                        .putBoolean(KEY_IS_LOGGED_IN, true)
                        .apply();
            }
            loadLocalData();
            ReminderScheduler.rescheduleAll(appContext);
            return true;
        }
        return false;
    }

    public boolean login(String email, String password) {
        return tryLoginLocalOnly(email, password);
    }

    public boolean registerOfflineLocal(String email, String fullName, String password) {
        return register(email, fullName, "Học sinh THCS", password);
    }

    public void applyAuthenticatedSessionFromServer(String email, String fullName, String className, String password,
                                                    String avatarBase64,
                                                    List<Subject> serverSubjects, List<ScheduleItem> serverSchedules,
                                                    List<NotificationItem> serverNotifications) {
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        String cleanName = (fullName != null && !fullName.trim().isEmpty()) ? fullName.trim() : "Học sinh";
        String cleanClass = (className != null && !className.trim().isEmpty()) ? className.trim() : "Học sinh THCS";
        String cleanAvatar = avatarBase64 != null ? avatarBase64 : "";

        if (dbHelper != null) {
            dbHelper.registerUser(cleanEmail, cleanName, password);
            if (!cleanAvatar.isEmpty()) {
                dbHelper.updateUserAvatarBase64(cleanEmail, cleanAvatar);
            }
            // Nếu máy cục bộ đang có mục chưa kịp đẩy lên, giữ nguyên rồi đồng bộ gộp; ngược lại nạp dữ liệu chuẩn từ PostgreSQL
            List<Subject> existingLocal = dbHelper.loadAllSubjects(cleanEmail);
            if (existingLocal.isEmpty() || !serverSubjects.isEmpty() || !serverSchedules.isEmpty()) {
                dbHelper.replaceAllAccountDataFromServer(cleanEmail, serverSubjects, serverSchedules, serverNotifications);
            }
        }

        this.studentEmail = cleanEmail;
        this.studentFullName = cleanName;
        this.studentClassName = cleanClass;
        this.studentAvatarBase64 = cleanAvatar;
        this.isLoggedIn = true;

        if (prefs != null) {
            prefs.edit()
                    .putString(KEY_EMAIL, this.studentEmail)
                    .putString(KEY_FULL_NAME, this.studentFullName)
                    .putString(KEY_CLASS_NAME, this.studentClassName)
                    .putString("class_" + this.studentEmail, this.studentClassName)
                    .putBoolean(KEY_IS_LOGGED_IN, true)
                    .apply();
        }

        loadLocalData();
        ReminderScheduler.rescheduleAll(appContext);
    }

    public boolean register(String email, String fullName, String password) {
        return register(email, fullName, "Học sinh THCS", password);
    }

    public boolean register(String email, String fullName, String className, String password) {
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        String cleanName = fullName.trim();
        String cleanClass = (className != null && !className.trim().isEmpty()) ? className.trim() : "Học sinh THCS";

        if (dbHelper == null || dbHelper.checkUserExists(cleanEmail)) {
            return false;
        }

        // Tạo tài khoản mới hoàn toàn trống (chưa có môn học và chưa có thời khóa biểu nào)
        dbHelper.registerUser(cleanEmail, cleanName, password);

        this.studentEmail = cleanEmail;
        this.studentFullName = cleanName;
        this.studentClassName = cleanClass;
        this.isLoggedIn = true;

        if (prefs != null) {
            prefs.edit()
                    .putString(KEY_EMAIL, this.studentEmail)
                    .putString(KEY_FULL_NAME, this.studentFullName)
                    .putString(KEY_CLASS_NAME, this.studentClassName)
                    .putString("class_" + this.studentEmail, this.studentClassName)
                    .putBoolean(KEY_IS_LOGGED_IN, true)
                    .apply();
        }

        loadLocalData();
        return true;
    }

    public void logout() {
        this.isLoggedIn = false;
        ReminderScheduler.rescheduleAll(appContext);
        this.subjects.clear();
        this.schedules.clear();
        this.notifications.clear();
        if (prefs != null) {
            prefs.edit().putBoolean(KEY_IS_LOGGED_IN, false).apply();
        }
    }

    public void updateProfile(String fullName, String className) {
        if (fullName != null && !fullName.trim().isEmpty()) {
            this.studentFullName = fullName.trim();
            if (dbHelper != null && studentEmail != null) {
                dbHelper.updateUserFullName(studentEmail, this.studentFullName);
            }
        }
        if (className != null && !className.trim().isEmpty()) {
            String cleanClass = className.trim();
            if (!cleanClass.toLowerCase(Locale.ROOT).startsWith("lớp") && !cleanClass.toLowerCase(Locale.ROOT).startsWith("khối")) {
                cleanClass = "Lớp " + cleanClass;
            }
            this.studentClassName = cleanClass;
        }
        if (prefs != null) {
            prefs.edit()
                    .putString(KEY_FULL_NAME, this.studentFullName)
                    .putString(KEY_CLASS_NAME, this.studentClassName)
                    .putString("class_" + this.studentEmail, this.studentClassName)
                    .apply();
        }
        DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
    }

    public String getStudentAvatarBase64() {
        return studentAvatarBase64 != null ? studentAvatarBase64 : "";
    }

    public void updateAvatarBase64(String avatarBase64) {
        this.studentAvatarBase64 = avatarBase64 != null ? avatarBase64 : "";
        if (dbHelper != null && studentEmail != null && !studentEmail.isEmpty()) {
            dbHelper.updateUserAvatarBase64(studentEmail, this.studentAvatarBase64);
        }
        DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
    }

    public String getStudentEmail() {
        if (studentEmail != null && studentEmail.endsWith("@tkbcap2.local")) {
            return "Lưu cục bộ trên thiết bị";
        }
        return studentEmail;
    }

    public String getRawStudentEmail() { return studentEmail; }
    public String getStudentFullName() { return studentFullName; }
    public String getStudentClassName() {
        return (studentClassName != null && !studentClassName.trim().isEmpty()) ? studentClassName : "Học sinh THCS";
    }

    public String getStudentGreetingName() {
        if (studentFullName == null || studentFullName.trim().isEmpty()) return "em";
        String[] parts = studentFullName.trim().split("\\s+");
        if (parts.length >= 2) return parts[parts.length - 2] + " " + parts[parts.length - 1];
        return studentFullName.trim();
    }

    public String getStudentAvatarInitials() {
        if (studentFullName == null || studentFullName.trim().isEmpty()) return "HS";
        String[] parts = studentFullName.trim().split("\\s+");
        if (parts.length >= 2) {
            String secondLast = parts[parts.length - 2].substring(0, 1).toUpperCase(Locale.ROOT);
            String last = parts[parts.length - 1].substring(0, 1).toUpperCase(Locale.ROOT);
            return secondLast + last;
        }
        String w = parts[0].toUpperCase(Locale.ROOT);
        return w.length() >= 2 ? w.substring(0, 2) : w;
    }

    // --- Settings ---
    public boolean isReminderEnabled() { return reminderEnabled; }
    public void setReminderEnabled(boolean enabled) {
        this.reminderEnabled = enabled;
        if (prefs != null) prefs.edit().putBoolean(KEY_REMINDER_ENABLED, enabled).apply();
        ReminderScheduler.rescheduleAll(appContext);
    }
    public int getDefaultReminderMinutes() { return defaultReminderMinutes; }
    public void setDefaultReminderMinutes(int minutes) {
        this.defaultReminderMinutes = minutes;
        if (prefs != null) prefs.edit().putInt(KEY_DEFAULT_REMINDER_MINUTES, minutes).apply();
    }
    public boolean isTomorrowReminderEnabled() { return tomorrowReminderEnabled; }
    public void setTomorrowReminderEnabled(boolean enabled) {
        this.tomorrowReminderEnabled = enabled;
        if (prefs != null) prefs.edit().putBoolean(KEY_TOMORROW_REMINDER_ENABLED, enabled).apply();
        ReminderScheduler.rescheduleAll(appContext);
    }
    public String getViewMode() { return viewMode; }
    public void setViewMode(String mode) {
        this.viewMode = mode;
        if (prefs != null) prefs.edit().putString(KEY_VIEW_MODE, mode).apply();
    }

    // --- Notifications ---
    public List<NotificationItem> getAllNotifications() { return new ArrayList<>(notifications); }
    public int getUnreadNotificationCount() {
        int count = 0;
        for (NotificationItem item : notifications) if (item.isUnread()) count++;
        return count;
    }
    public void markAllNotificationsAsRead() {
        for (NotificationItem item : notifications) item.setUnread(false);
        if (dbHelper != null) dbHelper.markAllNotificationsRead(studentEmail);
    }
    public void markNotificationAsRead(String id) {
        for (NotificationItem item : notifications) {
            if (item.getId().equals(id)) { item.setUnread(false); break; }
        }
        if (dbHelper != null) dbHelper.markNotificationRead(id);
    }
    public void deleteNotification(String id) {
        Iterator<NotificationItem> it = notifications.iterator();
        while (it.hasNext()) { if (it.next().getId().equals(id)) { it.remove(); break; } }
        if (dbHelper != null) {
            dbHelper.recordPendingDelete(studentEmail, "notification", id);
            dbHelper.deleteNotification(id);
        }
        DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
    }
    public void clearAllNotifications() {
        if (dbHelper != null) {
            for (NotificationItem n : notifications) {
                dbHelper.recordPendingDelete(studentEmail, "notification", n.getId());
            }
            dbHelper.clearAllNotifications(studentEmail);
        }
        notifications.clear();
        DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
    }
    private void addLocalNotification(String title, String message, int type, String scheduleId) {
        NotificationItem item = new NotificationItem(UUID.randomUUID().toString(), title, message, "Vừa xong", type, true, scheduleId);
        notifications.add(0, item);
        if (dbHelper != null) dbHelper.saveNotification(item, studentEmail);
    }

    // --- Subjects ---
    public List<Subject> getAllSubjects() { return new ArrayList<>(subjects); }

    /**
     * Nạp nhanh bộ 13 môn chuẩn THCS (GDPT 2018) nếu môn chưa có trong danh sách.
     * @return số môn mới đã thêm.
     */
    public int seedTHCSSubjectsIfMissing() {
        int added = 0;
        for (int i = 0; i < 13 && i < THCSPresets.SUBJECTS.length; i++) {
            THCSPresets.SubjectPreset p = THCSPresets.SUBJECTS[i];
            boolean exists = false;
            for (Subject s : subjects) {
                if (s.getName().equalsIgnoreCase(p.name) || s.getCode().equalsIgnoreCase(p.code)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                addSubject(p.name, p.code, p.periodsPerWeek, "", p.fixedColorIndex, p.iconCode);
                added++;
            }
        }
        return added;
    }

    public List<Subject> searchSubjects(String query) {
        if (query == null || query.trim().isEmpty()) return getAllSubjects();
        String q = query.trim().toLowerCase(Locale.ROOT);
        List<Subject> filtered = new ArrayList<>();
        for (Subject s : subjects) {
            if (s.getName().toLowerCase(Locale.ROOT).contains(q)
                    || s.getCode().toLowerCase(Locale.ROOT).contains(q)
                    || (s.getLecturer() != null && s.getLecturer().toLowerCase(Locale.ROOT).contains(q))) {
                filtered.add(s);
            }
        }
        return filtered;
    }

    public Subject getSubjectById(String id) {
        for (Subject s : subjects) if (s.getId().equals(id)) return s;
        return null;
    }

    public Subject findSubjectByName(String name) {
        if (name == null) return null;
        String clean = name.trim();
        for (Subject s : subjects) {
            if (s.getName().equalsIgnoreCase(clean)) return s;
        }
        return null;
    }

    public boolean isSubjectCodeExists(String code, String excludeSubjectId) {
        if (code == null) return false;
        String cleanCode = code.trim().toLowerCase(Locale.ROOT);
        for (Subject s : subjects) {
            if (excludeSubjectId != null && s.getId().equals(excludeSubjectId)) continue;
            if (s.getCode().trim().toLowerCase(Locale.ROOT).equals(cleanCode)) return true;
        }
        return false;
    }

    public int getTotalCredits(List<Subject> list) {
        int sum = 0;
        for (Subject s : list) sum += s.getCredits();
        return sum;
    }

    public String addSubject(String name, String code, int credits, String lecturer, int colorIdx, String iconCode) {
        String id = UUID.randomUUID().toString();
        String safeLecturer = lecturer != null ? lecturer.trim() : "";
        int fixedColor = THCSPresets.resolveFixedColorIndex(name);
        Subject subject = new Subject(id, name, code, credits, safeLecturer, Subject.computeInitials(name), fixedColor, iconCode);
        subjects.add(subject);
        if (dbHelper != null) dbHelper.saveSubject(subject, studentEmail);
        DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
        return id;
    }

    public String addSubject(String name, String code, int credits, String lecturer, int colorIdx) {
        return addSubject(name, code, credits, lecturer, colorIdx, "none");
    }

    public String addSubject(String name, String code, int credits, String lecturer) {
        return addSubject(name, code, credits, lecturer, THCSPresets.resolveFixedColorIndex(name), "none");
    }

    public void updateSubject(String id, String name, String code, int credits, String lecturer, int colorIdx, String iconCode) {
        Subject subject = getSubjectById(id);
        if (subject != null) {
            int fixedColor = THCSPresets.resolveFixedColorIndex(name);
            subject.setName(name);
            subject.setCode(code);
            subject.setCredits(credits);
            subject.setLecturer(lecturer != null ? lecturer.trim() : "");
            subject.setColorIndex(fixedColor);
            subject.setIconCode(iconCode);
            subject.setInitials(Subject.computeInitials(name));
            if (dbHelper != null) dbHelper.saveSubject(subject, studentEmail);
            DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
        }
    }

    public void updateSubject(String id, String name, String code, int credits, String lecturer, int colorIdx) {
        updateSubject(id, name, code, credits, lecturer, colorIdx, "none");
    }

    public void updateSubject(String id, String name, String code, int credits, String lecturer) {
        Subject subject = getSubjectById(id);
        int colorIdx = subject != null ? subject.getColorIndex() : 0;
        String iconCode = subject != null ? subject.getIconCode() : "none";
        updateSubject(id, name, code, credits, lecturer, colorIdx, iconCode);
    }

    public void deleteSubject(String subjectId) {
        if (dbHelper != null) {
            dbHelper.recordPendingDelete(studentEmail, "subject", subjectId);
            for (ScheduleItem s : schedules) {
                if (s.getSubjectId().equals(subjectId)) {
                    dbHelper.recordPendingDelete(studentEmail, "schedule", s.getId());
                }
            }
        }
        Iterator<Subject> subIt = subjects.iterator();
        while (subIt.hasNext()) { if (subIt.next().getId().equals(subjectId)) { subIt.remove(); break; } }
        Iterator<ScheduleItem> schIt = schedules.iterator();
        while (schIt.hasNext()) { if (schIt.next().getSubjectId().equals(subjectId)) schIt.remove(); }
        if (dbHelper != null) dbHelper.deleteSubjectAndSchedules(subjectId);
        ReminderScheduler.rescheduleAll(appContext);
        DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
    }

    // --- Schedules ---
    public List<ScheduleItem> getSchedulesByDay(int dayOfWeek) {
        List<ScheduleItem> result = new ArrayList<>();
        for (ScheduleItem item : schedules) if (item.getDayOfWeek() == dayOfWeek) result.add(item);
        Collections.sort(result, (a, b) -> a.getStartTime().compareTo(b.getStartTime()));
        return result;
    }

    public List<ScheduleItem> getAllSchedules() { return new ArrayList<>(schedules); }
    public int getTotalSchedulesCount() { return schedules.size(); }
    public ScheduleItem getScheduleById(String id) {
        for (ScheduleItem item : schedules) if (item.getId().equals(id)) return item;
        return null;
    }

    public ScheduleItem checkScheduleConflict(String excludeScheduleId, int dayOfWeek, String startTime, String endTime) {
        int newStart = timeToMinutes(startTime);
        int newEnd = timeToMinutes(endTime);
        if (newStart < 0 || newEnd <= newStart) return null;
        for (ScheduleItem item : schedules) {
            if (excludeScheduleId != null && item.getId().equals(excludeScheduleId)) continue;
            // Tiết đã được nghỉ thì không gây trùng giờ nếu xếp lịch bù vào khung giờ đó
            if (item.isOff()) continue;
            if (item.getDayOfWeek() == dayOfWeek) {
                int itemStart = timeToMinutes(item.getStartTime());
                int itemEnd = timeToMinutes(item.getEndTime());
                if (Math.max(newStart, itemStart) < Math.min(newEnd, itemEnd)) return item;
            }
        }
        return null;
    }

    public static int timeToMinutes(String timeStr) {
        if (timeStr == null || !timeStr.contains(":")) return -1;
        try {
            String[] parts = timeStr.trim().split(":");
            return Integer.parseInt(parts[0].trim()) * 60 + Integer.parseInt(parts[1].trim());
        } catch (Exception e) { return -1; }
    }

    public void addSchedule(String subjectId, int dayOfWeek, String startTime, String endTime, String room, String note) {
        addSchedule(subjectId, dayOfWeek, startTime, endTime, room, note, defaultReminderMinutes, ScheduleItem.SESSION_NORMAL);
    }

    public void addSchedule(String subjectId, int dayOfWeek, String startTime, String endTime, String room, String note, int reminderMinutes) {
        addSchedule(subjectId, dayOfWeek, startTime, endTime, room, note, reminderMinutes, ScheduleItem.SESSION_NORMAL);
    }

    public void addSchedule(String subjectId, int dayOfWeek, String startTime, String endTime, String room, String note, int reminderMinutes, String sessionType) {
        String scheduleId = UUID.randomUUID().toString();
        ScheduleItem item = new ScheduleItem(scheduleId, subjectId, dayOfWeek, startTime, endTime, room, note, reminderMinutes, sessionType);
        schedules.add(item);
        if (dbHelper != null) dbHelper.saveSchedule(item, studentEmail);
        Subject subject = getSubjectById(subjectId);
        String subjectName = subject != null ? subject.getName() : "Môn học";
        if (item.isMakeup()) {
            addLocalNotification("🔥 Đã thêm buổi học bù",
                    "Môn " + subjectName + " học bù vào " + getDayName(dayOfWeek) + " (" + startTime + " – " + endTime + "). " + item.getEffectiveNote(),
                    NotificationItem.TYPE_SAVED, scheduleId);
        } else if (item.isOff()) {
            addLocalNotification("🎉 Đã đánh dấu buổi được nghỉ",
                    "Môn " + subjectName + " (" + getDayName(dayOfWeek) + ", " + startTime + " – " + endTime + ") được nghỉ. " + item.getEffectiveNote(),
                    NotificationItem.TYPE_SAVED, scheduleId);
        } else {
            addLocalNotification("Đã lưu tiết học",
                    "Đã thêm môn " + subjectName + " vào " + getDayName(dayOfWeek) + " (" + startTime + " – " + endTime + ").",
                    NotificationItem.TYPE_SAVED, scheduleId);
        }
        ReminderScheduler.rescheduleAll(appContext);
        DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
    }

    public void updateSchedule(String id, String subjectId, int dayOfWeek, String startTime, String endTime, String room, String note) {
        ScheduleItem item = getScheduleById(id);
        int rem = item != null ? item.getReminderMinutes() : defaultReminderMinutes;
        String sType = item != null ? item.getSessionType() : ScheduleItem.SESSION_NORMAL;
        updateSchedule(id, subjectId, dayOfWeek, startTime, endTime, room, note, rem, sType);
    }

    public void updateSchedule(String id, String subjectId, int dayOfWeek, String startTime, String endTime, String room, String note, int reminderMinutes) {
        ScheduleItem item = getScheduleById(id);
        String sType = item != null ? item.getSessionType() : ScheduleItem.SESSION_NORMAL;
        updateSchedule(id, subjectId, dayOfWeek, startTime, endTime, room, note, reminderMinutes, sType);
    }

    public void updateSchedule(String id, String subjectId, int dayOfWeek, String startTime, String endTime, String room, String note, int reminderMinutes, String sessionType) {
        ScheduleItem item = getScheduleById(id);
        if (item != null) {
            item.setSubjectId(subjectId);
            item.setDayOfWeek(dayOfWeek);
            item.setStartTime(startTime);
            item.setEndTime(endTime);
            item.setRoom(room);
            item.setNote(note);
            item.setReminderMinutes(reminderMinutes);
            item.setSessionType(sessionType);
            if (dbHelper != null) dbHelper.saveSchedule(item, studentEmail);
            ReminderScheduler.rescheduleAll(appContext);
            DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
        }
    }

    public void deleteSchedule(String id) {
        ReminderScheduler.cancelSingleSchedule(appContext, id);
        Iterator<ScheduleItem> it = schedules.iterator();
        while (it.hasNext()) { if (it.next().getId().equals(id)) { it.remove(); break; } }
        if (dbHelper != null) {
            dbHelper.recordPendingDelete(studentEmail, "schedule", id);
            dbHelper.deleteSchedule(id);
        }
        ReminderScheduler.rescheduleAll(appContext);
        DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
    }

    public void clearAllData() {
        for (ScheduleItem s : schedules) {
            ReminderScheduler.cancelSingleSchedule(appContext, s.getId());
            if (dbHelper != null) dbHelper.recordPendingDelete(studentEmail, "schedule", s.getId());
        }
        if (dbHelper != null) {
            for (Subject sub : subjects) dbHelper.recordPendingDelete(studentEmail, "subject", sub.getId());
            for (NotificationItem n : notifications) dbHelper.recordPendingDelete(studentEmail, "notification", n.getId());
        }
        subjects.clear();
        schedules.clear();
        notifications.clear();
        if (dbHelper != null) dbHelper.clearAllData(studentEmail);
        ReminderScheduler.rescheduleAll(appContext);
        DotNetApiSyncManager.getInstance().clearRemoteAccountAsync(studentEmail);
    }

    /**
     * Xuất toàn bộ môn học và thời khóa biểu của tài khoản hiện tại ra chuỗi JSON chuẩn để sao lưu / chuyển máy.
     */
    public String exportBackupJson() throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "StudentTimetable_THCS");
        root.put("version", 2);
        root.put("studentName", studentFullName);
        root.put("className", getStudentClassName());

        JSONArray subArr = new JSONArray();
        for (Subject s : subjects) {
            JSONObject obj = new JSONObject();
            obj.put("id", s.getId());
            obj.put("name", s.getName());
            obj.put("code", s.getCode());
            obj.put("credits", s.getCredits());
            obj.put("lecturer", s.getLecturer());
            obj.put("colorIndex", s.getColorIndex());
            obj.put("iconCode", s.getIconCode());
            subArr.put(obj);
        }
        root.put("subjects", subArr);

        JSONArray schArr = new JSONArray();
        for (ScheduleItem item : schedules) {
            JSONObject obj = new JSONObject();
            obj.put("subjectId", item.getSubjectId());
            obj.put("dayOfWeek", item.getDayOfWeek());
            obj.put("startTime", item.getStartTime());
            obj.put("endTime", item.getEndTime());
            obj.put("room", item.getRoom());
            obj.put("note", item.getNote());
            obj.put("reminderMinutes", item.getReminderMinutes());
            obj.put("sessionType", item.getSessionType());
            schArr.put(obj);
        }
        root.put("schedules", schArr);
        return root.toString(2);
    }

    /**
     * Khôi phục môn học và thời khóa biểu từ nội dung file JSON sao lưu vào tài khoản hiện tại.
     * @return số tiết học đã khôi phục.
     */
    public int importBackupJson(String jsonContent) throws Exception {
        JSONObject root = new JSONObject(jsonContent);
        JSONArray subArr = root.optJSONArray("subjects");
        JSONArray schArr = root.optJSONArray("schedules");
        if (subArr == null && schArr == null) {
            throw new IllegalArgumentException("File không đúng định dạng sao lưu TKB Cấp 2");
        }

        clearAllData();

        String importedClass = root.optString("className", "");
        if (!importedClass.trim().isEmpty()) {
            updateProfile(this.studentFullName, importedClass.trim());
        }

        Map<String, String> oldToNewSubId = new HashMap<>();
        if (subArr != null) {
            for (int i = 0; i < subArr.length(); i++) {
                JSONObject o = subArr.getJSONObject(i);
                String oldId = o.optString("id", "old_" + i);
                String name = o.optString("name", "Môn học");
                String code = o.optString("code", Subject.computeInitials(name));
                int credits = o.optInt("credits", 2);
                String lecturer = o.optString("lecturer", "");
                int fixedColor = THCSPresets.resolveFixedColorIndex(name);
                String iconCode = o.optString("iconCode", "none");
                String newId = addSubject(name, code, credits, lecturer, fixedColor, iconCode);
                oldToNewSubId.put(oldId, newId);
            }
        }

        int importedSchedules = 0;
        if (schArr != null) {
            for (int i = 0; i < schArr.length(); i++) {
                JSONObject o = schArr.getJSONObject(i);
                String oldSubId = o.optString("subjectId", "");
                String mappedSubId = oldToNewSubId.get(oldSubId);
                if (mappedSubId == null && !subjects.isEmpty()) {
                    mappedSubId = subjects.get(0).getId();
                }
                if (mappedSubId == null) continue;

                int day = o.optInt("dayOfWeek", 1);
                String start = o.optString("startTime", "07:00");
                String end = o.optString("endTime", "07:45");
                String room = o.optString("room", getStudentClassName());
                String note = o.optString("note", "");
                int rem = o.optInt("reminderMinutes", defaultReminderMinutes);
                String sType = o.optString("sessionType", ScheduleItem.SESSION_NORMAL);

                ScheduleItem item = new ScheduleItem(UUID.randomUUID().toString(), mappedSubId, day, start, end, room, note, rem, sType);
                schedules.add(item);
                if (dbHelper != null) dbHelper.saveSchedule(item, studentEmail);
                importedSchedules++;
            }
        }

        addLocalNotification("📥 Đã khôi phục dữ liệu",
                "Đã nhập thành công " + subjects.size() + " môn học và " + importedSchedules + " tiết học từ file sao lưu.",
                NotificationItem.TYPE_SAVED, null);
        ReminderScheduler.rescheduleAll(appContext);
        DotNetApiSyncManager.getInstance().syncCurrentUserAsync(null);
        return importedSchedules;
    }

    public String getFormattedWeeklyTimetableText() {
        StringBuilder sb = new StringBuilder();
        sb.append("📚 THỜI KHÓA BIỂU HỌC SINH THCS\n");
        sb.append("Học sinh: ").append(studentFullName).append(" • ").append(getStudentClassName()).append("\n");
        sb.append("Tuần: ").append(getWeekRangeString(0)).append("\n\n");
        for (int day = 1; day <= 7; day++) {
            List<ScheduleItem> daySchedules = getSchedulesByDay(day);
            if (day == 7 && daySchedules.isEmpty()) continue;
            sb.append("📌 ").append(getDayName(day)).append(":\n");
            if (daySchedules.isEmpty()) {
                sb.append("   (Nghỉ / Tự học ở nhà)\n");
            } else {
                for (ScheduleItem item : daySchedules) {
                    Subject sub = getSubjectById(item.getSubjectId());
                    String subName = sub != null ? sub.getName() : "Môn học";
                    String tag = "";
                    if (item.isMakeup()) tag = " [🔥 HỌC BÙ]";
                    else if (item.isOff()) tag = " [🎉 ĐƯỢC NGHỈ]";
                    sb.append("  • ").append(item.getStartTime()).append(" – ").append(item.getEndTime())
                            .append(": ").append(subName).append(tag);
                    if (item.getRoom() != null && !item.getRoom().trim().isEmpty()) {
                        sb.append(" (").append(item.getRoom().trim()).append(")");
                    }
                    if (sub != null && sub.getLecturer() != null && !sub.getLecturer().trim().isEmpty()) {
                        sb.append(" — ").append(sub.getLecturer().trim());
                    }
                    String effNote = item.getEffectiveNote();
                    if (!effNote.isEmpty()) {
                        sb.append("\n      📝 ").append(effNote);
                    }
                    sb.append("\n");
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    // ================= REAL-TIME CALENDAR ENGINE =================

    /**
     * Trả về thứ thực tế hôm nay theo quy ước ứng dụng: 1 = Thứ Hai ... 7 = Chủ nhật.
     */
    public static int getTodayDayOfWeek() {
        Calendar cal = Calendar.getInstance();
        int dow = cal.get(Calendar.DAY_OF_WEEK);
        if (dow == Calendar.SUNDAY) return 7;
        return dow - Calendar.MONDAY + 1;
    }

    public static String getDynamicGreetingPrefix() {
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (hour >= 5 && hour < 12) return "Chào buổi sáng";
        if (hour >= 12 && hour < 18) return "Chào buổi chiều";
        return "Chào buổi tối";
    }

    public static Calendar getCalendarForWeekDay(int dayOfWeek, int weekOffset) {
        Calendar cal = Calendar.getInstance();
        int todayDow = getTodayDayOfWeek(); // 1..7
        int diffFromMonday = 1 - todayDow;
        cal.add(Calendar.DAY_OF_YEAR, diffFromMonday + (weekOffset * 7) + (dayOfWeek - 1));
        return cal;
    }

    public static String getDayName(int dayOfWeek) {
        switch (dayOfWeek) {
            case 1: return "Thứ Hai";
            case 2: return "Thứ Ba";
            case 3: return "Thứ Tư";
            case 4: return "Thứ Năm";
            case 5: return "Thứ Sáu";
            case 6: return "Thứ Bảy";
            case 7: return "Chủ nhật";
            default: return "Thứ Hai";
        }
    }

    public static String getShortDayName(int dayOfWeek) {
        if (dayOfWeek == 7) return "CN";
        return "T" + (dayOfWeek + 1);
    }

    public static String getDateNumberForWeek(int dayOfWeek) {
        return getDateNumberForWeek(dayOfWeek, 0);
    }

    public static String getDateNumberForWeek(int dayOfWeek, int weekOffset) {
        Calendar cal = getCalendarForWeekDay(dayOfWeek, weekOffset);
        return String.format(Locale.ROOT, "%02d", cal.get(Calendar.DAY_OF_MONTH));
    }

    public static String getFullDayDateString(int dayOfWeek) {
        return getFullDayDateString(dayOfWeek, 0);
    }

    public static String getFullDayDateString(int dayOfWeek, int weekOffset) {
        Calendar cal = getCalendarForWeekDay(dayOfWeek, weekOffset);
        return String.format(Locale.ROOT, "%s, %02d/%02d/%04d",
                getDayName(dayOfWeek),
                cal.get(Calendar.DAY_OF_MONTH),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.YEAR));
    }

    public static String getTodayFullDateString() {
        return getFullDayDateString(getTodayDayOfWeek(), 0);
    }

    public static String getWeekRangeString(int weekOffset) {
        Calendar mon = getCalendarForWeekDay(1, weekOffset);
        Calendar sun = getCalendarForWeekDay(7, weekOffset);
        int m1 = mon.get(Calendar.MONTH) + 1;
        int m2 = sun.get(Calendar.MONTH) + 1;
        int y1 = mon.get(Calendar.YEAR);
        int y2 = sun.get(Calendar.YEAR);
        if (y1 != y2) {
            return String.format(Locale.ROOT, "%02d/%02d/%04d – %02d/%02d/%04d",
                    mon.get(Calendar.DAY_OF_MONTH), m1, y1,
                    sun.get(Calendar.DAY_OF_MONTH), m2, y2);
        }
        return String.format(Locale.ROOT, "%02d/%02d – %02d/%02d/%04d",
                mon.get(Calendar.DAY_OF_MONTH), m1,
                sun.get(Calendar.DAY_OF_MONTH), m2, y2);
    }
}
