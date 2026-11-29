package vn.edu.vhu.studenttimetable.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import java.util.List;

import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.Subject;

public class SubjectViewModel extends ViewModel {

    private final TimetableRepository repository;

    private final MutableLiveData<List<Subject>> subjects = new MutableLiveData<>();
    private final MutableLiveData<Integer> totalSubjects = new MutableLiveData<>();
    private final MutableLiveData<Integer> totalCredits = new MutableLiveData<>();
    private final MutableLiveData<String> currentQuery = new MutableLiveData<>("");

    public SubjectViewModel() {
        this.repository = TimetableRepository.getInstance();
        loadSubjects("");
    }

    public LiveData<List<Subject>> getSubjects() { return subjects; }
    public LiveData<Integer> getTotalSubjects() { return totalSubjects; }
    public LiveData<Integer> getTotalCredits() { return totalCredits; }
    public LiveData<String> getCurrentQuery() { return currentQuery; }

    public void loadSubjects(String query) {
        currentQuery.setValue(query);
        List<Subject> list = repository.searchSubjects(query);
        subjects.setValue(list);

        totalSubjects.setValue(list.size());
        totalCredits.setValue(repository.getTotalCredits(list));
    }

    public int seedTHCSSubjects() {
        int added = repository.seedTHCSSubjectsIfMissing();
        loadSubjects(currentQuery.getValue() != null ? currentQuery.getValue() : "");
        return added;
    }

    public void deleteSubject(String subjectId) {
        repository.deleteSubject(subjectId);
        loadSubjects(currentQuery.getValue() != null ? currentQuery.getValue() : "");
    }
}
