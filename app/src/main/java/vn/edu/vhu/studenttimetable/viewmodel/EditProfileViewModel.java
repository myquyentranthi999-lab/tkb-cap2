package vn.edu.vhu.studenttimetable.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.Locale;

import vn.edu.vhu.studenttimetable.data.TimetableRepository;

public class EditProfileViewModel extends ViewModel {

    private final TimetableRepository repository;

    private final MutableLiveData<String> studentName = new MutableLiveData<>();
    private final MutableLiveData<String> studentClass = new MutableLiveData<>();
    private final MutableLiveData<String> studentEmail = new MutableLiveData<>();
    private final MutableLiveData<String> avatarInitials = new MutableLiveData<>();
    private final MutableLiveData<String> avatarBase64 = new MutableLiveData<>();
    private final MutableLiveData<String> nameError = new MutableLiveData<>();
    private final MutableLiveData<Boolean> updateSuccess = new MutableLiveData<>();

    public EditProfileViewModel() {
        this.repository = TimetableRepository.getInstance();
        loadProfile();
    }

    public LiveData<String> getStudentName() { return studentName; }
    public LiveData<String> getStudentClass() { return studentClass; }
    public LiveData<String> getStudentEmail() { return studentEmail; }
    public LiveData<String> getAvatarInitials() { return avatarInitials; }
    public LiveData<String> getAvatarBase64() { return avatarBase64; }
    public LiveData<String> getNameError() { return nameError; }
    public LiveData<Boolean> getUpdateSuccess() { return updateSuccess; }

    public void loadProfile() {
        studentName.setValue(repository.getStudentFullName());
        studentClass.setValue(repository.getStudentClassName());
        studentEmail.setValue(repository.getStudentEmail());
        avatarInitials.setValue(repository.getStudentAvatarInitials());
        avatarBase64.setValue(repository.getStudentAvatarBase64());
    }

    public void updateAvatar(String base64) {
        repository.updateAvatarBase64(base64);
        avatarBase64.setValue(base64 != null ? base64 : "");
    }

    public String computeInitials(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            return "HS";
        }
        String[] parts = fullName.trim().split("\\s+");
        if (parts.length >= 2) {
            String secondLast = parts[parts.length - 2].substring(0, 1).toUpperCase(Locale.ROOT);
            String last = parts[parts.length - 1].substring(0, 1).toUpperCase(Locale.ROOT);
            return secondLast + last;
        }
        String w = parts[0].toUpperCase(Locale.ROOT);
        return w.length() >= 2 ? w.substring(0, 2) : w;
    }

    public boolean updateProfile(String fullName, String className) {
        nameError.setValue(null);
        String trimmed = fullName != null ? fullName.trim() : "";
        if (trimmed.length() < 2) {
            nameError.setValue("Vui lòng nhập tên của em (tối thiểu 2 ký tự)");
            return false;
        }

        repository.updateProfile(trimmed, className);
        updateSuccess.setValue(true);
        return true;
    }
}
