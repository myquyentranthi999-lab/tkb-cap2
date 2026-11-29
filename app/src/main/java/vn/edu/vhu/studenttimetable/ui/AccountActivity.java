package vn.edu.vhu.studenttimetable.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.data.ApiConfig;
import vn.edu.vhu.studenttimetable.data.DotNetApiSyncManager;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.viewmodel.AccountViewModel;

public class AccountActivity extends AppCompatActivity {

    private AccountViewModel viewModel;

    private TextView tvAccountAvatar;
    private ImageView ivAccountAvatar;
    private TextView tvAccountFullName;
    private TextView tvAccountClassBadge;
    private TextView tvAccountEmail;
    private MaterialSwitch switchReminderClass;
    private TextView tvDefaultReminderValue;
    private MaterialSwitch switchReminderTomorrow;
    private TextView tvDeviceDataSummary;
    private TextView tvCloudSyncStatus;
    private TextView tvCurrentApiUrl;

    private final ActivityResultLauncher<String> exportBackupLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("application/json"), this::handleExportUri);

    private final ActivityResultLauncher<String[]> importBackupLauncher =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handleImportUri);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_account);

        View statusBarScrim = findViewById(R.id.statusBarScrim);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.accountRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            statusBarScrim.getLayoutParams().height = systemBars.top;
            statusBarScrim.requestLayout();
            v.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        ImageButton btnBack = findViewById(R.id.btnBackAccount);
        btnBack.setOnClickListener(v -> finish());

        View accountAvatarBox = findViewById(R.id.accountAvatarBox);
        tvAccountAvatar = findViewById(R.id.tvAccountAvatar);
        ivAccountAvatar = findViewById(R.id.ivAccountAvatar);
        tvAccountFullName = findViewById(R.id.tvAccountFullName);
        tvAccountClassBadge = findViewById(R.id.tvAccountClassBadge);
        tvAccountEmail = findViewById(R.id.tvAccountEmail);
        ImageButton btnEditProfile = findViewById(R.id.btnEditProfile);
        accountAvatarBox.setOnClickListener(v -> startActivity(new Intent(this, EditProfileActivity.class)));

        tvCloudSyncStatus = findViewById(R.id.tvCloudSyncStatus);
        tvCurrentApiUrl = findViewById(R.id.tvCurrentApiUrl);
        MaterialButton btnSyncNow = findViewById(R.id.btnSyncNow);
        MaterialButton btnConfigApiUrl = findViewById(R.id.btnConfigApiUrl);
        tvCurrentApiUrl.setText("Máy chủ: " + ApiConfig.getBaseUrl(this));

        DotNetApiSyncManager.getInstance().getSyncStatus().observe(this, status -> {
            if (tvCloudSyncStatus != null && status != null) {
                tvCloudSyncStatus.setText(status);
            }
        });

        btnSyncNow.setOnClickListener(v -> {
            tvCloudSyncStatus.setText("🔄 Đang đồng bộ với API .NET & PostgreSQL...");
            DotNetApiSyncManager.getInstance().syncCurrentUserAsync(() -> {
                if (viewModel != null) viewModel.refresh();
                Toast.makeText(this, "Đã hoàn tất kiểm tra đồng bộ!", Toast.LENGTH_SHORT).show();
            });
        });

        btnConfigApiUrl.setOnClickListener(v -> showApiUrlDialog());

        switchReminderClass = findViewById(R.id.switchReminderClass);
        LinearLayout rowDefaultReminder = findViewById(R.id.rowDefaultReminder);
        tvDefaultReminderValue = findViewById(R.id.tvDefaultReminderValue);
        switchReminderTomorrow = findViewById(R.id.switchReminderTomorrow);

        tvDeviceDataSummary = findViewById(R.id.tvDeviceDataSummary);
        LinearLayout rowSeedTHCSSubjects = findViewById(R.id.rowSeedTHCSSubjects);
        LinearLayout rowShareTimetable = findViewById(R.id.rowShareTimetable);
        LinearLayout rowExportBackup = findViewById(R.id.rowExportBackup);
        LinearLayout rowImportBackup = findViewById(R.id.rowImportBackup);
        LinearLayout rowClearAllData = findViewById(R.id.rowClearAllData);
        MaterialButton btnLogout = findViewById(R.id.btnLogout);

        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);

        btnEditProfile.setOnClickListener(v -> startActivity(new Intent(this, EditProfileActivity.class)));

        switchReminderClass.setOnCheckedChangeListener((buttonView, isChecked) -> viewModel.setReminderClass(isChecked));
        switchReminderTomorrow.setOnCheckedChangeListener((buttonView, isChecked) -> viewModel.setReminderTomorrow(isChecked));

        rowDefaultReminder.setOnClickListener(v -> showDefaultReminderPicker());

        rowSeedTHCSSubjects.setOnClickListener(v -> {
            int added = viewModel.seedTHCSSubjects();
            if (added > 0) {
                Toast.makeText(this, "Đã thêm " + added + " môn học chuẩn THCS!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Danh sách đã có đủ các môn chuẩn THCS!", Toast.LENGTH_SHORT).show();
            }
        });

        rowShareTimetable.setOnClickListener(v -> shareTimetable());

        rowExportBackup.setOnClickListener(v -> exportBackupLauncher.launch("TKB_Cap2_SaoLuu.json"));

        rowImportBackup.setOnClickListener(v -> importBackupLauncher.launch(new String[]{"application/json", "text/*", "*/*"}));

        rowClearAllData.setOnClickListener(v -> {
            AppDialogHelper.showClearAllDataDialog(this, () -> {
                viewModel.clearAllData();
                Toast.makeText(this, "Đã làm mới toàn bộ thời khóa biểu", Toast.LENGTH_SHORT).show();
            });
        });

        btnLogout.setOnClickListener(v -> {
            AppDialogHelper.showLogoutDialog(this, () -> {
                TimetableRepository.getInstance().logout();
                Intent intent = new Intent(this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            });
        });

        observeViewModel();
    }

    private void handleExportUri(Uri uri) {
        if (uri == null) return;
        try {
            String json = TimetableRepository.getInstance().exportBackupJson();
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    os.write(json.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                }
            }
            Toast.makeText(this, "Đã xuất file sao lưu thời khóa biểu thành công!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Không thể xuất file sao lưu: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void handleImportUri(Uri uri) {
        if (uri == null) return;
        try {
            StringBuilder sb = new StringBuilder();
            try (InputStream is = getContentResolver().openInputStream(uri);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
            }
            int imported = TimetableRepository.getInstance().importBackupJson(sb.toString());
            viewModel.refresh();
            Toast.makeText(this, "Đã khôi phục thành công " + imported + " tiết học!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "File sao lưu không hợp lệ: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void observeViewModel() {
        viewModel.getAvatarInitials().observe(this, initials ->
                AvatarViewHelper.bindAvatar(ivAccountAvatar, tvAccountAvatar, viewModel.getAvatarBase64().getValue(), initials));
        viewModel.getAvatarBase64().observe(this, base64 ->
                AvatarViewHelper.bindAvatar(ivAccountAvatar, tvAccountAvatar, base64, viewModel.getAvatarInitials().getValue()));
        viewModel.getStudentName().observe(this, name -> tvAccountFullName.setText(name));
        viewModel.getStudentClass().observe(this, cls -> {
            if (tvAccountClassBadge != null && cls != null) {
                tvAccountClassBadge.setText("🎒 Học sinh • " + cls);
            }
        });
        viewModel.getStudentEmail().observe(this, email -> tvAccountEmail.setText(email));

        viewModel.getReminderClassEnabled().observe(this, enabled -> {
            if (enabled != null && switchReminderClass.isChecked() != enabled) {
                switchReminderClass.setChecked(enabled);
            }
        });

        viewModel.getReminderTomorrowEnabled().observe(this, enabled -> {
            if (enabled != null && switchReminderTomorrow.isChecked() != enabled) {
                switchReminderTomorrow.setChecked(enabled);
            }
        });

        viewModel.getDefaultReminderMinutes().observe(this, min -> {
            if (min != null) {
                tvDefaultReminderValue.setText(formatReminderText(min));
            }
        });

        viewModel.getSubjectCount().observe(this, sc -> updateSummaryText());
        viewModel.getScheduleCount().observe(this, sc -> updateSummaryText());
    }

    private void updateSummaryText() {
        Integer subCount = viewModel.getSubjectCount().getValue();
        Integer schCount = viewModel.getScheduleCount().getValue();
        int sub = subCount != null ? subCount : 0;
        int sch = schCount != null ? schCount : 0;
        tvDeviceDataSummary.setText(sub + " môn · " + sch + " tiết/tuần");
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.refresh();
        }
    }

    private String formatReminderText(int minutes) {
        if (minutes < 0) return "Không nhắc";
        if (minutes == 0) return "Đúng giờ";
        return "Trước " + minutes + " phút";
    }

    private void showDefaultReminderPicker() {
        final int[] values = new int[]{0, 5, 10, 15, 30, 60};
        final String[] labels = new String[]{
                "Đúng giờ", "Trước 5 phút", "Trước 10 phút", "Trước 15 phút", "Trước 30 phút", "Trước 60 phút"
        };

        new AlertDialog.Builder(this)
                .setTitle(R.string.reminder_default_title)
                .setItems(labels, (dialog, which) -> viewModel.setDefaultReminderMinutes(values[which]))
                .show();
    }

    private void showApiUrlDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(ApiConfig.getBaseUrl(this));
        input.setHint("VD: http://10.0.2.2:5180 hoặc https://ten-api.onrender.com");
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
                .setTitle("Địa chỉ Máy chủ API .NET")
                .setMessage("• Máy ảo Emulator: http://10.0.2.2:5180\n• Điện thoại thật cùng Wi-Fi: http://<IP_MÁY_TÍNH>:5180\n• Khi đưa lên Cloud: https://<ten-app>.onrender.com")
                .setView(box)
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Lưu & Đồng bộ", (d, w) -> {
                    ApiConfig.setBaseUrl(this, input.getText().toString());
                    tvCurrentApiUrl.setText("Máy chủ: " + ApiConfig.getBaseUrl(this));
                    DotNetApiSyncManager.getInstance().syncCurrentUserAsync(() -> {
                        if (viewModel != null) viewModel.refresh();
                    });
                })
                .show();
    }

    private void shareTimetable() {
        String content = TimetableRepository.getInstance().getFormattedWeeklyTimetableText();
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.putExtra(Intent.EXTRA_TEXT, content);
        sendIntent.setType("text/plain");
        Intent shareIntent = Intent.createChooser(sendIntent, "Chia sẻ thời khóa biểu");
        startActivity(shareIntent);
    }
}
