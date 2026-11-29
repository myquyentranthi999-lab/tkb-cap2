package vn.edu.vhu.studenttimetable.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;

public class ScheduleDetailViewModel extends ViewModel {

    private final TimetableRepository repository;

    private final MutableLiveData<ScheduleItem> schedule = new MutableLiveData<>();
    private final MutableLiveData<Subject> subject = new MutableLiveData<>();
    private final MutableLiveData<Boolean> deleteSuccess = new MutableLiveData<>();

    public ScheduleDetailViewModel() {
        this.repository = TimetableRepository.getInstance();
    }

    public LiveData<ScheduleItem> getSchedule() { return schedule; }
    public LiveData<Subject> getSubject() { return subject; }
    public LiveData<Boolean> getDeleteSuccess() { return deleteSuccess; }

    public void loadSchedule(String scheduleId) {
        if (scheduleId != null) {
            ScheduleItem item = repository.getScheduleById(scheduleId);
            if (item != null) {
                schedule.setValue(item);
                subject.setValue(repository.getSubjectById(item.getSubjectId()));
            }
        }
    }

    public void deleteSchedule(String scheduleId) {
        if (scheduleId != null) {
            repository.deleteSchedule(scheduleId);
            deleteSuccess.setValue(true);
        }
    }
}
