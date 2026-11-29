package vn.edu.vhu.studenttimetable.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.adapter.NotificationAdapter;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.NotificationItem;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.viewmodel.NotificationViewModel;

public class NotificationActivity extends AppCompatActivity {

    private NotificationViewModel viewModel;
    private NotificationAdapter adapter;
    private TextView tvEmptyNotifications;
    private TextView tvNotificationsFooter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_notifications);

        View statusBarScrim = findViewById(R.id.statusBarScrim);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.notificationsRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            statusBarScrim.getLayoutParams().height = systemBars.top;
            statusBarScrim.requestLayout();
            v.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        ImageButton btnBack = findViewById(R.id.btnBackNotifications);
        btnBack.setOnClickListener(v -> finish());

        TextView tvMarkAllRead = findViewById(R.id.tvMarkAllRead);
        TextView tvClearAll = findViewById(R.id.tvClearAllNotifications);
        tvEmptyNotifications = findViewById(R.id.tvEmptyNotifications);
        tvNotificationsFooter = findViewById(R.id.tvNotificationsFooter);
        RecyclerView rvNotifications = findViewById(R.id.rvNotifications);

        viewModel = new ViewModelProvider(this).get(NotificationViewModel.class);

        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(item -> {
            if (item.isUnread()) {
                viewModel.markAsRead(item.getId());
            }

            // Nếu thông báo trỏ tới ca học và ca đó còn tồn tại, mở Chi tiết lịch học (Mục 2.3 & 3.2)
            if (item.getScheduleId() != null) {
                TimetableRepository repo = TimetableRepository.getInstance();
                ScheduleItem schedule = repo.getScheduleById(item.getScheduleId());
                if (schedule != null) {
                    Intent intent = new Intent(this, ScheduleDetailActivity.class);
                    intent.putExtra(ScheduleDetailActivity.EXTRA_SCHEDULE_ID, schedule.getId());
                    startActivity(intent);
                }
            }
        });
        rvNotifications.setAdapter(adapter);

        // Hỗ trợ vuốt sang trái để xóa từng thông báo (Mục 2.3 - Hình 6)
        ItemTouchHelper.SimpleCallback swipeCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                List<NotificationItem> currentList = viewModel.getNotifications().getValue();
                if (currentList != null && position >= 0 && position < currentList.size()) {
                    NotificationItem item = currentList.get(position);
                    viewModel.deleteNotification(item.getId());
                    Toast.makeText(NotificationActivity.this, "Đã xóa thông báo", Toast.LENGTH_SHORT).show();
                }
            }
        };
        new ItemTouchHelper(swipeCallback).attachToRecyclerView(rvNotifications);

        tvMarkAllRead.setOnClickListener(v -> {
            viewModel.markAllAsRead();
        });

        tvClearAll.setOnClickListener(v -> {
            viewModel.clearAll();
            Toast.makeText(this, "Đã xóa tất cả thông báo", Toast.LENGTH_SHORT).show();
        });

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getNotifications().observe(this, list -> {
            if (list == null || list.isEmpty()) {
                adapter.submitList(null);
                tvEmptyNotifications.setVisibility(View.VISIBLE);
                tvNotificationsFooter.setVisibility(View.GONE);
            } else {
                adapter.submitList(list);
                tvEmptyNotifications.setVisibility(View.GONE);
                tvNotificationsFooter.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.refresh();
        }
    }
}
