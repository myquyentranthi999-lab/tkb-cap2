package vn.edu.vhu.studenttimetable.notification;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import vn.edu.vhu.studenttimetable.MainActivity;
import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.ui.ScheduleDetailActivity;

/**
 * BroadcastReceiver nhận tín hiệu từ AlarmManager để hiển thị thông báo nhắc lịch thật trên điện thoại
 * và khởi tạo lại lịch nhắc khi khởi động lại thiết bị.
 */
public class TimetableAlarmReceiver extends BroadcastReceiver {

    public static final String CHANNEL_ID = "tkb_cap2_reminders";
    public static final String ACTION_CLASS_REMINDER = "vn.edu.vhu.studenttimetable.ACTION_CLASS_REMINDER";
    public static final String ACTION_EVENING_REMINDER = "vn.edu.vhu.studenttimetable.ACTION_EVENING_REMINDER";

    public static final String EXTRA_NOTIFICATION_ID = "extra_notif_id";
    public static final String EXTRA_TITLE = "extra_title";
    public static final String EXTRA_MESSAGE = "extra_message";
    public static final String EXTRA_SCHEDULE_ID = "extra_schedule_id";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;

        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            TimetableRepository repo = TimetableRepository.getInstance();
            repo.init(context);
            ReminderScheduler.rescheduleAll(context);
            return;
        }

        ensureChannel(context);

        int notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 1001);
        String title = intent.getStringExtra(EXTRA_TITLE);
        String message = intent.getStringExtra(EXTRA_MESSAGE);
        String scheduleId = intent.getStringExtra(EXTRA_SCHEDULE_ID);

        if (title == null) title = "Nhắc lịch học TKB Cấp 2";
        if (message == null) message = "Sắp đến giờ vào tiết học, hãy chuẩn bị sách vở nhé!";

        Intent openIntent;
        if (scheduleId != null && !scheduleId.isEmpty()) {
            openIntent = new Intent(context, ScheduleDetailActivity.class);
            openIntent.putExtra(ScheduleDetailActivity.EXTRA_SCHEDULE_ID, scheduleId);
        } else {
            openIntent = new Intent(context, MainActivity.class);
        }
        openIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent contentPendingIntent = PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent);

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            NotificationManagerCompat.from(context).notify(notifId, builder.build());
        }

        // Đặt lại chuông cho tuần kế tiếp / ngày kế tiếp
        TimetableRepository.getInstance().init(context);
        ReminderScheduler.rescheduleAll(context);
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Nhắc giờ học & Soạn bài",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Thông báo nhắc trước giờ vào tiết, lịch học bù và nhắc soạn sách vở buổi tối.");
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }
}
