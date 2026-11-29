package vn.edu.vhu.studenttimetable.model;

public class NotificationItem {
    public static final int TYPE_REMINDER_SOON = 0;     // Blue clock icon
    public static final int TYPE_REMINDER_TOMORROW = 1; // Green calendar icon
    public static final int TYPE_SAVED = 2;             // Orange check icon

    private final String id;
    private final String title;
    private final String message;
    private final String timeAgo;
    private final int type;
    private boolean unread;
    private String scheduleId;

    public NotificationItem(String id, String title, String message, String timeAgo, int type, boolean unread, String scheduleId) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.timeAgo = timeAgo;
        this.type = type;
        this.unread = unread;
        this.scheduleId = scheduleId;
    }

    public NotificationItem(String id, String title, String message, String timeAgo, int type, boolean unread) {
        this(id, title, message, timeAgo, type, unread, null);
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getTimeAgo() {
        return timeAgo;
    }

    public int getType() {
        return type;
    }

    public boolean isUnread() {
        return unread;
    }

    public void setUnread(boolean unread) {
        this.unread = unread;
    }

    public String getScheduleId() {
        return scheduleId;
    }

    public void setScheduleId(String scheduleId) {
        this.scheduleId = scheduleId;
    }
}
