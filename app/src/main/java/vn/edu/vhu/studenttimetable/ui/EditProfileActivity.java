package vn.edu.vhu.studenttimetable.ui;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.viewmodel.EditProfileViewModel;

public class EditProfileActivity extends AppCompatActivity {

    private EditProfileViewModel viewModel;

    private TextView tvEditProfileAvatar;
    private ImageView ivEditProfileAvatar;
    private TextView btnRemoveAvatarPhoto;
    private EditText etEditFullName;
    private EditText etEditClassName;
    private TextView tvEditEmailReadonly;
    private TextView[] gradeChips;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::handlePickedAvatarUri);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);

        View statusBarScrim = findViewById(R.id.statusBarScrim);
        View bottomBar = findViewById(R.id.bottomEditProfileBar);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.editProfileRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            statusBarScrim.getLayoutParams().height = systemBars.top;
            statusBarScrim.requestLayout();
            bottomBar.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        ImageButton btnBack = findViewById(R.id.btnBackEditProfile);
        btnBack.setOnClickListener(v -> finish());

        View avatarPickerBox = findViewById(R.id.avatarPickerBox);
        tvEditProfileAvatar = findViewById(R.id.tvEditProfileAvatar);
        ivEditProfileAvatar = findViewById(R.id.ivEditProfileAvatar);
        TextView btnPickAvatarPhoto = findViewById(R.id.btnPickAvatarPhoto);
        btnRemoveAvatarPhoto = findViewById(R.id.btnRemoveAvatarPhoto);
        etEditFullName = findViewById(R.id.etEditFullName);
        etEditClassName = findViewById(R.id.etEditClassName);
        tvEditEmailReadonly = findViewById(R.id.tvEditEmailReadonly);
        MaterialButton btnCancel = findViewById(R.id.btnCancelEditProfile);
        MaterialButton btnSave = findViewById(R.id.btnSaveEditProfile);

        gradeChips = new TextView[]{
                findViewById(R.id.chipEditGrade6),
                findViewById(R.id.chipEditGrade7),
                findViewById(R.id.chipEditGrade8),
                findViewById(R.id.chipEditGrade9)
        };

        final String[] defaultClasses = {"Lớp 6A1", "Lớp 7A1", "Lớp 8A1", "Lớp 9A1"};
        for (int i = 0; i < gradeChips.length; i++) {
            final int idx = i;
            gradeChips[i].setOnClickListener(v -> {
                etEditClassName.setText(defaultClasses[idx]);
                etEditClassName.setSelection(etEditClassName.getText().length());
                highlightGradeChip(idx);
            });
        }

        View.OnClickListener openGallery = v -> pickImageLauncher.launch("image/*");
        avatarPickerBox.setOnClickListener(openGallery);
        btnPickAvatarPhoto.setOnClickListener(openGallery);

        btnRemoveAvatarPhoto.setOnClickListener(v -> {
            viewModel.updateAvatar("");
            Toast.makeText(this, "Đã chuyển về ảnh chữ cái tên", Toast.LENGTH_SHORT).show();
        });

        btnCancel.setOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(EditProfileViewModel.class);

        viewModel.getStudentName().observe(this, name -> {
            if (name != null && etEditFullName.getText().toString().isEmpty()) {
                etEditFullName.setText(name);
            }
        });

        viewModel.getStudentClass().observe(this, cls -> {
            if (cls != null && etEditClassName.getText().toString().isEmpty()) {
                etEditClassName.setText(cls);
                syncGradeChipHighlight(cls);
            }
        });

        viewModel.getStudentEmail().observe(this, email -> {
            if (email != null) {
                tvEditEmailReadonly.setText(email);
            }
        });

        viewModel.getAvatarInitials().observe(this, initials -> {
            if (initials != null) {
                AvatarViewHelper.bindAvatar(ivEditProfileAvatar, tvEditProfileAvatar,
                        viewModel.getAvatarBase64().getValue(), initials);
            }
        });

        viewModel.getAvatarBase64().observe(this, base64 -> {
            String initials = viewModel.getAvatarInitials().getValue();
            AvatarViewHelper.bindAvatar(ivEditProfileAvatar, tvEditProfileAvatar, base64, initials);
            boolean hasPhoto = base64 != null && !base64.trim().isEmpty();
            btnRemoveAvatarPhoto.setVisibility(hasPhoto ? View.VISIBLE : View.GONE);
        });

        viewModel.getNameError().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getUpdateSuccess().observe(this, success -> {
            if (Boolean.TRUE.equals(success)) {
                Toast.makeText(this, "Đã lưu hồ sơ & đồng bộ ảnh đại diện!", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        etEditFullName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s != null && s.length() > 0) {
                    tvEditProfileAvatar.setText(viewModel.computeInitials(s.toString()));
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnSave.setOnClickListener(v -> {
            String name = etEditFullName.getText().toString();
            String cls = etEditClassName.getText().toString();
            viewModel.updateProfile(name, cls);
        });
    }

    private void handlePickedAvatarUri(Uri uri) {
        if (uri == null) return;
        String encoded = AvatarViewHelper.encodeUriToBase64(this, uri);
        if (encoded != null && !encoded.isEmpty()) {
            viewModel.updateAvatar(encoded);
            Toast.makeText(this, "Đã cập nhật ảnh đại diện mới!", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Không thể đọc ảnh này, vui lòng chọn ảnh khác", Toast.LENGTH_SHORT).show();
        }
    }

    private void syncGradeChipHighlight(String className) {
        if (className.contains("6")) highlightGradeChip(0);
        else if (className.contains("7")) highlightGradeChip(1);
        else if (className.contains("9")) highlightGradeChip(3);
        else highlightGradeChip(2);
    }

    private void highlightGradeChip(int activeIdx) {
        for (int i = 0; i < gradeChips.length; i++) {
            boolean active = (i == activeIdx);
            gradeChips[i].setBackgroundResource(active ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
            gradeChips[i].setTextColor(ContextCompat.getColor(this, active ? R.color.white : R.color.text_secondary));
        }
    }
}
