package vn.edu.vhu.studenttimetable.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import androidx.lifecycle.ViewModelProvider;

import java.util.List;

import vn.edu.vhu.studenttimetable.MainActivity;
import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.adapter.ScheduleAdapter;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.viewmodel.HomeViewModel;

public class HomeFragment extends Fragment {

    private HomeViewModel viewModel;

    private TextView tvGreeting;
    private TextView tvCurrentDate;
    private TextView tvAvatar;
    private ImageView ivHomeAvatar;
    private TextView tvNotificationBadge;
    private TextView tvStatSubjectsCount;
    private TextView tvStatTodayCount;
    private TextView tvStatWeekCount;
    private RecyclerView rvTodaySchedules;
    private LinearLayout homeEmptyStateContainer;
    private ScheduleAdapter scheduleAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvCurrentDate = view.findViewById(R.id.tvCurrentDate);
        FrameLayout btnHomeAvatar = view.findViewById(R.id.btnHomeAvatar);
        tvAvatar = view.findViewById(R.id.tvAvatar);
        ivHomeAvatar = view.findViewById(R.id.ivHomeAvatar);
        FrameLayout btnNotificationBell = view.findViewById(R.id.btnNotificationBell);
        tvNotificationBadge = view.findViewById(R.id.tvNotificationBadge);
        tvStatSubjectsCount = view.findViewById(R.id.tvStatSubjectsCount);
        tvStatTodayCount = view.findViewById(R.id.tvStatTodayCount);
        tvStatWeekCount = view.findViewById(R.id.tvStatWeekCount);
        TextView tvViewAll = view.findViewById(R.id.tvViewAll);
        rvTodaySchedules = view.findViewById(R.id.rvTodaySchedules);
        homeEmptyStateContainer = view.findViewById(R.id.homeEmptyStateContainer);
        MaterialButton btnGoToTimetable = view.findViewById(R.id.btnGoToTimetable);

        rvTodaySchedules.setLayoutManager(new LinearLayoutManager(requireContext()));
        // ScheduleAdapter(showSubjectCodeBadge: false, showStatusBadge: true, listener)
        scheduleAdapter = new ScheduleAdapter(false, true, item -> {
            Intent intent = new Intent(requireContext(), ScheduleDetailActivity.class);
            intent.putExtra(ScheduleDetailActivity.EXTRA_SCHEDULE_ID, item.getId());
            startActivity(intent);
        });
        rvTodaySchedules.setAdapter(scheduleAdapter);

        // Mở màn hình Thông báo (Hình 6)
        btnNotificationBell.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), NotificationActivity.class);
            startActivity(intent);
        });

        // Nhấn ảnh đại diện để mở màn hình Tài khoản
        btnHomeAvatar.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AccountActivity.class);
            startActivity(intent);
        });

        // Chuyển sang Thời khóa biểu
        tvViewAll.setOnClickListener(v -> navigateToTimetable());
        btnGoToTimetable.setOnClickListener(v -> navigateToTimetable());

        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        observeViewModel();

        refreshData();
    }

    private void observeViewModel() {
        viewModel.getGreeting().observe(getViewLifecycleOwner(), text -> tvGreeting.setText(text));
        viewModel.getTodayDateText().observe(getViewLifecycleOwner(), dateText -> {
            if (tvCurrentDate != null && dateText != null) {
                tvCurrentDate.setText(dateText);
            }
        });
        viewModel.getAvatarInitials().observe(getViewLifecycleOwner(), initials ->
                AvatarViewHelper.bindAvatar(ivHomeAvatar, tvAvatar, viewModel.getAvatarBase64().getValue(), initials));
        viewModel.getAvatarBase64().observe(getViewLifecycleOwner(), base64 ->
                AvatarViewHelper.bindAvatar(ivHomeAvatar, tvAvatar, base64, viewModel.getAvatarInitials().getValue()));

        viewModel.getUnreadNotificationsCount().observe(getViewLifecycleOwner(), unreadCount -> {
            if (unreadCount != null && unreadCount > 0) {
                tvNotificationBadge.setVisibility(View.VISIBLE);
                tvNotificationBadge.setText(String.valueOf(unreadCount));
            } else {
                tvNotificationBadge.setVisibility(View.GONE);
            }
        });

        viewModel.getSubjectCount().observe(getViewLifecycleOwner(), count -> tvStatSubjectsCount.setText(String.valueOf(count)));
        viewModel.getTodayClassesCount().observe(getViewLifecycleOwner(), count -> tvStatTodayCount.setText(String.valueOf(count)));
        viewModel.getWeekClassesCount().observe(getViewLifecycleOwner(), count -> tvStatWeekCount.setText(String.valueOf(count)));

        viewModel.getTodaySchedules().observe(getViewLifecycleOwner(), list -> {
            if (list == null || list.isEmpty()) {
                rvTodaySchedules.setVisibility(View.GONE);
                homeEmptyStateContainer.setVisibility(View.VISIBLE);
            } else {
                rvTodaySchedules.setVisibility(View.VISIBLE);
                homeEmptyStateContainer.setVisibility(View.GONE);
                scheduleAdapter.submitList(list);
            }
        });
    }

    private void navigateToTimetable() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).switchToTab(MainActivity.TAB_TIMETABLE);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshData();
    }

    public void refreshData() {
        if (viewModel != null) {
            viewModel.refresh();
        }
    }
}
