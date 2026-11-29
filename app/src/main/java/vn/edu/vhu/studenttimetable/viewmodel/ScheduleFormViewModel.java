package vn.edu.vhu.studenttimetable.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;
import java.util.Locale;

import vn.edu.vhu.studenttimetable.data.THCSPresets;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;

public class ScheduleFormViewModel extends ViewModel {

    private final TimetableRepository repository;

    private final MutableLiveData<List<Subject>> subjects = new MutableLiveData<>();
    private final MutableLiveData<ScheduleItem> schedule = new MutableLiveData<>();

    private final MutableLiveData<String> subjectError = new MutableLiveData<>();
    private final MutableLiveData<String> timeError = new MutableLiveData<>();
    private final MutableLiveData<ScheduleItem> conflictSchedule = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saveSuccess = new MutableLiveData<>();

    public ScheduleFormViewModel() {
        this.repository = TimetableRepository.getInstance();
    }

    public LiveData<List<Subject>> getSubjects() { return subjects; }
    public LiveData<ScheduleItem> getSchedule() { return schedule; }

    public LiveData<String> getSubjectError() { return subjectError; }
    public LiveData<String> getTimeError() { return timeError; }
    public LiveData<ScheduleItem> getConflictSchedule() { return conflictSchedule; }
    public LiveData<Boolean> getSaveSuccess() { return saveSuccess; }

    public int getDefaultReminderMinutes() {
        return repository.getDefaultReminderMinutes();
    }

    public String getDefaultRoomName() {
        return repository.getStudentClassName();
    }

    public void loadSchedule(String scheduleId) {
        if (scheduleId != null && !scheduleId.isEmpty()) {
            ScheduleItem item = repository.getScheduleById(scheduleId);
            if (item != null) {
                schedule.setValue(item);
            }
        }
    }

    public boolean validateAndSave(String scheduleId, String subjectName, String lecturer,
                                   int dayOfWeek, String startTime, String endTime, String room,
                                   String note, int reminderMinutes, int colorIndex, String iconCode,
                                   String sessionType, boolean force) {
        subjectError.setValue(null);
        timeError.setValue(null);
        conflictSchedule.setValue(null);

        String cleanName = subjectName != null ? subjectName.trim() : "";
        if (cleanName.isEmpty()) {
            subjectError.setValue("Vui lòng chọn hoặc nhập tên môn học");
            return false;
        }

        if (startTime == null || endTime == null || startTime.isEmpty() || endTime.isEmpty()) {
            timeError.setValue("Vui lòng chọn tiết học hoặc giờ bắt đầu/kết thúc");
            return false;
        }

        if (endTime.compareTo(startTime) <= 0) {
            timeError.setValue("Giờ kết thúc phải sau giờ bắt đầu");
            return false;
        }

        String safeSessionType = sessionType != null ? sessionType : ScheduleItem.SESSION_NORMAL;
        // Chỉ kiểm tra trùng giờ nếu buổi này KHÔNG phải là buổi được nghỉ
        if (!force && !ScheduleItem.SESSION_OFF.equalsIgnoreCase(safeSessionType)) {
            ScheduleItem conflict = repository.checkScheduleConflict(scheduleId, dayOfWeek, startTime, endTime);
            if (conflict != null) {
                conflictSchedule.setValue(conflict);
                return false;
            }
        }

        Subject matched = repository.findSubjectByName(cleanName);
        THCSPresets.SubjectPreset preset = THCSPresets.findByName(cleanName);
        int fixedColor = THCSPresets.resolveFixedColorIndex(cleanName);

        String finalSubjectId;
        String autoCode = preset != null ? preset.code : Subject.computeInitials(cleanName);
        int defaultPeriods = preset != null ? preset.periodsPerWeek : 2;
        String cleanLecturer = lecturer != null ? lecturer.trim() : "";

        if (matched != null) {
            finalSubjectId = matched.getId();
            String finalLecturer = !cleanLecturer.isEmpty() ? cleanLecturer : matched.getLecturer();
            repository.updateSubject(finalSubjectId, cleanName, matched.getCode(), matched.getCredits(), finalLecturer, fixedColor, iconCode);
        } else {
            finalSubjectId = repository.addSubject(cleanName, autoCode, defaultPeriods, cleanLecturer, fixedColor, iconCode);
        }

        String safeRoom = (room != null && !room.trim().isEmpty()) ? room.trim() : repository.getStudentClassName();
        String safeNote = normalizeSpecialSessionNote(note, safeSessionType);

        if (scheduleId != null) {
            repository.updateSchedule(scheduleId, finalSubjectId, dayOfWeek, startTime, endTime, safeRoom, safeNote, reminderMinutes, safeSessionType);
        } else {
            repository.addSchedule(finalSubjectId, dayOfWeek, startTime, endTime, safeRoom, safeNote, reminderMinutes, safeSessionType);
        }

        saveSuccess.setValue(true);
        return true;
    }

    private String normalizeSpecialSessionNote(String rawNote, String sessionType) {
        String clean = rawNote != null ? rawNote.trim() : "";
        if (ScheduleItem.SESSION_MAKEUP.equalsIgnoreCase(sessionType)) {
            if (clean.isEmpty() || clean.equalsIgnoreCase("Buổi học bù:") || clean.equalsIgnoreCase("Buổi học bù")) {
                return "Buổi học bù: Dạy bù theo thông báo của giáo viên bộ môn.";
            }
            String lower = clean.toLowerCase(Locale.ROOT);
            if (!lower.contains("học bù") && !lower.contains("buổi bù") && !lower.contains("dạy bù")) {
                return "Buổi học bù: " + clean;
            }
            return clean;
        }
        if (ScheduleItem.SESSION_OFF.equalsIgnoreCase(sessionType)) {
            if (clean.isEmpty() || clean.equalsIgnoreCase("Buổi được nghỉ:") || clean.equalsIgnoreCase("Buổi được nghỉ")) {
                return "Buổi được nghỉ: Học sinh được nghỉ tiết này theo thông báo của giáo viên.";
            }
            String lower = clean.toLowerCase(Locale.ROOT);
            if (!lower.contains("được nghỉ") && !lower.contains("buổi nghỉ") && !lower.contains("nghỉ học")) {
                return "Buổi được nghỉ: " + clean;
            }
            return clean;
        }
        return clean;
    }
}
