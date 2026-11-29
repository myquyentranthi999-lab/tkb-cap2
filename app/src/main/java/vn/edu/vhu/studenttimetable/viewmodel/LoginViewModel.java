package vn.edu.vhu.studenttimetable.viewmodel;

import android.util.Patterns;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import vn.edu.vhu.studenttimetable.data.DotNetApiSyncManager;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;

public class LoginViewModel extends ViewModel {

    private final TimetableRepository repository;
    private final DotNetApiSyncManager syncManager;

    private final MutableLiveData<String> emailError = new MutableLiveData<>();
    private final MutableLiveData<String> nameError = new MutableLiveData<>();
    private final MutableLiveData<String> passwordError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> loginSuccess = new MutableLiveData<>();

    public LoginViewModel() {
        this.repository = TimetableRepository.getInstance();
        this.syncManager = DotNetApiSyncManager.getInstance();
    }

    public LiveData<String> getEmailError() { return emailError; }
    public LiveData<String> getNameError() { return nameError; }
    public LiveData<String> getPasswordError() { return passwordError; }
    public LiveData<Boolean> getIsLoading() { return isLoading; }
    public LiveData<Boolean> getLoginSuccess() { return loginSuccess; }
    public LiveData<String> getSyncStatus() { return syncManager.getSyncStatus(); }

    public boolean isLoggedIn() {
        return repository.isLoggedIn();
    }

    public void login(String email, String password) {
        emailError.setValue(null);
        passwordError.setValue(null);

        String trimmedEmail = email != null ? email.trim() : "";
        String trimmedPassword = password != null ? password.trim() : "";

        if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            emailError.setValue("Vui lòng nhập email hợp lệ");
            return;
        }

        if (trimmedPassword.isEmpty()) {
            passwordError.setValue("Vui lòng nhập mật khẩu");
            return;
        }

        isLoading.setValue(true);
        syncManager.loginAccount(trimmedEmail, trimmedPassword, (success, errorMsg) -> {
            isLoading.setValue(false);
            if (success) {
                loginSuccess.setValue(true);
            } else {
                passwordError.setValue(errorMsg != null ? errorMsg : "Email hoặc mật khẩu không chính xác");
            }
        });
    }

    public void register(String email, String fullName, String password) {
        emailError.setValue(null);
        nameError.setValue(null);
        passwordError.setValue(null);

        String trimmedName = fullName != null ? fullName.trim() : "";
        String trimmedEmail = email != null ? email.trim() : "";
        String trimmedPassword = password != null ? password.trim() : "";

        if (trimmedName.length() < 2) {
            nameError.setValue("Vui lòng nhập họ và tên (ít nhất 2 ký tự)");
            return;
        }

        if (trimmedEmail.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            emailError.setValue("Vui lòng nhập email đúng định dạng");
            return;
        }

        if (trimmedPassword.length() < 4) {
            passwordError.setValue("Mật khẩu cần ít nhất 4 ký tự");
            return;
        }

        isLoading.setValue(true);
        syncManager.registerAccount(trimmedEmail, trimmedName, trimmedPassword, (success, errorMsg) -> {
            isLoading.setValue(false);
            if (success) {
                loginSuccess.setValue(true);
            } else {
                emailError.setValue(errorMsg != null ? errorMsg : "Email này đã được đăng ký. Vui lòng chuyển sang Đăng nhập.");
            }
        });
    }
}
