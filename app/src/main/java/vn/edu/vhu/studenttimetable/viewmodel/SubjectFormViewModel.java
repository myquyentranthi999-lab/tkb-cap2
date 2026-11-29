package vn.edu.vhu.studenttimetable.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import vn.edu.vhu.studenttimetable.data.THCSPresets;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.Subject;

public class SubjectFormViewModel extends ViewModel {

    private final TimetableRepository repository;

    private final MutableLiveData<Subject> subject = new MutableLiveData<>();
    private final MutableLiveData<Integer> selectedColorIndex = new MutableLiveData<>(0);
    private final MutableLiveData<String> selectedIconCode = new MutableLiveData<>("none");

    private final MutableLiveData<String> nameError = new MutableLiveData<>();
    private final MutableLiveData<String> codeError = new MutableLiveData<>();
    private final MutableLiveData<String> creditsError = new MutableLiveData<>();
    private final MutableLiveData<String> lecturerError = new MutableLiveData<>();

    private final MutableLiveData<Boolean> saveSuccess = new MutableLiveData<>();

    public SubjectFormViewModel() {
        this.repository = TimetableRepository.getInstance();
        this.selectedColorIndex.setValue(0);
    }

    public LiveData<Subject> getSubject() { return subject; }
    public LiveData<Integer> getSelectedColorIndex() { return selectedColorIndex; }
    public LiveData<String> getSelectedIconCode() { return selectedIconCode; }

    public LiveData<String> getNameError() { return nameError; }
    public LiveData<String> getCodeError() { return codeError; }
    public LiveData<String> getCreditsError() { return creditsError; }
    public LiveData<String> getLecturerError() { return lecturerError; }
    public LiveData<Boolean> getSaveSuccess() { return saveSuccess; }

    public void setColorIndex(int index) { selectedColorIndex.setValue(index); }
    public void setIconCode(String iconCode) { selectedIconCode.setValue(iconCode); }

    public void loadSubject(String id) {
        if (id != null && !id.isEmpty()) {
            Subject s = repository.getSubjectById(id);
            if (s != null) {
                subject.setValue(s);
                selectedColorIndex.setValue(s.getColorIndex());
                selectedIconCode.setValue(s.getIconCode());
            }
        }
    }

    public boolean saveSubject(String subjectId, String name, String code, String creditsStr, String lecturer) {
        String iconCode = selectedIconCode.getValue() != null ? selectedIconCode.getValue() : "none";
        return saveSubject(subjectId, name, code, creditsStr, lecturer, iconCode);
    }

    public boolean saveSubject(String subjectId, String name, String code, String creditsStr, String lecturer, String iconCode) {
        nameError.setValue(null);
        codeError.setValue(null);
        creditsError.setValue(null);
        lecturerError.setValue(null);

        boolean hasError = false;

        String trimmedName = name != null ? name.trim() : "";
        String trimmedCode = code != null ? code.trim().toUpperCase() : "";
        String trimmedLecturer = lecturer != null ? lecturer.trim() : "";

        if (trimmedName.isEmpty()) {
            nameError.setValue("Tên môn học không được để trống");
            hasError = true;
        }

        // Nếu học sinh để trống ký hiệu, tự sinh ký hiệu viết tắt không trùng
        if (trimmedCode.isEmpty() && !trimmedName.isEmpty()) {
            String base = Subject.computeInitials(trimmedName);
            trimmedCode = base;
            int suffix = 2;
            while (repository.isSubjectCodeExists(trimmedCode, subjectId)) {
                trimmedCode = base + suffix++;
            }
        } else if (repository.isSubjectCodeExists(trimmedCode, subjectId)) {
            codeError.setValue("Ký hiệu môn này đã tồn tại");
            hasError = true;
        }

        int periods = 2;
        if (creditsStr != null && !creditsStr.trim().isEmpty()) {
            try {
                periods = Integer.parseInt(creditsStr.trim());
                if (periods < 1 || periods > 12) {
                    creditsError.setValue("Số tiết/tuần từ 1 đến 12");
                    hasError = true;
                }
            } catch (Exception e) {
                creditsError.setValue("Số tiết/tuần từ 1 đến 12");
                hasError = true;
            }
        }

        if (hasError) {
            return false;
        }

        int colorIdx = THCSPresets.resolveFixedColorIndex(trimmedName);
        String safeIcon = (iconCode != null && !iconCode.trim().isEmpty()) ? iconCode : "none";

        if (subjectId == null) {
            repository.addSubject(trimmedName, trimmedCode, periods, trimmedLecturer, colorIdx, safeIcon);
        } else {
            repository.updateSubject(subjectId, trimmedName, trimmedCode, periods, trimmedLecturer, colorIdx, safeIcon);
        }

        saveSuccess.setValue(true);
        return true;
    }
}
