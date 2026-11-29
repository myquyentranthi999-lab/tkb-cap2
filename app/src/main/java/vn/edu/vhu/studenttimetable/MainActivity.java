package vn.edu.vhu.studenttimetable;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import vn.edu.vhu.studenttimetable.data.AppUpdateChecker;
import vn.edu.vhu.studenttimetable.notification.ReminderScheduler;
import vn.edu.vhu.studenttimetable.ui.HomeFragment;
import vn.edu.vhu.studenttimetable.ui.ScheduleFormActivity;
import vn.edu.vhu.studenttimetable.ui.SubjectFormActivity;
import vn.edu.vhu.studenttimetable.ui.SubjectFragment;
import vn.edu.vhu.studenttimetable.ui.TimetableFragment;

public class MainActivity extends AppCompatActivity {

    public static final int TAB_HOME = 0;
    public static final int TAB_TIMETABLE = 1;
    public static final int TAB_SUBJECTS = 2;

    private int currentTab = TAB_HOME;

    private FrameLayout navHomePill;
    private ImageView ivNavHome;
    private TextView tvNavHome;

    private FrameLayout navTimetablePill;
    private ImageView ivNavTimetable;
    private TextView tvNavTimetable;

    private FrameLayout navSubjectsPill;
    private ImageView ivNavSubjects;
    private TextView tvNavSubjects;

    private final HomeFragment homeFragment = new HomeFragment();
    private final TimetableFragment timetableFragment = new TimetableFragment();
    private final SubjectFragment subjectFragment = new SubjectFragment();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        vn.edu.vhu.studenttimetable.data.TimetableRepository.getInstance().init(this);

        View statusBarScrim = findViewById(R.id.statusBarScrim);
        View bottomNavContainer = findViewById(R.id.bottomNavContainer);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            statusBarScrim.getLayoutParams().height = systemBars.top;
            statusBarScrim.requestLayout();
            bottomNavContainer.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        LinearLayout navHome = findViewById(R.id.navHome);
        navHomePill = findViewById(R.id.navHomePill);
        ivNavHome = findViewById(R.id.ivNavHome);
        tvNavHome = findViewById(R.id.tvNavHome);

        LinearLayout navTimetable = findViewById(R.id.navTimetable);
        navTimetablePill = findViewById(R.id.navTimetablePill);
        ivNavTimetable = findViewById(R.id.ivNavTimetable);
        tvNavTimetable = findViewById(R.id.tvNavTimetable);

        LinearLayout navSubjects = findViewById(R.id.navSubjects);
        navSubjectsPill = findViewById(R.id.navSubjectsPill);
        ivNavSubjects = findViewById(R.id.ivNavSubjects);
        tvNavSubjects = findViewById(R.id.tvNavSubjects);

        FloatingActionButton fabAdd = findViewById(R.id.fabAdd);

        navHome.setOnClickListener(v -> switchToTab(TAB_HOME));
        navTimetable.setOnClickListener(v -> switchToTab(TAB_TIMETABLE));
        navSubjects.setOnClickListener(v -> switchToTab(TAB_SUBJECTS));

        fabAdd.setOnClickListener(v -> {
            if (currentTab == TAB_SUBJECTS) {
                startActivity(new Intent(this, SubjectFormActivity.class));
            } else {
                Intent intent = new Intent(this, ScheduleFormActivity.class);
                if (currentTab == TAB_TIMETABLE) {
                    intent.putExtra(ScheduleFormActivity.EXTRA_DEFAULT_DAY, timetableFragment.getSelectedDay());
                } else {
                    intent.putExtra(ScheduleFormActivity.EXTRA_DEFAULT_DAY, vn.edu.vhu.studenttimetable.data.TimetableRepository.getTodayDayOfWeek());
                }
                startActivity(intent);
            }
        });

        switchToTab(TAB_HOME);
        requestNotificationPermissionIfNeeded();
        ReminderScheduler.rescheduleAll(this);
        AppUpdateChecker.checkForUpdates(this, false);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }
    }

    public void switchToTab(int tabIndex) {
        currentTab = tabIndex;
        Fragment targetFragment;
        if (tabIndex == TAB_TIMETABLE) {
            targetFragment = timetableFragment;
        } else if (tabIndex == TAB_SUBJECTS) {
            targetFragment = subjectFragment;
        } else {
            targetFragment = homeFragment;
        }

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, targetFragment)
                .commit();

        updateBottomNavStyles(tabIndex);
    }

    private void updateBottomNavStyles(int activeTab) {
        int activeColor = ContextCompat.getColor(this, R.color.primary_blue);
        int inactiveColor = ContextCompat.getColor(this, R.color.text_secondary);

        // Tab 0: Home
        boolean isHome = (activeTab == TAB_HOME);
        navHomePill.setBackgroundResource(isHome ? R.drawable.bg_nav_pill_active : 0);
        ImageViewCompat.setImageTintList(ivNavHome, ColorStateList.valueOf(isHome ? activeColor : inactiveColor));
        tvNavHome.setTextColor(isHome ? activeColor : inactiveColor);
        tvNavHome.setTypeface(null, isHome ? Typeface.BOLD : Typeface.NORMAL);

        // Tab 1: Timetable
        boolean isTimetable = (activeTab == TAB_TIMETABLE);
        navTimetablePill.setBackgroundResource(isTimetable ? R.drawable.bg_nav_pill_active : 0);
        ImageViewCompat.setImageTintList(ivNavTimetable, ColorStateList.valueOf(isTimetable ? activeColor : inactiveColor));
        tvNavTimetable.setTextColor(isTimetable ? activeColor : inactiveColor);
        tvNavTimetable.setTypeface(null, isTimetable ? Typeface.BOLD : Typeface.NORMAL);

        // Tab 2: Subjects
        boolean isSubjects = (activeTab == TAB_SUBJECTS);
        navSubjectsPill.setBackgroundResource(isSubjects ? R.drawable.bg_nav_pill_active : 0);
        ImageViewCompat.setImageTintList(ivNavSubjects, ColorStateList.valueOf(isSubjects ? activeColor : inactiveColor));
        tvNavSubjects.setTextColor(isSubjects ? activeColor : inactiveColor);
        tvNavSubjects.setTypeface(null, isSubjects ? Typeface.BOLD : Typeface.NORMAL);
    }
}
