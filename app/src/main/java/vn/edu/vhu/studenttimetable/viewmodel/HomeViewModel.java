package vn.edu.vhu.studenttimetable.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;

public class HomeViewModel extends ViewModel {

    private final TimetableRepository repository;

    private final MutableLiveData<String> greeting = new MutableLiveData<>();
    private final MutableLiveData<String> todayDateText = new MutableLiveData<>();
    private final MutableLiveData<String> avatarInitials = new MutableLiveData<>();
    private final MutableLiveData<String> avatarBase64 = new MutableLiveData<>();
    private final MutableLiveData<Integer> unreadNotificationsCount = new MutableLiveData<>();
    private final MutableLiveData<Integer> subjectCount = new MutableLiveData<>();
    private final MutableLiveData<Integer> todayClassesCount = new MutableLiveData<>();
    private final MutableLiveData<Integer> weekClassesCount = new MutableLiveData<>();
    private final MutableLiveData<List<ScheduleItem>> todaySchedules = new MutableLiveData<>();

    public HomeViewModel() {
        this.repository = TimetableRepository.getInstance();
        refresh();
    }

    public LiveData<String> getGreeting() { return greeting; }
    public LiveData<String> getTodayDateText() { return todayDateText; }
    public LiveData<String> getAvatarInitials() { return avatarInitials; }
    public LiveData<String> getAvatarBase64() { return avatarBase64; }
    public LiveData<Integer> getUnreadNotificationsCount() { return unreadNotificationsCount; }
    public LiveData<Integer> getSubjectCount() { return subjectCount; }
    public LiveData<Integer> getTodayClassesCount() { return todayClassesCount; }
    public LiveData<Integer> getWeekClassesCount() { return weekClassesCount; }
    public LiveData<List<ScheduleItem>> getTodaySchedules() { return todaySchedules; }

    public void refresh() {
        String prefix = TimetableRepository.getDynamicGreetingPrefix();
        greeting.setValue(prefix + ", " + repository.getStudentGreetingName() + "!");
        todayDateText.setValue("🎒 " + repository.getStudentClassName() + "  •  " + TimetableRepository.getTodayFullDateString());
        avatarInitials.setValue(repository.getStudentAvatarInitials());
        avatarBase64.setValue(repository.getStudentAvatarBase64());
        unreadNotificationsCount.setValue(repository.getUnreadNotificationCount());

        int todayDow = TimetableRepository.getTodayDayOfWeek();
        List<ScheduleItem> todayList = repository.getSchedulesByDay(todayDow);
        todaySchedules.setValue(todayList);
        todayClassesCount.setValue(todayList.size());

        subjectCount.setValue(repository.getAllSubjects().size());
        weekClassesCount.setValue(repository.getTotalSchedulesCount());
    }
}
