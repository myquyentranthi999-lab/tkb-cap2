package vn.edu.vhu.studenttimetable.ui;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.adapter.ScheduleAdapter;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;
import vn.edu.vhu.studenttimetable.viewmodel.TimetableViewModel;

public class TimetableFragment extends Fragment {

    private TimetableViewModel viewModel;

    // Header controls
    private TextView btnToggleDay;
    private TextView btnToggleWeek;
    private LinearLayout daySelectorContainer;
    private LinearLayout weekNavRow;
    private ImageButton btnPrevWeek;
    private ImageButton btnNextWeek;
    private TextView tvWeekRangeLabel;

    // Day View
    private View layoutDayView;
    private TextView tvSelectedDayLabel;
    private TextView tvClassCountBadge;
    private RecyclerView rvTimetableSchedules;
    private LinearLayout emptyStateContainer;
    private ScheduleAdapter scheduleAdapter;

    // Week View
    private View layoutWeekView;
    private LinearLayout weekDayHeaderContainer;
    private LinearLayout weekTimeAxisContainer;
    private FrameLayout weekBlocksContainer;

    private static final int START_HOUR = 7;
    private static final int END_HOUR = 20;
    private static final int HOUR_ROW_HEIGHT_DP = 54;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_timetable, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        btnToggleDay = view.findViewById(R.id.btnToggleDay);
        btnToggleWeek = view.findViewById(R.id.btnToggleWeek);
        daySelectorContainer = view.findViewById(R.id.daySelectorContainer);
        weekNavRow = view.findViewById(R.id.weekNavRow);
        btnPrevWeek = view.findViewById(R.id.btnPrevWeek);
        btnNextWeek = view.findViewById(R.id.btnNextWeek);
        tvWeekRangeLabel = view.findViewById(R.id.tvWeekRangeLabel);

        // Day View bindings
        layoutDayView = view.findViewById(R.id.layoutDayView);
        tvSelectedDayLabel = view.findViewById(R.id.tvSelectedDayLabel);
        tvClassCountBadge = view.findViewById(R.id.tvClassCountBadge);
        rvTimetableSchedules = view.findViewById(R.id.rvTimetableSchedules);
        emptyStateContainer = view.findViewById(R.id.emptyStateContainer);

        // Week View bindings
        layoutWeekView = view.findViewById(R.id.layoutWeekView);
        weekDayHeaderContainer = view.findViewById(R.id.weekDayHeaderContainer);
        weekTimeAxisContainer = view.findViewById(R.id.weekTimeAxisContainer);
        weekBlocksContainer = view.findViewById(R.id.weekBlocksContainer);

        // Day RecyclerView setup
        rvTimetableSchedules.setLayoutManager(new LinearLayoutManager(requireContext()));
        scheduleAdapter = new ScheduleAdapter(true, item -> openScheduleDetail(item.getId()));
        rvTimetableSchedules.setAdapter(scheduleAdapter);

        viewModel = new ViewModelProvider(this).get(TimetableViewModel.class);

        // Toggles
        btnToggleDay.setOnClickListener(v -> viewModel.setWeekMode(false));
        btnToggleWeek.setOnClickListener(v -> viewModel.setWeekMode(true));

        // Week navigation
        btnPrevWeek.setOnClickListener(v -> viewModel.changeWeekOffset(-1));
        btnNextWeek.setOnClickListener(v -> viewModel.changeWeekOffset(1));

        // Observe ViewMode
        viewModel.getIsWeekMode().observe(getViewLifecycleOwner(), this::applyModeUI);

        // Observe SelectedDay
        viewModel.getSelectedDay().observe(getViewLifecycleOwner(), day -> {
            buildDayTabs(day);
            tvSelectedDayLabel.setText(TimetableRepository.getFullDayDateString(day));
        });

        // Observe DaySchedules
        viewModel.getDaySchedules().observe(getViewLifecycleOwner(), this::renderDayList);

        // Observe AllSchedules để tự động cập nhật số dấu chấm trên thanh chọn thứ khi thêm/sửa/xóa lịch
        viewModel.getAllSchedules().observe(getViewLifecycleOwner(), all -> {
            Boolean weekMode = viewModel.getIsWeekMode().getValue();
            if (Boolean.TRUE.equals(weekMode)) {
                int offset = viewModel.getWeekOffset().getValue() != null ? viewModel.getWeekOffset().getValue() : 0;
                updateWeekUI(offset);
            } else {
                int currentDay = viewModel.getSelectedDay().getValue() != null ? viewModel.getSelectedDay().getValue() : 3;
                buildDayTabs(currentDay);
            }
        });

        // Observe WeekOffset
        viewModel.getWeekOffset().observe(getViewLifecycleOwner(), offset -> {
            Boolean weekMode = viewModel.getIsWeekMode().getValue();
            if (Boolean.TRUE.equals(weekMode)) {
                updateWeekUI(offset);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.refresh();
    }

    private void applyModeUI(boolean isWeek) {
        if (isWeek) {
            btnToggleWeek.setBackgroundResource(R.drawable.bg_toggle_active);
            btnToggleWeek.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_blue));
            btnToggleDay.setBackground(null);
            btnToggleDay.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));

            daySelectorContainer.setVisibility(View.GONE);
            weekNavRow.setVisibility(View.VISIBLE);
            layoutDayView.setVisibility(View.GONE);
            layoutWeekView.setVisibility(View.VISIBLE);

            int offset = viewModel.getWeekOffset().getValue() != null ? viewModel.getWeekOffset().getValue() : 0;
            updateWeekUI(offset);
        } else {
            btnToggleDay.setBackgroundResource(R.drawable.bg_toggle_active);
            btnToggleDay.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_blue));
            btnToggleWeek.setBackground(null);
            btnToggleWeek.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));

            daySelectorContainer.setVisibility(View.VISIBLE);
            weekNavRow.setVisibility(View.GONE);
            layoutDayView.setVisibility(View.VISIBLE);
            layoutWeekView.setVisibility(View.GONE);

            int currentDay = viewModel.getSelectedDay().getValue() != null ? viewModel.getSelectedDay().getValue() : 3;
            buildDayTabs(currentDay);
        }
    }

    // ================= DAY VIEW LOGIC =================

    private void buildDayTabs(int selectedDay) {
        daySelectorContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (int day = 1; day <= 7; day++) {
            final int currentDay = day;
            View tabView = inflater.inflate(R.layout.item_day_tab, daySelectorContainer, false);
            TextView tvDayShort = tabView.findViewById(R.id.tvDayShort);
            TextView tvDayNumber = tabView.findViewById(R.id.tvDayNumber);
            LinearLayout dayDotsContainer = tabView.findViewById(R.id.dayDotsContainer);

            tvDayShort.setText(TimetableRepository.getShortDayName(day));
            tvDayNumber.setText(TimetableRepository.getDateNumberForWeek(day));

            boolean isSelected = (day == selectedDay);

            if (isSelected) {
                tabView.setBackgroundResource(R.drawable.bg_day_selected);
                tvDayShort.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_blue));
                tvDayNumber.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_blue));
            } else {
                tabView.setBackgroundResource(0);
                tvDayShort.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_white_sub));
                tvDayNumber.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            }

            // Hiển thị số dấu chấm tương ứng số ca/môn học trong ngày (tối đa 5 chấm; tô màu nổi bật nếu có tiết Học bù / Được nghỉ)
            dayDotsContainer.removeAllViews();
            List<ScheduleItem> daySchedules = viewModel.getSchedulesForDay(day);
            int scheduleCount = daySchedules != null ? daySchedules.size() : 0;
            int dotCount = Math.min(scheduleCount, 5);
            if (dotCount > 0) {
                int dotSize = dpToPx(dotCount <= 3 ? 5.5f : 4.5f);
                int dotGap = dpToPx(dotCount <= 3 ? 2.5f : 1.5f);
                int normalDotColor = ContextCompat.getColor(
                        requireContext(),
                        isSelected ? R.color.primary_blue : R.color.white
                );
                for (int i = 0; i < dotCount; i++) {
                    ScheduleItem sch = daySchedules.get(i);
                    int dotColor = normalDotColor;
                    if (sch.isMakeup()) {
                        dotColor = isSelected
                                ? ContextCompat.getColor(requireContext(), R.color.session_makeup_accent)
                                : android.graphics.Color.parseColor("#FFB020");
                    } else if (sch.isOff()) {
                        dotColor = isSelected
                                ? ContextCompat.getColor(requireContext(), R.color.session_off_accent)
                                : android.graphics.Color.parseColor("#FF758F");
                    }

                    View dot = new View(requireContext());
                    LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dotSize, dotSize);
                    if (i > 0) {
                        dotLp.setMarginStart(dotGap);
                    }
                    dot.setLayoutParams(dotLp);
                    dot.setBackgroundResource(R.drawable.bg_circle_white);
                    dot.setBackgroundTintList(ColorStateList.valueOf(dotColor));
                    dayDotsContainer.addView(dot);
                }
            }

            tabView.setOnClickListener(v -> viewModel.setSelectedDay(currentDay));

            daySelectorContainer.addView(tabView);
        }
    }

    private void renderDayList(List<ScheduleItem> list) {
        if (getView() == null || list == null) return;

        int makeupCount = 0;
        int offCount = 0;
        for (ScheduleItem s : list) {
            if (s.isMakeup()) makeupCount++;
            else if (s.isOff()) offCount++;
        }
        StringBuilder badgeText = new StringBuilder(list.size() + " tiết");
        if (makeupCount > 0) badgeText.append(" • ").append(makeupCount).append(" bù");
        if (offCount > 0) badgeText.append(" • ").append(offCount).append(" nghỉ");
        tvClassCountBadge.setText(badgeText.toString());

        if (list.isEmpty()) {
            tvClassCountBadge.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.btn_cancel_bg))
            );
            tvClassCountBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            rvTimetableSchedules.setVisibility(View.GONE);
            emptyStateContainer.setVisibility(View.VISIBLE);
        } else {
            int badgeBg = makeupCount > 0 ? R.color.session_makeup_bg
                    : (offCount > 0 ? R.color.session_off_bg : R.color.pastel_blue);
            int badgeFg = makeupCount > 0 ? R.color.session_makeup_accent
                    : (offCount > 0 ? R.color.session_off_accent : R.color.primary_blue);
            tvClassCountBadge.setBackgroundTintList(
                    ColorStateList.valueOf(ContextCompat.getColor(requireContext(), badgeBg))
            );
            tvClassCountBadge.setTextColor(ContextCompat.getColor(requireContext(), badgeFg));
            rvTimetableSchedules.setVisibility(View.VISIBLE);
            emptyStateContainer.setVisibility(View.GONE);
            scheduleAdapter.submitList(list);
        }
    }

    // ================= WEEK VIEW LOGIC (Hình 12) =================

    private void updateWeekUI(int currentWeekOffset) {
        if (getView() == null) return;
        tvWeekRangeLabel.setText(TimetableRepository.getWeekRangeString(currentWeekOffset));
        buildWeekHeaders(currentWeekOffset);
        buildWeekGrid();
        weekBlocksContainer.post(this::renderWeekBlocks);
    }

    private void buildWeekHeaders(int currentWeekOffset) {
        weekDayHeaderContainer.removeAllViews();

        for (int day = 1; day <= 7; day++) {
            LinearLayout colHeader = new LinearLayout(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.0f);
            colHeader.setLayoutParams(lp);
            colHeader.setOrientation(LinearLayout.VERTICAL);
            colHeader.setGravity(Gravity.CENTER);

            TextView tvDayShort = new TextView(requireContext());
            tvDayShort.setText(TimetableRepository.getShortDayName(day));
            tvDayShort.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvDayShort.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            tvDayShort.setGravity(Gravity.CENTER);

            TextView tvDayNum = new TextView(requireContext());
            tvDayNum.setText(TimetableRepository.getDateNumberForWeek(day, currentWeekOffset));
            tvDayNum.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            tvDayNum.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary));
            tvDayNum.setTypeface(null, android.graphics.Typeface.BOLD);
            tvDayNum.setGravity(Gravity.CENTER);

            if (currentWeekOffset == 0 && day == TimetableRepository.getTodayDayOfWeek()) {
                tvDayShort.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_blue));
                tvDayNum.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_blue));
            }

            colHeader.addView(tvDayShort);
            colHeader.addView(tvDayNum);
            weekDayHeaderContainer.addView(colHeader);
        }
    }

    private void buildWeekGrid() {
        weekTimeAxisContainer.removeAllViews();
        int rowHeightPx = dpToPx(HOUR_ROW_HEIGHT_DP);

        for (int hour = START_HOUR; hour <= END_HOUR; hour++) {
            LinearLayout row = new LinearLayout(requireContext());
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    rowHeightPx
            );
            row.setLayoutParams(rowParams);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.TOP);

            // Time label (e.g. 07:00)
            TextView tvTime = new TextView(requireContext());
            LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                    dpToPx(38),
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            tvTime.setLayoutParams(timeParams);
            tvTime.setText(String.format(Locale.ROOT, "%02d:00", hour));
            tvTime.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f);
            tvTime.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary));
            tvTime.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);

            // Horizontal line across 7 columns
            View divider = new View(requireContext());
            LinearLayout.LayoutParams divParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dpToPx(1)
            );
            divParams.topMargin = dpToPx(6);
            divider.setLayoutParams(divParams);
            divider.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.divider_color));

            row.addView(tvTime);
            row.addView(divider);
            weekTimeAxisContainer.addView(row);
        }

        // Set weekBlocksContainer total height to match time axis
        int totalHeight = (END_HOUR - START_HOUR + 1) * rowHeightPx;
        ViewGroup.LayoutParams blocksLp = weekBlocksContainer.getLayoutParams();
        if (blocksLp != null) {
            blocksLp.height = totalHeight;
            weekBlocksContainer.setLayoutParams(blocksLp);
        }
    }

    private void renderWeekBlocks() {
        weekBlocksContainer.removeAllViews();
        int containerWidth = weekBlocksContainer.getWidth();
        if (containerWidth <= 0) return;

        float colWidth = containerWidth / 7.0f;
        int rowHeightPx = dpToPx(HOUR_ROW_HEIGHT_DP);
        float pxPerMinute = (float) rowHeightPx / 60.0f;
        int startMinGrid = START_HOUR * 60;

        for (int day = 1; day <= 7; day++) {
            List<ScheduleItem> daySchedules = viewModel.getSchedulesForDay(day);
            for (ScheduleItem schedule : daySchedules) {
                int startMin = TimetableRepository.timeToMinutes(schedule.getStartTime());
                int endMin = TimetableRepository.timeToMinutes(schedule.getEndTime());
                if (startMin < 0 || endMin <= startMin) continue;

                float topPx = (startMin - startMinGrid) * pxPerMinute;
                float heightPx = (endMin - startMin) * pxPerMinute;
                float leftPx = (day - 1) * colWidth;

                Subject subject = viewModel.getSubjectById(schedule.getSubjectId());
                int sessionBgColor = ContextCompat.getColor(requireContext(), schedule.getSessionBgColorRes());
                int sessionAccentColor = ContextCompat.getColor(requireContext(), schedule.getSessionAccentColorRes());
                int subjectAccentColor = subject != null
                        ? ContextCompat.getColor(requireContext(), subject.getAccentColorRes())
                        : sessionAccentColor;
                String baseCode = subject != null ? subject.getCode() : "LỊCH";
                String code = schedule.isMakeup() ? ("🔥BÙ•" + baseCode)
                        : (schedule.isOff() ? ("🎉NGHỈ•" + baseCode) : baseCode);
                String subLine = schedule.isSpecialSession()
                        ? schedule.getEffectiveNote()
                        : (schedule.getRoom() != null ? schedule.getRoom() : "");

                // Card block layout
                LinearLayout blockView = new LinearLayout(requireContext());
                blockView.setOrientation(LinearLayout.VERTICAL);
                blockView.setPadding(dpToPx(3), dpToPx(2.5f), dpToPx(3), dpToPx(2.5f));

                // Rounded background with fixed session color and crisp border
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dpToPx(7));
                bg.setColor(sessionBgColor);
                bg.setStroke(dpToPx(schedule.isSpecialSession() ? 2f : 1.1f), sessionAccentColor);
                blockView.setBackground(bg);

                TextView tvCode = new TextView(requireContext());
                tvCode.setText(code);
                tvCode.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.8f);
                tvCode.setTypeface(null, android.graphics.Typeface.BOLD);
                tvCode.setTextColor(schedule.isSpecialSession() ? sessionAccentColor : subjectAccentColor);
                tvCode.setMaxLines(1);
                tvCode.setEllipsize(android.text.TextUtils.TruncateAt.END);

                TextView tvSubLine = new TextView(requireContext());
                tvSubLine.setText(subLine);
                tvSubLine.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.8f);
                tvSubLine.setTextColor(schedule.isSpecialSession()
                        ? sessionAccentColor
                        : ContextCompat.getColor(requireContext(), R.color.text_primary));
                tvSubLine.setMaxLines(schedule.isSpecialSession() ? 2 : 1);
                tvSubLine.setEllipsize(android.text.TextUtils.TruncateAt.END);

                LinearLayout headerRow = new LinearLayout(requireContext());
                headerRow.setOrientation(LinearLayout.HORIZONTAL);
                headerRow.setGravity(Gravity.CENTER_VERTICAL);

                if (!schedule.isSpecialSession() && subject != null && subject.hasIcon()) {
                    ImageView ivIcon = new ImageView(requireContext());
                    LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dpToPx(12), dpToPx(12));
                    iconLp.rightMargin = dpToPx(2);
                    ivIcon.setLayoutParams(iconLp);
                    ivIcon.setImageResource(subject.getIconDrawableRes());
                    headerRow.addView(ivIcon);
                }

                headerRow.addView(tvCode);
                blockView.addView(headerRow);
                blockView.addView(tvSubLine);

                FrameLayout.LayoutParams blockParams = new FrameLayout.LayoutParams(
                        (int) (colWidth - dpToPx(3)),
                        (int) Math.max(heightPx - dpToPx(2), dpToPx(24))
                );
                blockParams.leftMargin = (int) (leftPx + dpToPx(1.5f));
                blockParams.topMargin = (int) topPx;
                blockView.setLayoutParams(blockParams);

                // Tap opens ScheduleDetailActivity
                final String schId = schedule.getId();
                blockView.setOnClickListener(v -> openScheduleDetail(schId));

                weekBlocksContainer.addView(blockView);
            }
        }
    }

    private void openScheduleDetail(String scheduleId) {
        Intent intent = new Intent(requireContext(), ScheduleDetailActivity.class);
        intent.putExtra(ScheduleDetailActivity.EXTRA_SCHEDULE_ID, scheduleId);
        startActivity(intent);
    }

    private int dpToPx(float dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }

    public int getSelectedDay() {
        if (viewModel == null) return TimetableRepository.getTodayDayOfWeek();
        Integer day = viewModel.getSelectedDay().getValue();
        return day != null ? day : TimetableRepository.getTodayDayOfWeek();
    }
}
