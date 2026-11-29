package vn.edu.vhu.studenttimetable.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;

import vn.edu.vhu.studenttimetable.MainActivity;
import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.data.ApiConfig;
import vn.edu.vhu.studenttimetable.data.DotNetApiSyncManager;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.viewmodel.LoginViewModel;

public class LoginActivity extends AppCompatActivity {

    private LoginViewModel viewModel;
    private boolean isRegisterMode = false;

    private TextView tabModeLogin;
    private TextView tabModeRegister;
    private TextView tvLoginTitle;
    private TextView tvLoginSubtitle;

    private View groupFullName;
    private LinearLayout boxLoginFullName;
    private EditText etLoginFullName;
    private TextView tvNameError;

    private LinearLayout boxLoginEmail;
    private EditText etLoginEmail;
    private TextView tvEmailError;
    private LinearLayout boxLoginPassword;
    private EditText etLoginPassword;
    private TextView tvTogglePassword;
    private TextView tvPasswordError;
    private boolean isPasswordVisible = false;

    private MaterialButton btnLogin;
    private TextView tvToggleMode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        TimetableRepository.getInstance().init(this);

        viewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        if (viewModel.isLoggedIn()) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        View statusBarScrim = findViewById(R.id.statusBarScrim);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.loginRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            statusBarScrim.getLayoutParams().height = systemBars.top;
            statusBarScrim.requestLayout();
            v.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        tabModeLogin = findViewById(R.id.tabModeLogin);
        tabModeRegister = findViewById(R.id.tabModeRegister);
        tvLoginTitle = findViewById(R.id.tvLoginTitle);
        tvLoginSubtitle = findViewById(R.id.tvLoginSubtitle);

        groupFullName = findViewById(R.id.groupFullName);
        boxLoginFullName = findViewById(R.id.boxLoginFullName);
        etLoginFullName = findViewById(R.id.etLoginFullName);
        tvNameError = findViewById(R.id.tvNameError);

        boxLoginEmail = findViewById(R.id.boxLoginEmail);
        etLoginEmail = findViewById(R.id.etLoginEmail);
        tvEmailError = findViewById(R.id.tvEmailError);

        boxLoginPassword = findViewById(R.id.boxLoginPassword);
        etLoginPassword = findViewById(R.id.etLoginPassword);
        tvTogglePassword = findViewById(R.id.tvTogglePassword);
        tvPasswordError = findViewById(R.id.tvPasswordError);

        tvTogglePassword.setOnClickListener(v -> {
            isPasswordVisible = !isPasswordVisible;
            if (isPasswordVisible) {
                etLoginPassword.setTransformationMethod(HideReturnsTransformationMethod.getInstance());
                tvTogglePassword.setText("Ẩn");
            } else {
                etLoginPassword.setTransformationMethod(PasswordTransformationMethod.getInstance());
                tvTogglePassword.setText("Hiện");
            }
            etLoginPassword.setSelection(etLoginPassword.getText().length());
        });

        btnLogin = findViewById(R.id.btnLogin);
        tvToggleMode = findViewById(R.id.tvToggleMode);
        TextView tvLoginServerConfig = findViewById(R.id.tvLoginServerConfig);

        viewModel.getSyncStatus().observe(this, status -> {
            if (tvLoginServerConfig != null && status != null) {
                tvLoginServerConfig.setText(status + "  [⚙️ Đổi URL]");
            }
        });
        tvLoginServerConfig.setOnClickListener(v -> showServerConfigDialog());

        tabModeLogin.setOnClickListener(v -> setMode(false));
        tabModeRegister.setOnClickListener(v -> setMode(true));
        tvToggleMode.setOnClickListener(v -> setMode(!isRegisterMode));

        viewModel.getEmailError().observe(this, error -> {
            if (error != null) {
                boxLoginEmail.setBackgroundResource(R.drawable.bg_input_field_error);
                tvEmailError.setText(error);
                tvEmailError.setVisibility(View.VISIBLE);
            } else {
                boxLoginEmail.setBackgroundResource(R.drawable.bg_input_field);
                tvEmailError.setVisibility(View.GONE);
            }
        });

        viewModel.getNameError().observe(this, error -> {
            if (error != null) {
                boxLoginFullName.setBackgroundResource(R.drawable.bg_input_field_error);
                tvNameError.setText(error);
                tvNameError.setVisibility(View.VISIBLE);
            } else {
                boxLoginFullName.setBackgroundResource(R.drawable.bg_input_field);
                tvNameError.setVisibility(View.GONE);
            }
        });

        viewModel.getPasswordError().observe(this, error -> {
            if (error != null) {
                boxLoginPassword.setBackgroundResource(R.drawable.bg_input_field_error);
                tvPasswordError.setText(error);
                tvPasswordError.setVisibility(View.VISIBLE);
            } else {
                boxLoginPassword.setBackgroundResource(R.drawable.bg_input_field);
                tvPasswordError.setVisibility(View.GONE);
            }
        });

        viewModel.getIsLoading().observe(this, loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            btnLogin.setEnabled(!busy);
            if (busy) {
                btnLogin.setText("Đang kết nối dữ liệu...");
            } else {
                btnLogin.setText(isRegisterMode ? "Đăng ký tài khoản" : "Đăng nhập");
            }
        });

        viewModel.getLoginSuccess().observe(this, success -> {
            if (Boolean.TRUE.equals(success)) {
                startActivity(new Intent(this, MainActivity.class));
                finish();
            }
        });

        etLoginEmail.addTextChangedListener(new SimpleWatcher(() -> {
            boxLoginEmail.setBackgroundResource(R.drawable.bg_input_field);
            tvEmailError.setVisibility(View.GONE);
        }));
        etLoginFullName.addTextChangedListener(new SimpleWatcher(() -> {
            boxLoginFullName.setBackgroundResource(R.drawable.bg_input_field);
            tvNameError.setVisibility(View.GONE);
        }));
        etLoginPassword.addTextChangedListener(new SimpleWatcher(() -> {
            boxLoginPassword.setBackgroundResource(R.drawable.bg_input_field);
            tvPasswordError.setVisibility(View.GONE);
        }));

        btnLogin.setOnClickListener(v -> {
            String fullName = etLoginFullName.getText().toString();
            String email = etLoginEmail.getText().toString();
            String password = etLoginPassword.getText().toString();

            if (isRegisterMode) {
                viewModel.register(email, fullName, password);
            } else {
                viewModel.login(email, password);
            }
        });

        setMode(false);
    }

    private void showServerConfigDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setText(ApiConfig.getBaseUrl(this));
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout box = new LinearLayout(this);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(input, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        new AlertDialog.Builder(this)
                .setTitle("Địa chỉ Máy chủ API .NET")
                .setMessage("• Máy ảo Emulator: http://10.0.2.2:5180\n• Điện thoại thật cùng Wi-Fi: http://<IP_MÁY_TÍNH>:5180\n• Máy chủ Cloud: https://<ten-api>.onrender.com")
                .setView(box)
                .setNegativeButton("Đóng", null)
                .setPositiveButton("Lưu & Kiểm tra", (d, w) -> {
                    ApiConfig.setBaseUrl(this, input.getText().toString());
                    DotNetApiSyncManager.getInstance().checkServerHealthAsync();
                    Toast.makeText(this, "Đã lưu địa chỉ API: " + ApiConfig.getBaseUrl(this), Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void setMode(boolean registerMode) {
        this.isRegisterMode = registerMode;

        tvEmailError.setVisibility(View.GONE);
        tvNameError.setVisibility(View.GONE);
        tvPasswordError.setVisibility(View.GONE);
        boxLoginEmail.setBackgroundResource(R.drawable.bg_input_field);
        boxLoginFullName.setBackgroundResource(R.drawable.bg_input_field);
        boxLoginPassword.setBackgroundResource(R.drawable.bg_input_field);

        if (isRegisterMode) {
            tabModeRegister.setBackgroundResource(R.drawable.bg_chip_selected);
            tabModeRegister.setTextColor(ContextCompat.getColor(this, R.color.white));
            tabModeLogin.setBackground(null);
            tabModeLogin.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

            tvLoginTitle.setText("Tạo tài khoản mới");
            tvLoginSubtitle.setText("Nhập họ tên, email và mật khẩu để bắt đầu lập thời khóa biểu mới từ đầu.");
            groupFullName.setVisibility(View.VISIBLE);
            btnLogin.setText("Đăng ký tài khoản");
            tvToggleMode.setText("Đã có tài khoản? Chuyển sang Đăng nhập");
        } else {
            tabModeLogin.setBackgroundResource(R.drawable.bg_chip_selected);
            tabModeLogin.setTextColor(ContextCompat.getColor(this, R.color.white));
            tabModeRegister.setBackground(null);
            tabModeRegister.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));

            tvLoginTitle.setText("Đăng nhập tài khoản");
            tvLoginSubtitle.setText("Nhập email và mật khẩu để vào lại tài khoản và xem thời khóa biểu đã tạo.");
            groupFullName.setVisibility(View.GONE);
            btnLogin.setText("Đăng nhập");
            tvToggleMode.setText("Chưa có tài khoản? Đăng ký ngay");
        }
    }

    private static class SimpleWatcher implements TextWatcher {
        private final Runnable onChange;

        SimpleWatcher(Runnable onChange) {
            this.onChange = onChange;
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            onChange.run();
        }

        @Override
        public void afterTextChanged(Editable s) {
        }
    }
}
