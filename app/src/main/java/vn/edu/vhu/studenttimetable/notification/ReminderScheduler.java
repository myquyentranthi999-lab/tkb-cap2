package vn.edu.vhu.studenttimetable.notification;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import java.util.Calendar;
import java.util.List;

import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;

/**
 * Bộ lập lịch thông báo tự động cho các tiết học trong tuần và nhắc soạn bài 20:00 mỗi tối.
 */
public class ReminderScheduler {

    private static final int EVENING_ALARM_ID = 990001;

    public static void rescheduleAll(Context context) {
        if (context == null) return;
        Context appContext = context.getApplicationContext();
        TimetableAlarmReceiver.ensureChannel(appContext);

        AlarmManager alarmManager = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        TimetableRepository repo = TimetableRepository.getInstance();
        List<ScheduleItem> schedules = repo.getAllSchedules();

        // Hủy hoặc cập nhật từng lịch nhắc tiết học
        for (ScheduleItem item : schedules) {
            int alarmId = computeAlarmId(item.getId());
            cancelClassAlarm(appContext, alarmManager, alarmId);

            if (!repo.isLoggedIn() || !repo.isReminderEnabled()) continue;
            if (item.isOff() || item.getReminderMinutes() < 0) continue;

            long triggerMillis = computeNextTriggerMillis(item.getDayOfWeek(), item.getStartTime(), item.getReminderMinutes());
            if (triggerMillis <= System.currentTimeMillis()) continue;

            Subject sub = repo.getSubjectById(item.getSubjectId());
            String subName = sub != null ? sub.getName() : "Môn học";
            String prefix = item.isMakeup() ? "🔥 Sắp tới giờ HỌC BÙ: " : "⏰ Sắp vào tiết: ";
            String title = prefix + subName;

            String roomPart = (item.getRoom() != null && !item.getRoom().trim().isEmpty())
                    ? " tại " + item.getRoom().trim() : "";
            String message = "Bắt đầu lúc " + item.getStartTime() + roomPart + ".";
            String effNote = item.getEffectiveNote();
            if (!effNote.isEmpty()) {
                message += " 📝 " + effNote;
            }

            Intent intent = new Intent(appContext, TimetableAlarmReceiver.class);
            intent.setAction(TimetableAlarmReceiver.ACTION_CLASS_REMINDER);
            intent.putExtra(TimetableAlarmReceiver.EXTRA_NOTIFICATION_ID, alarmId);
            intent.putExtra(TimetableAlarmReceiver.EXTRA_TITLE, title);
            intent.putExtra(TimetableAlarmReceiver.EXTRA_MESSAGE, message);
            intent.putExtra(TimetableAlarmReceiver.EXTRA_SCHEDULE_ID, item.getId());

            PendingIntent pi = PendingIntent.getBroadcast(
                    appContext,
                    alarmId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            scheduleSafe(alarmManager, triggerMillis, pi);
        }

        // Lịch nhắc soạn sách vở 20:00 tối hằng ngày
        cancelEveningAlarm(appContext, alarmManager);
        if (repo.isLoggedIn() && repo.isTomorrowReminderEnabled() && !schedules.isEmpty()) {
            Calendar evening = Calendar.getInstance();
            evening.set(Calendar.HOUR_OF_DAY, 20);
            evening.set(Calendar.MINUTE, 0);
            evening.set(Calendar.SECOND, 0);
            evening.set(Calendar.MILLISECOND, 0);
            if (evening.getTimeInMillis() <= System.currentTimeMillis()) {
                evening.add(Calendar.DAY_OF_YEAR, 1);
            }

            int tomorrowDow = getAppDayOfWeek(evening) % 7 + 1;
            List<ScheduleItem> tomorrowClasses = repo.getSchedulesByDay(tomorrowDow);
            int activeCount = 0;
            for (ScheduleItem s : tomorrowClasses) {
                if (!s.isOff()) activeCount++;
            }

            if (activeCount > 0) {
                Intent intent = new Intent(appContext, TimetableAlarmReceiver.class);
                intent.setAction(TimetableAlarmReceiver.ACTION_EVENING_REMINDER);
                intent.putExtra(TimetableAlarmReceiver.EXTRA_NOTIFICATION_ID, EVENING_ALARM_ID);
                intent.putExtra(TimetableAlarmReceiver.EXTRA_TITLE, "🎒 Nhắc soạn sách vở cho ngày mai");
                intent.putExtra(TimetableAlarmReceiver.EXTRA_MESSAGE,
                        "Ngày mai (" + TimetableRepository.getDayName(tomorrowDow) + ") có " + activeCount + " tiết học. Nhớ kiểm tra thời khóa biểu và chuẩn bị dụng cụ nhé!");

                PendingIntent pi = PendingIntent.getBroadcast(
                        appContext,
                        EVENING_ALARM_ID,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
                );
                scheduleSafe(alarmManager, evening.getTimeInMillis(), pi);
            }
        }
    }

    public static void cancelSingleSchedule(Context context, String scheduleId) {
        if (context == null || scheduleId == null) return;
        Context appContext = context.getApplicationContext();
        AlarmManager am = (AlarmManager) appContext.getSystemService(Context.ALARM_SERVICE);
        if (am != null) {
            cancelClassAlarm(appContext, am, computeAlarmId(scheduleId));
        }
    }

    private static void cancelClassAlarm(Context context, AlarmManager am, int alarmId) {
        Intent intent = new Intent(context, TimetableAlarmReceiver.class);
        intent.setAction(TimetableAlarmReceiver.ACTION_CLASS_REMINDER);
        PendingIntent pi = PendingIntent.getBroadcast(
                context,
                alarmId,
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );
        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    private static void cancelEveningAlarm(Context context, AlarmManager am) {
        Intent intent = new Intent(context, TimetableAlarmReceiver.class);
        intent.setAction(TimetableAlarmReceiver.ACTION_EVENING_REMINDER);
        PendingIntent pi = PendingIntent.getBroadcast(
                context,
                EVENING_ALARM_ID,
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );
        if (pi != null) {
            am.cancel(pi);
            pi.cancel();
        }
    }

    private static void scheduleSafe(AlarmManager am, long triggerAtMillis, PendingIntent pi) {
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        } catch (SecurityException ignored) {
            am.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi);
        }
    }

    private static long computeNextTriggerMillis(int targetAppDayOfWeek, String startTime, int reminderMinutes) {
        if (startTime == null || !startTime.contains(":")) return -1L;
        try {
            String[] parts = startTime.trim().split(":");
            int hour = Integer.parseInt(parts[0].trim());
            int minute = Integer.parseInt(parts[1].trim());

            Calendar now = Calendar.getInstance();
            Calendar target = (Calendar) now.clone();
            int currentAppDow = getAppDayOfWeek(now);
            int daysAhead = targetAppDayOfWeek - currentAppDow;
            if (daysAhead < 0) daysAhead += 7;

            target.add(Calendar.DAY_OF_YEAR, daysAhead);
            target.set(Calendar.HOUR_OF_DAY, hour);
            target.set(Calendar.MINUTE, minute);
            target.set(Calendar.SECOND, 0);
            target.set(Calendar.MILLISECOND, 0);
            target.add(Calendar.MINUTE, -Math.max(0, reminderMinutes));

            if (target.getTimeInMillis() <= now.getTimeInMillis()) {
                target.add(Calendar.DAY_OF_YEAR, 7);
            }
            return target.getTimeInMillis();
        } catch (Exception e) {
            return -1L;
        }
    }

    private static int getAppDayOfWeek(Calendar cal) {
        int dow = cal.get(Calendar.DAY_OF_WEEK);
        if (dow == Calendar.SUNDAY) return 7;
        return dow - Calendar.MONDAY + 1;
    }

    private static int computeAlarmId(String scheduleId) {
        return 100000 + (Math.abs(scheduleId != null ? scheduleId.hashCode() : 0) % 800000);
    }
}
