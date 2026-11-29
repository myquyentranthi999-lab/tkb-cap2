package vn.edu.vhu.studenttimetable.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import vn.edu.vhu.studenttimetable.data.TimetableRepository;

public class AccountViewModel extends ViewModel {

    private final TimetableRepository repository;

    private final MutableLiveData<String> studentName = new MutableLiveData<>();
    private final MutableLiveData<String> studentClass = new MutableLiveData<>();
    private final MutableLiveData<String> studentEmail = new MutableLiveData<>();
    private final MutableLiveData<String> avatarInitials = new MutableLiveData<>();
    private final MutableLiveData<String> avatarBase64 = new MutableLiveData<>();
    private final MutableLiveData<Integer> subjectCount = new MutableLiveData<>();
    private final MutableLiveData<Integer> scheduleCount = new MutableLiveData<>();
    private final MutableLiveData<Boolean> reminderClassEnabled = new MutableLiveData<>();
    private final MutableLiveData<Integer> defaultReminderMinutes = new MutableLiveData<>();
    private final MutableLiveData<Boolean> reminderTomorrowEnabled = new MutableLiveData<>();

    public AccountViewModel() {
        this.repository = TimetableRepository.getInstance();
        refresh();
    }

    public LiveData<String> getStudentName() { return studentName; }
    public LiveData<String> getStudentClass() { return studentClass; }
    public LiveData<String> getStudentEmail() { return studentEmail; }
    public LiveData<String> getAvatarInitials() { return avatarInitials; }
    public LiveData<String> getAvatarBase64() { return avatarBase64; }
    public LiveData<Integer> getSubjectCount() { return subjectCount; }
    public LiveData<Integer> getScheduleCount() { return scheduleCount; }
    public LiveData<Boolean> getReminderClassEnabled() { return reminderClassEnabled; }
    public LiveData<Integer> getDefaultReminderMinutes() { return defaultReminderMinutes; }
    public LiveData<Boolean> getReminderTomorrowEnabled() { return reminderTomorrowEnabled; }

    public void refresh() {
        studentName.setValue(repository.getStudentFullName());
        studentClass.setValue(repository.getStudentClassName());
        studentEmail.setValue(repository.getStudentEmail());
        avatarInitials.setValue(repository.getStudentAvatarInitials());
        avatarBase64.setValue(repository.getStudentAvatarBase64());
        subjectCount.setValue(repository.getAllSubjects().size());
        scheduleCount.setValue(repository.getTotalSchedulesCount());

        reminderClassEnabled.setValue(repository.isReminderEnabled());
        defaultReminderMinutes.setValue(repository.getDefaultReminderMinutes());
        reminderTomorrowEnabled.setValue(repository.isTomorrowReminderEnabled());
    }

    public void setReminderClass(boolean enabled) {
        repository.setReminderEnabled(enabled);
        reminderClassEnabled.setValue(enabled);
    }

    public void setDefaultReminderMinutes(int minutes) {
        repository.setDefaultReminderMinutes(minutes);
        defaultReminderMinutes.setValue(minutes);
    }

    public void setReminderTomorrow(boolean enabled) {
        repository.setTomorrowReminderEnabled(enabled);
        reminderTomorrowEnabled.setValue(enabled);
    }

    public int seedTHCSSubjects() {
        int added = repository.seedTHCSSubjectsIfMissing();
        refresh();
        return added;
    }

    public void clearAllData() {
        repository.clearAllData();
        refresh();
    }
}
