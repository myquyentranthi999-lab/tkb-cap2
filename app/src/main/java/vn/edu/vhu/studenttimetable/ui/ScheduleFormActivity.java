package vn.edu.vhu.studenttimetable.ui;

import android.app.TimePickerDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.data.THCSPresets;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;
import vn.edu.vhu.studenttimetable.viewmodel.ScheduleFormViewModel;

public class ScheduleFormActivity extends AppCompatActivity {

    public static final String EXTRA_SCHEDULE_ID = "extra_schedule_id";
    public static final String EXTRA_DEFAULT_DAY = "extra_default_day";

    private ScheduleFormViewModel viewModel;

    private String scheduleId;
    private int selectedDayOfWeek = 0; // 1..7
    private String selectedStartTime = "";
    private String selectedEndTime = "";
    private int selectedReminderMinutes = 15;
    private String selectedSessionType = ScheduleItem.SESSION_NORMAL;
    private int selectedColorIndex = 0;

    private TextView tvFormTitle;
    private LinearLayout quickSubjectsRow;
    private LinearLayout quickPeriodsRow;
    private LinearLayout boxSubjectName;
    private EditText etSubjectName;
    private TextView tvSubjectError;
    private EditText etLecturer;
    private LinearLayout boxSelectDay;
    private TextView tvSelectedDay;
    private TextView tvDayError;
    private LinearLayout boxStartTime;
    private TextView tvStartTimeInput;
    private LinearLayout boxEndTime;
    private TextView tvEndTimeInput;
    private TextView tvEndTimeError;
    private LinearLayout boxSelectReminder;
    private TextView tvSelectedReminder;
    private EditText etRoom;
    private TextView tvNoteLabel;
    private TextView tvNoteSpecialHint;
    private EditText etNote;

    private MaterialCardView cardSessionNormal;
    private MaterialCardView cardSessionMakeup;
    private MaterialCardView cardSessionOff;
    private MaterialCardView cardLiveColorPreview;
    private View viewPreviewSessionDot;
    private TextView tvPreviewSessionColor;
    private View viewPreviewSubjectDot;
    private TextView tvPreviewSubjectColor;

    private IconPickerHelper iconPickerHelper;
    private String selectedIconCode = "none";

    private final List<LinearLayout> subjectChipViews = new ArrayList<>();
    private final List<String> subjectChipNames = new ArrayList<>();
    private final List<TextView> periodChipViews = new ArrayList<>();

    private static final String[] REMINDER_LABELS = {
            "Không nhắc", "Đúng giờ", "Trước 5 phút", "Trước 10 phút", "Trước 15 phút", "Trước 30 phút", "Trước 60 phút"
    };
    private static final int[] REMINDER_VALUES = {
            -1, 0, 5, 10, 15, 30, 60
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_schedule_form);

        View statusBarScrim = findViewById(R.id.statusBarScrim);
        View bottomActionBar = findViewById(R.id.bottomActionBar);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.scheduleFormRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            statusBarScrim.getLayoutParams().height = systemBars.top;
            statusBarScrim.requestLayout();
            bottomActionBar.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        scheduleId = getIntent().getStringExtra(EXTRA_SCHEDULE_ID);

        ImageButton btnBack = findViewById(R.id.btnBack);
        tvFormTitle = findViewById(R.id.tvFormTitle);
        quickSubjectsRow = findViewById(R.id.quickSubjectsRow);
        quickPeriodsRow = findViewById(R.id.quickPeriodsRow);

        boxSubjectName = findViewById(R.id.boxSubjectName);
        etSubjectName = findViewById(R.id.etSubjectName);
        tvSubjectError = findViewById(R.id.tvSubjectError);
        etLecturer = findViewById(R.id.etLecturer);

        cardSessionNormal = findViewById(R.id.cardSessionNormal);
        cardSessionMakeup = findViewById(R.id.cardSessionMakeup);
        cardSessionOff = findViewById(R.id.cardSessionOff);
        cardLiveColorPreview = findViewById(R.id.cardLiveColorPreview);
        viewPreviewSessionDot = findViewById(R.id.viewPreviewSessionDot);
        tvPreviewSessionColor = findViewById(R.id.tvPreviewSessionColor);
        viewPreviewSubjectDot = findViewById(R.id.viewPreviewSubjectDot);
        tvPreviewSubjectColor = findViewById(R.id.tvPreviewSubjectColor);

        boxSelectDay = findViewById(R.id.boxSelectDay);
        tvSelectedDay = findViewById(R.id.tvSelectedDay);
        tvDayError = findViewById(R.id.tvDayError);

        boxStartTime = findViewById(R.id.boxStartTime);
        tvStartTimeInput = findViewById(R.id.tvStartTimeInput);
        boxEndTime = findViewById(R.id.boxEndTime);
        tvEndTimeInput = findViewById(R.id.tvEndTimeInput);
        tvEndTimeError = findViewById(R.id.tvEndTimeError);

        boxSelectReminder = findViewById(R.id.boxSelectReminder);
        tvSelectedReminder = findViewById(R.id.tvSelectedReminder);

        etRoom = findViewById(R.id.etRoom);
        tvNoteLabel = findViewById(R.id.tvNoteLabel);
        tvNoteSpecialHint = findViewById(R.id.tvNoteSpecialHint);
        etNote = findViewById(R.id.etNote);
        MaterialButton btnCancel = findViewById(R.id.btnCancel);
        MaterialButton btnSave = findViewById(R.id.btnSave);

        LinearLayout iconPickerContainer = findViewById(R.id.iconPickerContainer);
        iconPickerHelper = new IconPickerHelper(this, iconPickerContainer, code -> selectedIconCode = code);

        cardSessionNormal.setOnClickListener(v -> applySessionType(ScheduleItem.SESSION_NORMAL, true));
        cardSessionMakeup.setOnClickListener(v -> applySessionType(ScheduleItem.SESSION_MAKEUP, true));
        cardSessionOff.setOnClickListener(v -> applySessionType(ScheduleItem.SESSION_OFF, true));

        etSubjectName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                selectedColorIndex = THCSPresets.resolveFixedColorIndex(s != null ? s.toString() : "");
                updateLiveColorPreview();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnBack.setOnClickListener(v -> finish());
        btnCancel.setOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(ScheduleFormViewModel.class);

        buildQuickSubjectChips();
        buildQuickPeriodChips();

        selectedReminderMinutes = viewModel.getDefaultReminderMinutes();
        updateReminderUI();
        applySessionType(ScheduleItem.SESSION_NORMAL, false);
        updateIconPickerUI(selectedIconCode);

        if (scheduleId != null) {
            tvFormTitle.setText(R.string.edit_schedule_title);
            viewModel.loadSchedule(scheduleId);
        } else {
            tvFormTitle.setText(R.string.add_schedule_title);
            etRoom.setHint("Mặc định: " + viewModel.getDefaultRoomName());
            int defaultDay = getIntent().getIntExtra(EXTRA_DEFAULT_DAY, 0);
            if (defaultDay >= 1 && defaultDay <= 7) {
                applySelectedDay(defaultDay);
            } else {
                applySelectedDay(TimetableRepository.getTodayDayOfWeek());
            }
        }

        viewModel.getSchedule().observe(this, existing -> {
            if (existing != null) {
                applySelectedDay(existing.getDayOfWeek());
                applyStartTime(existing.getStartTime());
                applyEndTime(existing.getEndTime());
                syncPeriodChipHighlight();
                selectedReminderMinutes = existing.getReminderMinutes();
                updateReminderUI();
                etRoom.setText(existing.getRoom());
                etNote.setText(existing.getNote());
                applySessionType(existing.getSessionType(), false);

                Subject sub = TimetableRepository.getInstance().getSubjectById(existing.getSubjectId());
                if (sub != null) {
                    etSubjectName.setText(sub.getName());
                    etLecturer.setText(sub.getLecturer());
                    selectedColorIndex = THCSPresets.resolveFixedColorIndex(sub.getName());
                    selectedIconCode = sub.getIconCode();
                    updateIconPickerUI(selectedIconCode);
                    highlightSubjectChip(sub.getName());
                    updateLiveColorPreview();
                }
            }
        });

        viewModel.getSubjectError().observe(this, error -> {
            if (error != null) {
                tvSubjectError.setText(error);
                tvSubjectError.setVisibility(View.VISIBLE);
                boxSubjectName.setBackgroundResource(R.drawable.bg_input_field_error);
            } else {
                tvSubjectError.setVisibility(View.GONE);
                boxSubjectName.setBackgroundResource(R.drawable.bg_input_field);
            }
        });

        viewModel.getTimeError().observe(this, error -> {
            if (error != null) {
                tvEndTimeError.setText(error);
                tvEndTimeError.setVisibility(View.VISIBLE);
                boxEndTime.setBackgroundResource(R.drawable.bg_input_field_error);
            } else {
                tvEndTimeError.setVisibility(View.GONE);
                boxEndTime.setBackgroundResource(R.drawable.bg_input_field);
            }
        });

        viewModel.getConflictSchedule().observe(this, conflict -> {
            if (conflict != null) {
                AppDialogHelper.showScheduleConflictDialog(this, conflict, () -> executeSave(true));
            }
        });

        viewModel.getSaveSuccess().observe(this, success -> {
            if (Boolean.TRUE.equals(success)) {
                finish();
            }
        });

        boxSelectDay.setOnClickListener(v -> showDayPicker());
        boxStartTime.setOnClickListener(v -> showTimePicker(true));
        boxEndTime.setOnClickListener(v -> showTimePicker(false));
        boxSelectReminder.setOnClickListener(v -> showReminderPicker());

        btnSave.setOnClickListener(v -> executeSave(false));
    }

    private void applySessionType(String sessionType, boolean userTapped) {
        if (ScheduleItem.SESSION_MAKEUP.equalsIgnoreCase(sessionType)) {
            selectedSessionType = ScheduleItem.SESSION_MAKEUP;
        } else if (ScheduleItem.SESSION_OFF.equalsIgnoreCase(sessionType)) {
            selectedSessionType = ScheduleItem.SESSION_OFF;
        } else {
            selectedSessionType = ScheduleItem.SESSION_NORMAL;
        }

        int white = ContextCompat.getColor(this, R.color.surface_white);
        int divider = ContextCompat.getColor(this, R.color.divider_color);

        // Style 3 cards
        boolean isNormal = ScheduleItem.SESSION_NORMAL.equals(selectedSessionType);
        boolean isMakeup = ScheduleItem.SESSION_MAKEUP.equals(selectedSessionType);
        boolean isOff = ScheduleItem.SESSION_OFF.equals(selectedSessionType);

        cardSessionNormal.setCardBackgroundColor(isNormal
                ? ContextCompat.getColor(this, R.color.session_morning_bg) : white);
        cardSessionNormal.setStrokeColor(isNormal
                ? ContextCompat.getColor(this, R.color.session_morning_accent) : divider);
        cardSessionNormal.setStrokeWidth(dpToPx(isNormal ? 2f : 1.2f));

        cardSessionMakeup.setCardBackgroundColor(isMakeup
                ? ContextCompat.getColor(this, R.color.session_makeup_bg) : white);
        cardSessionMakeup.setStrokeColor(isMakeup
                ? ContextCompat.getColor(this, R.color.session_makeup_accent) : divider);
        cardSessionMakeup.setStrokeWidth(dpToPx(isMakeup ? 2.2f : 1.2f));

        cardSessionOff.setCardBackgroundColor(isOff
                ? ContextCompat.getColor(this, R.color.session_off_bg) : white);
        cardSessionOff.setStrokeColor(isOff
                ? ContextCompat.getColor(this, R.color.session_off_accent) : divider);
        cardSessionOff.setStrokeWidth(dpToPx(isOff ? 2.2f : 1.2f));

        // Update Note label & hint for special sessions
        String currentNote = etNote.getText().toString().trim();
        if (isMakeup) {
            tvNoteLabel.setText("🔥 Ghi chú buổi học bù (Hiển thị nổi bật)");
            tvNoteLabel.setTextColor(ContextCompat.getColor(this, R.color.session_makeup_accent));
            tvNoteSpecialHint.setVisibility(View.VISIBLE);
            tvNoteSpecialHint.setTextColor(ContextCompat.getColor(this, R.color.session_makeup_accent));
            tvNoteSpecialHint.setText("Thẻ lịch sẽ tô màu CAM nổi bật kèm dòng ghi chú học bù bên dưới.");
            etNote.setHint("Ví dụ: Buổi học bù tiết tuần trước nghỉ lễ, nhớ mang đầy đủ dụng cụ...");
            if (userTapped && (currentNote.isEmpty() || currentNote.startsWith("Buổi được nghỉ:"))) {
                etNote.setText("Buổi học bù: ");
                etNote.setSelection(etNote.getText().length());
            }
        } else if (isOff) {
            tvNoteLabel.setText("🎉 Ghi chú buổi được nghỉ (Hiển thị nổi bật)");
            tvNoteLabel.setTextColor(ContextCompat.getColor(this, R.color.session_off_accent));
            tvNoteSpecialHint.setVisibility(View.VISIBLE);
            tvNoteSpecialHint.setTextColor(ContextCompat.getColor(this, R.color.session_off_accent));
            tvNoteSpecialHint.setText("Thẻ lịch sẽ tô màu ĐỎ HỒNG nổi bật kèm thông báo được nghỉ.");
            etNote.setHint("Ví dụ: Buổi được nghỉ do giáo viên đi họp chuyên môn cấp Quận...");
            if (userTapped && (currentNote.isEmpty() || currentNote.startsWith("Buổi học bù:"))) {
                etNote.setText("Buổi được nghỉ: ");
                etNote.setSelection(etNote.getText().length());
            }
        } else {
            tvNoteLabel.setText(R.string.label_note);
            tvNoteLabel.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            tvNoteSpecialHint.setVisibility(View.GONE);
            etNote.setHint(R.string.hint_note);
            if (userTapped && (currentNote.equals("Buổi học bù:") || currentNote.equals("Buổi được nghỉ:"))) {
                etNote.setText("");
            }
        }

        updateLiveColorPreview();
    }

    private void updateLiveColorPreview() {
        String previewTime = (selectedStartTime != null && !selectedStartTime.isEmpty()) ? selectedStartTime : "07:00";
        ScheduleItem probe = new ScheduleItem("probe", "sub", 1, previewTime, "07:45", "", "", 15, selectedSessionType);

        int sessionBg = ContextCompat.getColor(this, probe.getSessionBgColorRes());
        int sessionAccent = ContextCompat.getColor(this, probe.getSessionAccentColorRes());
        int sessionBorder = ContextCompat.getColor(this, probe.getSessionBorderColorRes());

        cardLiveColorPreview.setCardBackgroundColor(sessionBg);
        cardLiveColorPreview.setStrokeColor(sessionBorder);
        viewPreviewSessionDot.setBackgroundTintList(ColorStateList.valueOf(sessionAccent));
        tvPreviewSessionColor.setTextColor(sessionAccent);

        String sessionDesc;
        if (probe.isMakeup()) {
            sessionDesc = "Màu buổi: 🔥 BUỔI HỌC BÙ (Cam nổi bật)";
        } else if (probe.isOff()) {
            sessionDesc = "Màu buổi: 🎉 ĐƯỢC NGHỈ (Đỏ hồng nổi bật)";
        } else {
            int bucket = probe.getTimeOfDayBucket();
            if (bucket == 0) {
                sessionDesc = "Màu buổi cố định: ☀️ Buổi sáng (Xanh da trời)";
            } else if (bucket == 1) {
                sessionDesc = "Màu buổi cố định: 🌤️ Buổi chiều (Xanh ngọc)";
            } else {
                sessionDesc = "Màu buổi cố định: 🌙 Buổi tối (Tím chàm)";
            }
        }
        tvPreviewSessionColor.setText(sessionDesc);

        int safeSubIdx = Math.abs(selectedColorIndex) % TimetableRepository.ACCENT_COLORS.length;
        int subjectAccent = ContextCompat.getColor(this, TimetableRepository.ACCENT_COLORS[safeSubIdx]);
        String colorName = THCSPresets.FIXED_COLOR_NAMES[safeSubIdx % THCSPresets.FIXED_COLOR_NAMES.length];
        viewPreviewSubjectDot.setBackgroundTintList(ColorStateList.valueOf(subjectAccent));
        tvPreviewSubjectColor.setText("Màu môn cố định: " + colorName + " (Tự động theo môn)");
    }

    private void buildQuickSubjectChips() {
        if (quickSubjectsRow == null) return;
        quickSubjectsRow.removeAllViews();
        subjectChipViews.clear();
        subjectChipNames.clear();

        List<Subject> existingSubjects = TimetableRepository.getInstance().getAllSubjects();
        for (Subject s : existingSubjects) {
            addSubjectChipView(s.getName(), s.getColorIndex(), s.getIconCode(), s.getLecturer(), null);
        }
        for (THCSPresets.SubjectPreset p : THCSPresets.SUBJECTS) {
            boolean alreadyAdded = false;
            for (String existingName : subjectChipNames) {
                if (existingName.equalsIgnoreCase(p.name)) {
                    alreadyAdded = true;
                    break;
                }
            }
            if (!alreadyAdded) {
                addSubjectChipView(p.name, p.fixedColorIndex, p.iconCode, "", p.defaultNote);
            }
        }
    }

    private void addSubjectChipView(String name, int colorIdx, String iconCode, String lecturer, String presetNote) {
        LinearLayout chip = new LinearLayout(this);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackgroundResource(R.drawable.bg_chip_unselected);
        chip.setPadding(dpToPx(11), dpToPx(7), dpToPx(12), dpToPx(7));
        chip.setClickable(true);
        chip.setFocusable(true);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.setMarginEnd(dpToPx(8));
        chip.setLayoutParams(lp);

        if (iconCode != null && !iconCode.isEmpty() && !"none".equalsIgnoreCase(iconCode)) {
            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dpToPx(18), dpToPx(18));
            ivLp.setMarginEnd(dpToPx(6));
            iv.setLayoutParams(ivLp);
            iv.setImageResource(Subject.getIconDrawableRes(iconCode));
            chip.addView(iv);
        }

        TextView tv = new TextView(this);
        tv.setText(name);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        chip.addView(tv);

        chip.setOnClickListener(v -> {
            etSubjectName.setText(name);
            tvSubjectError.setVisibility(View.GONE);
            boxSubjectName.setBackgroundResource(R.drawable.bg_input_field);

            Subject savedSub = TimetableRepository.getInstance().findSubjectByName(name);
            selectedColorIndex = THCSPresets.resolveFixedColorIndex(name);
            if (savedSub != null) {
                if (savedSub.getLecturer() != null && !savedSub.getLecturer().isEmpty()) {
                    etLecturer.setText(savedSub.getLecturer());
                }
                selectedIconCode = savedSub.getIconCode();
            } else {
                if (lecturer != null && !lecturer.isEmpty()) {
                    etLecturer.setText(lecturer);
                }
                selectedIconCode = iconCode != null ? iconCode : "none";
            }

            if (ScheduleItem.SESSION_NORMAL.equals(selectedSessionType)) {
                THCSPresets.SubjectPreset p = THCSPresets.findByName(name);
                if (etNote.getText().toString().trim().isEmpty()) {
                    String hintNote = p != null ? p.defaultNote : presetNote;
                    if (hintNote != null && !hintNote.isEmpty()) {
                        etNote.setHint("Gợi ý: " + hintNote);
                    }
                }
            }

            updateLiveColorPreview();
            updateIconPickerUI(selectedIconCode);
            highlightSubjectChip(name);
        });

        subjectChipViews.add(chip);
        subjectChipNames.add(name);
        quickSubjectsRow.addView(chip);
    }

    private void highlightSubjectChip(String activeName) {
        for (int i = 0; i < subjectChipViews.size(); i++) {
            LinearLayout chip = subjectChipViews.get(i);
            boolean active = subjectChipNames.get(i).equalsIgnoreCase(activeName);
            chip.setBackgroundResource(active ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
            for (int c = 0; c < chip.getChildCount(); c++) {
                View child = chip.getChildAt(c);
                if (child instanceof TextView) {
                    ((TextView) child).setTextColor(ContextCompat.getColor(
                            this,
                            active ? R.color.white : R.color.text_primary
                    ));
                }
            }
        }
    }

    private void buildQuickPeriodChips() {
        if (quickPeriodsRow == null) return;
        quickPeriodsRow.removeAllViews();
        periodChipViews.clear();

        for (int i = 0; i < THCSPresets.PERIOD_SLOTS.length; i++) {
            final THCSPresets.PeriodSlot slot = THCSPresets.PERIOD_SLOTS[i];
            TextView chip = new TextView(this);
            chip.setText(slot.shortLabel + " (" + slot.startTime + ")");
            chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
            chip.setTypeface(null, Typeface.BOLD);
            chip.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            chip.setBackgroundResource(R.drawable.bg_chip_unselected);
            chip.setPadding(dpToPx(12), dpToPx(7), dpToPx(12), dpToPx(7));
            chip.setClickable(true);
            chip.setFocusable(true);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd(dpToPx(8));
            chip.setLayoutParams(lp);

            chip.setOnClickListener(v -> {
                applyStartTime(slot.startTime);
                applyEndTime(slot.endTime);
                validateTimes();
                syncPeriodChipHighlight();
            });

            periodChipViews.add(chip);
            quickPeriodsRow.addView(chip);
        }
    }

    private void syncPeriodChipHighlight() {
        for (int i = 0; i < periodChipViews.size() && i < THCSPresets.PERIOD_SLOTS.length; i++) {
            THCSPresets.PeriodSlot slot = THCSPresets.PERIOD_SLOTS[i];
            boolean match = slot.startTime.equals(selectedStartTime) && slot.endTime.equals(selectedEndTime);
            TextView chip = periodChipViews.get(i);
            chip.setBackgroundResource(match ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
            chip.setTextColor(ContextCompat.getColor(this, match ? R.color.white : R.color.text_secondary));
        }
    }

    private void updateIconPickerUI(String selectedCode) {
        if (iconPickerHelper != null) {
            iconPickerHelper.setSelectedIconCode(selectedCode);
        }
    }

    private void showDayPicker() {
        final String[] days = new String[]{
                "Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật"
        };
        new AlertDialog.Builder(this)
                .setTitle("Chọn thứ trong tuần")
                .setItems(days, (dialog, which) -> applySelectedDay(which + 1))
                .show();
    }

    private void applySelectedDay(int dayOfWeek) {
        selectedDayOfWeek = dayOfWeek;
        tvSelectedDay.setText(TimetableRepository.getDayName(dayOfWeek));
        tvSelectedDay.setTextColor(ContextCompat.getColor(this, R.color.text_primary));

        tvDayError.setVisibility(View.GONE);
        boxSelectDay.setBackgroundResource(R.drawable.bg_input_field);
    }

    private void showTimePicker(boolean isStart) {
        int hour = 7;
        int minute = isStart ? 0 : 45;
        String current = isStart ? selectedStartTime : selectedEndTime;
        if (current != null && current.contains(":")) {
            String[] parts = current.split(":");
            try {
                hour = Integer.parseInt(parts[0]);
                minute = Integer.parseInt(parts[1]);
            } catch (NumberFormatException ignored) {}
        }

        TimePickerDialog dialog = new TimePickerDialog(
                this,
                (view, hourOfDay, minuteOfHour) -> {
                    String formatted = String.format(Locale.ROOT, "%02d:%02d", hourOfDay, minuteOfHour);
                    if (isStart) {
                        applyStartTime(formatted);
                    } else {
                        applyEndTime(formatted);
                    }
                    validateTimes();
                    syncPeriodChipHighlight();
                },
                hour,
                minute,
                true);
        dialog.show();
    }

    private void applyStartTime(String time) {
        selectedStartTime = time;
        tvStartTimeInput.setText(time);
        tvStartTimeInput.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        updateLiveColorPreview();
    }

    private void applyEndTime(String time) {
        selectedEndTime = time;
        tvEndTimeInput.setText(time);
        tvEndTimeInput.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
    }

    private boolean validateTimes() {
        if (!selectedStartTime.isEmpty() && !selectedEndTime.isEmpty()) {
            int startMin = TimetableRepository.timeToMinutes(selectedStartTime);
            int endMin = TimetableRepository.timeToMinutes(selectedEndTime);
            if (endMin <= startMin) {
                tvEndTimeError.setVisibility(View.VISIBLE);
                boxEndTime.setBackgroundResource(R.drawable.bg_input_field_error);
                return false;
            } else {
                tvEndTimeError.setVisibility(View.GONE);
                boxEndTime.setBackgroundResource(R.drawable.bg_input_field);
                return true;
            }
        }
        return true;
    }

    private void showReminderPicker() {
        new AlertDialog.Builder(this)
                .setTitle("Nhắc trước giờ vào tiết")
                .setItems(REMINDER_LABELS, (dialog, which) -> {
                    selectedReminderMinutes = REMINDER_VALUES[which];
                    tvSelectedReminder.setText(REMINDER_LABELS[which]);
                })
                .show();
    }

    private void updateReminderUI() {
        if (selectedReminderMinutes < 0) {
            tvSelectedReminder.setText("Không nhắc");
            return;
        }
        String label = "Trước " + selectedReminderMinutes + " phút";
        if (selectedReminderMinutes == 0) {
            label = "Đúng giờ";
        }
        for (int i = 0; i < REMINDER_VALUES.length; i++) {
            if (REMINDER_VALUES[i] == selectedReminderMinutes) {
                label = REMINDER_LABELS[i];
                break;
            }
        }
        tvSelectedReminder.setText(label);
    }

    private void executeSave(boolean force) {
        if (selectedDayOfWeek < 1 || selectedDayOfWeek > 7) {
            tvDayError.setVisibility(View.VISIBLE);
            boxSelectDay.setBackgroundResource(R.drawable.bg_input_field_error);
            return;
        }

        String subjectName = etSubjectName.getText().toString();
        String lecturer = etLecturer.getText().toString();
        String room = etRoom.getText().toString();
        String note = etNote.getText().toString();

        viewModel.validateAndSave(scheduleId, subjectName, lecturer, selectedDayOfWeek,
                selectedStartTime, selectedEndTime, room, note, selectedReminderMinutes,
                selectedColorIndex, selectedIconCode, selectedSessionType, force);
    }

    private int dpToPx(float dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }
}
