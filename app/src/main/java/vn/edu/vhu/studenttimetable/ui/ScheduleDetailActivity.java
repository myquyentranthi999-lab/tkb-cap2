package vn.edu.vhu.studenttimetable.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.data.THCSPresets;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;
import vn.edu.vhu.studenttimetable.viewmodel.ScheduleDetailViewModel;

public class ScheduleDetailActivity extends AppCompatActivity {

    public static final String EXTRA_SCHEDULE_ID = "extra_schedule_id";

    private ScheduleDetailViewModel viewModel;
    private String scheduleId;

    private ImageView ivDetailSubjectIcon;
    private TextView tvDetailSubjectName;
    private TextView tvDetailCodeBadge;
    private TextView tvDetailCreditsBadge;
    private MaterialCardView cardDetailSessionBanner;
    private TextView tvDetailSessionBadge;
    private TextView tvDetailSessionSub;
    private TextView tvDetailDay;
    private TextView tvDetailTime;
    private TextView tvDetailRoom;
    private TextView tvDetailLecturer;
    private TextView tvDetailReminder;
    private FrameLayout boxDetailNoteIcon;
    private ImageView ivDetailNoteIcon;
    private TextView tvDetailNoteTitle;
    private TextView tvDetailNote;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_schedule_detail);

        View statusBarScrim = findViewById(R.id.statusBarScrim);
        View bottomActions = findViewById(R.id.bottomDetailActions);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.scheduleDetailRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            statusBarScrim.getLayoutParams().height = systemBars.top;
            statusBarScrim.requestLayout();
            bottomActions.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        scheduleId = getIntent().getStringExtra(EXTRA_SCHEDULE_ID);

        ImageButton btnBackDetail = findViewById(R.id.btnBackDetail);
        ivDetailSubjectIcon = findViewById(R.id.ivDetailSubjectIcon);
        tvDetailSubjectName = findViewById(R.id.tvDetailSubjectName);
        tvDetailCodeBadge = findViewById(R.id.tvDetailCodeBadge);
        tvDetailCreditsBadge = findViewById(R.id.tvDetailCreditsBadge);
        cardDetailSessionBanner = findViewById(R.id.cardDetailSessionBanner);
        tvDetailSessionBadge = findViewById(R.id.tvDetailSessionBadge);
        tvDetailSessionSub = findViewById(R.id.tvDetailSessionSub);
        tvDetailDay = findViewById(R.id.tvDetailDay);
        tvDetailTime = findViewById(R.id.tvDetailTime);
        tvDetailRoom = findViewById(R.id.tvDetailRoom);
        tvDetailLecturer = findViewById(R.id.tvDetailLecturer);
        tvDetailReminder = findViewById(R.id.tvDetailReminder);
        boxDetailNoteIcon = findViewById(R.id.boxDetailNoteIcon);
        ivDetailNoteIcon = findViewById(R.id.ivDetailNoteIcon);
        tvDetailNoteTitle = findViewById(R.id.tvDetailNoteTitle);
        tvDetailNote = findViewById(R.id.tvDetailNote);
        MaterialButton btnEditSchedule = findViewById(R.id.btnEditSchedule);
        MaterialButton btnDeleteSchedule = findViewById(R.id.btnDeleteSchedule);

        btnBackDetail.setOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(ScheduleDetailViewModel.class);

        btnEditSchedule.setOnClickListener(v -> {
            Intent intent = new Intent(this, ScheduleFormActivity.class);
            intent.putExtra(ScheduleFormActivity.EXTRA_SCHEDULE_ID, scheduleId);
            startActivity(intent);
        });

        btnDeleteSchedule.setOnClickListener(v -> {
            ScheduleItem item = viewModel.getSchedule().getValue();
            if (item == null) return;
            Subject subject = viewModel.getSubject().getValue();
            String subjectName = subject != null ? subject.getName() : "Môn học";
            String dayName = TimetableRepository.getDayName(item.getDayOfWeek());
            String message = "Bạn có chắc chắn muốn xóa lịch học “" + subjectName
                    + "” (" + dayName + ", " + item.getStartTime() + " – " + item.getEndTime()
                    + ")? Hành động này không thể hoàn tác.";

            DeleteConfirmDialog.show(this, message, () -> viewModel.deleteSchedule(scheduleId));
        });

        viewModel.getSchedule().observe(this, item -> {
            if (item == null) {
                finish();
                return;
            }
            tvDetailDay.setText(TimetableRepository.getDayName(item.getDayOfWeek()));
            tvDetailTime.setText(item.getStartTime() + " – " + item.getEndTime());
            tvDetailReminder.setText(item.getReminderDisplay());

            String room = item.getRoom();
            tvDetailRoom.setText(room == null || room.trim().isEmpty()
                    ? TimetableRepository.getInstance().getStudentClassName()
                    : room.trim());

            int sessionBg = ContextCompat.getColor(this, item.getSessionBgColorRes());
            int sessionAccent = ContextCompat.getColor(this, item.getSessionAccentColorRes());
            int sessionBorder = ContextCompat.getColor(this, item.getSessionBorderColorRes());

            cardDetailSessionBanner.setCardBackgroundColor(sessionBg);
            cardDetailSessionBanner.setStrokeColor(sessionBorder);
            tvDetailSessionBadge.setText(item.getSessionBadgeLabel());
            tvDetailSessionBadge.setTextColor(sessionAccent);

            String effNote = item.getEffectiveNote();
            if (item.isMakeup()) {
                tvDetailSessionSub.setText("Lịch dạy/học bù nổi bật — Học sinh lưu ý đi học đầy đủ đúng giờ!");
                tvDetailSessionSub.setTextColor(sessionAccent);
                tvDetailNoteTitle.setText("🔥 Ghi chú buổi học bù");
                tvDetailNoteTitle.setTextColor(sessionAccent);
                tvDetailNote.setText(effNote);
                tvDetailNote.setTextColor(sessionAccent);
                tvDetailNote.setTypeface(null, Typeface.BOLD);
                boxDetailNoteIcon.setBackgroundTintList(ColorStateList.valueOf(sessionBg));
                ImageViewCompat.setImageTintList(ivDetailNoteIcon, ColorStateList.valueOf(sessionAccent));
            } else if (item.isOff()) {
                tvDetailSessionSub.setText("Tiết học được nghỉ — Học sinh không phải học tiết này.");
                tvDetailSessionSub.setTextColor(sessionAccent);
                tvDetailNoteTitle.setText("🎉 Ghi chú buổi được nghỉ");
                tvDetailNoteTitle.setTextColor(sessionAccent);
                tvDetailNote.setText(effNote);
                tvDetailNote.setTextColor(sessionAccent);
                tvDetailNote.setTypeface(null, Typeface.BOLD);
                boxDetailNoteIcon.setBackgroundTintList(ColorStateList.valueOf(sessionBg));
                ImageViewCompat.setImageTintList(ivDetailNoteIcon, ColorStateList.valueOf(sessionAccent));
            } else {
                tvDetailSessionSub.setText("Tiết học chính khóa • Màu buổi được cố định tự động theo khung giờ.");
                tvDetailSessionSub.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
                tvDetailNoteTitle.setText(R.string.detail_note);
                tvDetailNoteTitle.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
                tvDetailNote.setText(effNote.isEmpty()
                        ? "Chưa có dặn dò hay dụng cụ cần chuẩn bị cho tiết học này."
                        : effNote);
                tvDetailNote.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                tvDetailNote.setTypeface(null, Typeface.NORMAL);
                boxDetailNoteIcon.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.pastel_pink)));
                ImageViewCompat.setImageTintList(ivDetailNoteIcon, ColorStateList.valueOf(ContextCompat.getColor(this, R.color.accent_pink)));
            }
        });

        viewModel.getSubject().observe(this, subject -> {
            if (subject != null) {
                if (ivDetailSubjectIcon != null) {
                    if (subject.hasIcon()) {
                        ivDetailSubjectIcon.setImageResource(subject.getIconDrawableRes());
                        ivDetailSubjectIcon.setVisibility(View.VISIBLE);
                    } else {
                        ivDetailSubjectIcon.setVisibility(View.GONE);
                    }
                }
                tvDetailSubjectName.setText(subject.getName());
                int subIdx = Math.abs(subject.getColorIndex()) % THCSPresets.FIXED_COLOR_NAMES.length;
                tvDetailCodeBadge.setText(subject.getCode() + " • " + THCSPresets.FIXED_COLOR_NAMES[subIdx]);
                tvDetailCreditsBadge.setText(subject.getCredits() + " tiết/tuần");
                String teacher = subject.getLecturer();
                tvDetailLecturer.setText(teacher == null || teacher.trim().isEmpty()
                        ? "Chưa ghi tên Thầy/Cô"
                        : teacher);
            }
        });

        viewModel.getDeleteSuccess().observe(this, success -> {
            if (Boolean.TRUE.equals(success)) {
                finish();
            }
        });

        viewModel.loadSchedule(scheduleId);
    }

    @Override
    protected void onResume() {
        super.onResume();
        viewModel.loadSchedule(scheduleId);
    }
}
