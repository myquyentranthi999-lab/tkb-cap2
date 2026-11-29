package vn.edu.vhu.studenttimetable.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;

public class TimetableViewModel extends ViewModel {

    private final TimetableRepository repository;

    private final MutableLiveData<Boolean> isWeekMode = new MutableLiveData<>(false);
    private final MutableLiveData<Integer> selectedDay = new MutableLiveData<>(TimetableRepository.getTodayDayOfWeek());
    private final MutableLiveData<Integer> weekOffset = new MutableLiveData<>(0);
    private final MutableLiveData<List<ScheduleItem>> daySchedules = new MutableLiveData<>();
    private final MutableLiveData<List<ScheduleItem>> allSchedules = new MutableLiveData<>();

    public TimetableViewModel() {
        this.repository = TimetableRepository.getInstance();
        String saved = repository.getViewMode();
        isWeekMode.setValue("WEEK".equalsIgnoreCase(saved));
        refresh();
    }

    public LiveData<Boolean> getIsWeekMode() { return isWeekMode; }
    public LiveData<Integer> getSelectedDay() { return selectedDay; }
    public LiveData<Integer> getWeekOffset() { return weekOffset; }
    public LiveData<List<ScheduleItem>> getDaySchedules() { return daySchedules; }
    public LiveData<List<ScheduleItem>> getAllSchedules() { return allSchedules; }

    public void setWeekMode(boolean weekMode) {
        isWeekMode.setValue(weekMode);
        repository.setViewMode(weekMode ? "WEEK" : "DAY");
        refresh();
    }

    public void setSelectedDay(int day) {
        selectedDay.setValue(day);
        refreshDaySchedules();
    }

    public void changeWeekOffset(int delta) {
        Integer current = weekOffset.getValue();
        int newVal = (current != null ? current : 0) + delta;
        weekOffset.setValue(newVal);
        refresh();
    }

    public void refresh() {
        allSchedules.setValue(repository.getAllSchedules());
        refreshDaySchedules();
    }

    private void refreshDaySchedules() {
        int day = selectedDay.getValue() != null ? selectedDay.getValue() : TimetableRepository.getTodayDayOfWeek();
        daySchedules.setValue(repository.getSchedulesByDay(day));
    }

    public Subject getSubjectById(String subjectId) {
        return repository.getSubjectById(subjectId);
    }

    public List<ScheduleItem> getSchedulesForDay(int day) {
        return repository.getSchedulesByDay(day);
    }
}
