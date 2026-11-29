package vn.edu.vhu.studenttimetable.model;

import vn.edu.vhu.studenttimetable.R;

public class ScheduleItem {

    public static final String SESSION_NORMAL = "NORMAL";
    public static final String SESSION_MAKEUP = "MAKEUP"; // Học bù
    public static final String SESSION_OFF = "OFF";       // Được nghỉ

    private String id;
    private String subjectId;
    private int dayOfWeek; // 1 = Thứ Hai .. 7 = Chủ nhật
    private String startTime; // e.g. "07:00"
    private String endTime;   // e.g. "07:45"
    private String room;      // e.g. "Lớp 8A1"
    private String note;
    private int reminderMinutes; // -1 = Không nhắc, 0 = Đúng giờ, 5, 10, 15, 30, 60
    private String sessionType;  // "NORMAL", "MAKEUP", "OFF"

    public ScheduleItem(String id, String subjectId, int dayOfWeek, String startTime, String endTime,
                        String room, String note, int reminderMinutes, String sessionType) {
        this.id = id;
        this.subjectId = subjectId;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.room = room;
        this.note = note;
        this.reminderMinutes = reminderMinutes;
        this.sessionType = normalizeSessionType(sessionType);
    }

    public ScheduleItem(String id, String subjectId, int dayOfWeek, String startTime, String endTime,
                        String room, String note, int reminderMinutes) {
        this(id, subjectId, dayOfWeek, startTime, endTime, room, note, reminderMinutes, SESSION_NORMAL);
    }

    public ScheduleItem(String id, String subjectId, int dayOfWeek, String startTime, String endTime,
                        String room, String note) {
        this(id, subjectId, dayOfWeek, startTime, endTime, room, note, 15, SESSION_NORMAL);
    }

    public static String normalizeSessionType(String type) {
        if (SESSION_MAKEUP.equalsIgnoreCase(type)) return SESSION_MAKEUP;
        if (SESSION_OFF.equalsIgnoreCase(type)) return SESSION_OFF;
        return SESSION_NORMAL;
    }

    public String getId() { return id; }
    public String getSubjectId() { return subjectId; }
    public void setSubjectId(String subjectId) { this.subjectId = subjectId; }

    public int getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }

    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }

    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public int getReminderMinutes() { return reminderMinutes; }
    public void setReminderMinutes(int reminderMinutes) { this.reminderMinutes = reminderMinutes; }

    public String getSessionType() {
        return normalizeSessionType(sessionType);
    }

    public void setSessionType(String sessionType) {
        this.sessionType = normalizeSessionType(sessionType);
    }

    public boolean isMakeup() {
        return SESSION_MAKEUP.equalsIgnoreCase(sessionType);
    }

    public boolean isOff() {
        return SESSION_OFF.equalsIgnoreCase(sessionType);
    }

    public boolean isSpecialSession() {
        return isMakeup() || isOff();
    }

    /**
     * Xác định buổi theo giờ bắt đầu: 0 = Sáng (<12:00), 1 = Chiều (12:00-17:29), 2 = Tối (>=17:30).
     */
    public int getTimeOfDayBucket() {
        int startMin = parseMinutes(startTime);
        if (startMin < 12 * 60) return 0;      // Buổi sáng
        if (startMin < 17 * 60 + 30) return 1; // Buổi chiều
        return 2;                              // Buổi tối
    }

    private static int parseMinutes(String t) {
        if (t == null || !t.contains(":")) return 7 * 60;
        try {
            String[] p = t.trim().split(":");
            return Integer.parseInt(p[0].trim()) * 60 + Integer.parseInt(p[1].trim());
        } catch (Exception e) {
            return 7 * 60;
        }
    }

    public String getSessionBadgeLabel() {
        if (isMakeup()) return "🔥 BUỔI HỌC BÙ";
        if (isOff()) return "🎉 ĐƯỢC NGHỈ";
        int bucket = getTimeOfDayBucket();
        if (bucket == 0) return "☀️ Buổi sáng";
        if (bucket == 1) return "🌤️ Buổi chiều";
        return "🌙 Buổi tối";
    }

    public int getSessionBgColorRes() {
        if (isMakeup()) return R.color.session_makeup_bg;
        if (isOff()) return R.color.session_off_bg;
        int bucket = getTimeOfDayBucket();
        if (bucket == 0) return R.color.session_morning_bg;
        if (bucket == 1) return R.color.session_afternoon_bg;
        return R.color.session_evening_bg;
    }

    public int getSessionAccentColorRes() {
        if (isMakeup()) return R.color.session_makeup_accent;
        if (isOff()) return R.color.session_off_accent;
        int bucket = getTimeOfDayBucket();
        if (bucket == 0) return R.color.session_morning_accent;
        if (bucket == 1) return R.color.session_afternoon_accent;
        return R.color.session_evening_accent;
    }

    public int getSessionBorderColorRes() {
        if (isMakeup()) return R.color.session_makeup_border;
        if (isOff()) return R.color.session_off_border;
        int bucket = getTimeOfDayBucket();
        if (bucket == 0) return R.color.session_morning_border;
        if (bucket == 1) return R.color.session_afternoon_border;
        return R.color.session_evening_border;
    }

    /**
     * Đảm bảo buổi bù / buổi được nghỉ luôn có ghi chú rõ ràng hiển thị cho học sinh.
     */
    public String getEffectiveNote() {
        String clean = note != null ? note.trim() : "";
        if (isMakeup()) {
            if (clean.isEmpty()) return "Buổi học bù — Nhớ kiểm tra kỹ phòng học và giờ vào lớp!";
            if (!clean.toLowerCase().contains("bù")) return "Học bù: " + clean;
            return clean;
        }
        if (isOff()) {
            if (clean.isEmpty()) return "Buổi được nghỉ — Thầy/Cô thông báo cho nghỉ tiết này.";
            if (!clean.toLowerCase().contains("nghỉ")) return "Được nghỉ: " + clean;
            return clean;
        }
        return clean;
    }

    public String getReminderDisplay() {
        if (isOff()) {
            return "Không nhắc (Tiết được nghỉ)";
        }
        if (reminderMinutes < 0) {
            return "Không nhắc";
        } else if (reminderMinutes == 0) {
            return "Đúng giờ";
        } else {
            return "Trước " + reminderMinutes + " phút";
        }
    }
}
