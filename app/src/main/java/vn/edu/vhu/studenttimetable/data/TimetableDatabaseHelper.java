package vn.edu.vhu.studenttimetable.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

import vn.edu.vhu.studenttimetable.model.NotificationItem;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;

/**
 * Cơ sở dữ liệu SQLite cục bộ dành cho Học sinh THCS (Lớp 6 - 9).
 * Lưu trữ offline 100% trên thiết bị, phân tách theo từng hồ sơ học sinh.
 */
public class TimetableDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "student_timetable_model_a.db";
    private static final int DATABASE_VERSION = 12;

    public static final String TABLE_USERS = "users";
    public static final String TABLE_SUBJECTS = "subjects";
    public static final String TABLE_SCHEDULES = "schedules";
    public static final String TABLE_NOTIFICATIONS = "notifications";
    public static final String TABLE_PENDING_DELETES = "pending_deletes";

    public TimetableDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_USERS + " ("
                + "email TEXT PRIMARY KEY, "
                + "full_name TEXT NOT NULL, "
                + "password TEXT, "
                + "avatar_base64 TEXT DEFAULT '')");

        db.execSQL("CREATE TABLE " + TABLE_SUBJECTS + " ("
                + "id TEXT PRIMARY KEY, "
                + "user_email TEXT NOT NULL, "
                + "name TEXT NOT NULL, "
                + "code TEXT NOT NULL, "
                + "credits INTEGER NOT NULL, "
                + "lecturer TEXT NOT NULL, "
                + "initials TEXT NOT NULL, "
                + "color_index INTEGER NOT NULL, "
                + "icon_code TEXT NOT NULL DEFAULT 'none')");

        db.execSQL("CREATE TABLE " + TABLE_SCHEDULES + " ("
                + "id TEXT PRIMARY KEY, "
                + "user_email TEXT NOT NULL, "
                + "subject_id TEXT NOT NULL, "
                + "day_of_week INTEGER NOT NULL, "
                + "start_time TEXT NOT NULL, "
                + "end_time TEXT NOT NULL, "
                + "room TEXT, "
                + "note TEXT, "
                + "reminder_minutes INTEGER NOT NULL DEFAULT 15, "
                + "session_type TEXT NOT NULL DEFAULT 'NORMAL')");

        db.execSQL("CREATE TABLE " + TABLE_NOTIFICATIONS + " ("
                + "id TEXT PRIMARY KEY, "
                + "user_email TEXT NOT NULL, "
                + "title TEXT NOT NULL, "
                + "message TEXT NOT NULL, "
                + "time_ago TEXT NOT NULL, "
                + "type INTEGER NOT NULL, "
                + "unread INTEGER NOT NULL, "
                + "schedule_id TEXT, "
                + "sort_order INTEGER NOT NULL)");

        createPendingDeletesTable(db);
    }

    private void createPendingDeletesTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_PENDING_DELETES + " ("
                + "user_email TEXT NOT NULL, "
                + "entity_type TEXT NOT NULL, "
                + "entity_id TEXT NOT NULL, "
                + "PRIMARY KEY (user_email, entity_type, entity_id))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion >= 8) {
            createPendingDeletesTable(db);
            if (oldVersion < 10) {
                try {
                    db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN avatar_base64 TEXT DEFAULT ''");
                } catch (Exception ignored) {}
            }
            if (oldVersion < 12) {
                // Dọn sạch toàn bộ dữ liệu mẫu & hồ sơ thử nghiệm cũ (@tkbcap2.local) nhưng giữ nguyên tài khoản thật
                String[] sampleEmails = new String[]{"minhanh@gmail.com", "minhanh.thcs@tkbcap2.local"};
                for (String sample : sampleEmails) {
                    db.delete(TABLE_NOTIFICATIONS, "user_email = ?", new String[]{sample});
                    db.delete(TABLE_SCHEDULES, "user_email = ?", new String[]{sample});
                    db.delete(TABLE_SUBJECTS, "user_email = ?", new String[]{sample});
                    db.delete(TABLE_USERS, "email = ?", new String[]{sample});
                }
                db.delete(TABLE_NOTIFICATIONS, "user_email LIKE ?", new String[]{"%@tkbcap2.local"});
                db.delete(TABLE_SCHEDULES, "user_email LIKE ?", new String[]{"%@tkbcap2.local"});
                db.delete(TABLE_SUBJECTS, "user_email LIKE ?", new String[]{"%@tkbcap2.local"});
                db.delete(TABLE_USERS, "email LIKE ?", new String[]{"%@tkbcap2.local"});
            }
            return;
        }
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PENDING_DELETES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_NOTIFICATIONS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SCHEDULES);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_SUBJECTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }

    // --- Auth & User Management ---

    public String checkUserLogin(String email, String password) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, new String[]{"full_name"}, "email = ? AND password = ?", new String[]{email, password}, null, null, null)) {
            if (c.moveToFirst()) {
                return c.getString(0);
            }
        }
        return null;
    }

    public boolean checkUserExists(String email) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, new String[]{"email"}, "email = ?", new String[]{email}, null, null, null)) {
            return c.moveToFirst();
        }
    }

    public void registerUser(String email, String name, String password) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("email", email);
        cv.put("full_name", name);
        cv.put("password", password != null ? password : "");
        db.insertWithOnConflict(TABLE_USERS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public void updateUserFullName(String email, String fullName) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("full_name", fullName);
        db.update(TABLE_USERS, cv, "email = ?", new String[]{email});
    }

    // --- Insert Helpers ---

    private void insertSubjectInternal(SQLiteDatabase db, String userEmail, Subject s) {
        ContentValues cv = new ContentValues();
        cv.put("id", s.getId());
        cv.put("user_email", userEmail);
        cv.put("name", s.getName());
        cv.put("code", s.getCode());
        cv.put("credits", s.getCredits());
        cv.put("lecturer", s.getLecturer());
        cv.put("initials", s.getInitials());
        cv.put("color_index", s.getColorIndex());
        cv.put("icon_code", s.getIconCode());
        db.insertWithOnConflict(TABLE_SUBJECTS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private void insertScheduleInternal(SQLiteDatabase db, String userEmail, ScheduleItem item) {
        ContentValues cv = new ContentValues();
        cv.put("id", item.getId());
        cv.put("user_email", userEmail);
        cv.put("subject_id", item.getSubjectId());
        cv.put("day_of_week", item.getDayOfWeek());
        cv.put("start_time", item.getStartTime());
        cv.put("end_time", item.getEndTime());
        cv.put("room", item.getRoom());
        cv.put("note", item.getNote());
        cv.put("reminder_minutes", item.getReminderMinutes());
        cv.put("session_type", item.getSessionType());
        db.insertWithOnConflict(TABLE_SCHEDULES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private void insertNotificationInternal(SQLiteDatabase db, String userEmail, NotificationItem n, long sortOrder) {
        ContentValues cv = new ContentValues();
        cv.put("id", n.getId());
        cv.put("user_email", userEmail);
        cv.put("title", n.getTitle());
        cv.put("message", n.getMessage());
        cv.put("time_ago", n.getTimeAgo());
        cv.put("type", n.getType());
        cv.put("unread", n.isUnread() ? 1 : 0);
        cv.put("schedule_id", n.getScheduleId());
        cv.put("sort_order", sortOrder);
        db.insertWithOnConflict(TABLE_NOTIFICATIONS, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // --- Load Data Methods ---

    public List<Subject> loadAllSubjects(String userEmail) {
        List<Subject> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_SUBJECTS, null, "user_email = ?", new String[]{userEmail}, null, null, "rowid ASC")) {
            int iconCol = c.getColumnIndex("icon_code");
            while (c.moveToNext()) {
                String iconCode = (iconCol >= 0 && !c.isNull(iconCol)) ? c.getString(iconCol) : "none";
                list.add(new Subject(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("name")),
                        c.getString(c.getColumnIndexOrThrow("code")),
                        c.getInt(c.getColumnIndexOrThrow("credits")),
                        c.getString(c.getColumnIndexOrThrow("lecturer")),
                        c.getString(c.getColumnIndexOrThrow("initials")),
                        c.getInt(c.getColumnIndexOrThrow("color_index")),
                        iconCode
                ));
            }
        }
        return list;
    }

    public List<ScheduleItem> loadAllSchedules(String userEmail) {
        List<ScheduleItem> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_SCHEDULES, null, "user_email = ?", new String[]{userEmail}, null, null, "start_time ASC")) {
            int sessionCol = c.getColumnIndex("session_type");
            while (c.moveToNext()) {
                String sType = (sessionCol >= 0 && !c.isNull(sessionCol))
                        ? c.getString(sessionCol)
                        : ScheduleItem.SESSION_NORMAL;
                list.add(new ScheduleItem(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("subject_id")),
                        c.getInt(c.getColumnIndexOrThrow("day_of_week")),
                        c.getString(c.getColumnIndexOrThrow("start_time")),
                        c.getString(c.getColumnIndexOrThrow("end_time")),
                        c.getString(c.getColumnIndexOrThrow("room")),
                        c.getString(c.getColumnIndexOrThrow("note")),
                        c.getInt(c.getColumnIndexOrThrow("reminder_minutes")),
                        sType
                ));
            }
        }
        return list;
    }

    public List<NotificationItem> loadAllNotifications(String userEmail) {
        List<NotificationItem> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_NOTIFICATIONS, null, "user_email = ?", new String[]{userEmail}, null, null, "sort_order DESC")) {
            while (c.moveToNext()) {
                list.add(new NotificationItem(
                        c.getString(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("title")),
                        c.getString(c.getColumnIndexOrThrow("message")),
                        c.getString(c.getColumnIndexOrThrow("time_ago")),
                        c.getInt(c.getColumnIndexOrThrow("type")),
                        c.getInt(c.getColumnIndexOrThrow("unread")) == 1,
                        c.getString(c.getColumnIndexOrThrow("schedule_id"))
                ));
            }
        }
        return list;
    }

    // --- Save / Delete Methods ---

    public void saveSubject(Subject s, String userEmail) {
        insertSubjectInternal(getWritableDatabase(), userEmail, s);
    }

    public void deleteSubjectAndSchedules(String subjectId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_SUBJECTS, "id = ?", new String[]{subjectId});
        db.delete(TABLE_SCHEDULES, "subject_id = ?", new String[]{subjectId});
    }

    public void saveSchedule(ScheduleItem item, String userEmail) {
        insertScheduleInternal(getWritableDatabase(), userEmail, item);
    }

    public void deleteSchedule(String scheduleId) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_SCHEDULES, "id = ?", new String[]{scheduleId});
    }

    public void saveNotification(NotificationItem item, String userEmail) {
        insertNotificationInternal(getWritableDatabase(), userEmail, item, System.currentTimeMillis());
    }

    public void deleteNotification(String id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_NOTIFICATIONS, "id = ?", new String[]{id});
    }

    public void clearAllNotifications(String userEmail) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_NOTIFICATIONS, "user_email = ?", new String[]{userEmail});
    }

    public void markAllNotificationsRead(String userEmail) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("unread", 0);
        db.update(TABLE_NOTIFICATIONS, cv, "user_email = ?", new String[]{userEmail});
    }

    public void markNotificationRead(String id) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("unread", 0);
        db.update(TABLE_NOTIFICATIONS, cv, "id = ?", new String[]{id});
    }

    public String getUserStoredPassword(String email) {
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, new String[]{"password"}, "email = ?", new String[]{email}, null, null, null)) {
            if (c.moveToFirst() && !c.isNull(0)) {
                return c.getString(0);
            }
        }
        return "";
    }

    public String getUserAvatarBase64(String email) {
        if (email == null || email.isEmpty()) return "";
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_USERS, new String[]{"avatar_base64"}, "email = ?", new String[]{email}, null, null, null)) {
            if (c.moveToFirst() && !c.isNull(0)) {
                return c.getString(0);
            }
        } catch (Exception ignored) {}
        return "";
    }

    public void updateUserAvatarBase64(String email, String avatarBase64) {
        if (email == null || email.isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("avatar_base64", avatarBase64 != null ? avatarBase64 : "");
        db.update(TABLE_USERS, cv, "email = ?", new String[]{email});
    }

    public void recordPendingDelete(String userEmail, String entityType, String entityId) {
        if (userEmail == null || entityType == null || entityId == null) return;
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("user_email", userEmail);
        cv.put("entity_type", entityType);
        cv.put("entity_id", entityId);
        db.insertWithOnConflict(TABLE_PENDING_DELETES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    public List<String> getPendingDeleteIds(String userEmail, String entityType) {
        List<String> ids = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        try (Cursor c = db.query(TABLE_PENDING_DELETES, new String[]{"entity_id"},
                "user_email = ? AND entity_type = ?", new String[]{userEmail, entityType}, null, null, null)) {
            while (c.moveToNext()) {
                ids.add(c.getString(0));
            }
        }
        return ids;
    }

    public void clearPendingDeletes(String userEmail) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_PENDING_DELETES, "user_email = ?", new String[]{userEmail});
    }

    public void replaceAllAccountDataFromServer(String userEmail, List<Subject> newSubjects,
                                                List<ScheduleItem> newSchedules,
                                                List<NotificationItem> newNotifications) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_SUBJECTS, "user_email = ?", new String[]{userEmail});
            db.delete(TABLE_SCHEDULES, "user_email = ?", new String[]{userEmail});
            db.delete(TABLE_NOTIFICATIONS, "user_email = ?", new String[]{userEmail});

            if (newSubjects != null) {
                for (Subject s : newSubjects) insertSubjectInternal(db, userEmail, s);
            }
            if (newSchedules != null) {
                for (ScheduleItem sch : newSchedules) insertScheduleInternal(db, userEmail, sch);
            }
            if (newNotifications != null) {
                long baseOrder = System.currentTimeMillis();
                for (int i = 0; i < newNotifications.size(); i++) {
                    insertNotificationInternal(db, userEmail, newNotifications.get(i), baseOrder - i);
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void clearAllData(String userEmail) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_NOTIFICATIONS, "user_email = ?", new String[]{userEmail});
        db.delete(TABLE_SCHEDULES, "user_email = ?", new String[]{userEmail});
        db.delete(TABLE_SUBJECTS, "user_email = ?", new String[]{userEmail});
    }
}
