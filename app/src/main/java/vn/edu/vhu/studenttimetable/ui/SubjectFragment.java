package vn.edu.vhu.studenttimetable.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.adapter.SubjectAdapter;
import vn.edu.vhu.studenttimetable.model.Subject;
import vn.edu.vhu.studenttimetable.viewmodel.SubjectViewModel;

public class SubjectFragment extends Fragment {

    private SubjectViewModel viewModel;

    private EditText etSearchSubject;
    private ImageButton btnClearSearch;
    private LinearLayout subjectSummaryRow;
    private TextView tvTotalSubjects;
    private TextView tvTotalCredits;
    private RecyclerView rvSubjects;
    private LinearLayout emptySubjectContainer;
    private LinearLayout emptySearchContainer;
    private TextView tvEmptySearchSubtitle;
    private SubjectAdapter subjectAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_subject, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etSearchSubject = view.findViewById(R.id.etSearchSubject);
        btnClearSearch = view.findViewById(R.id.btnClearSearch);
        subjectSummaryRow = view.findViewById(R.id.subjectSummaryRow);
        tvTotalSubjects = view.findViewById(R.id.tvTotalSubjects);
        tvTotalCredits = view.findViewById(R.id.tvTotalCredits);
        rvSubjects = view.findViewById(R.id.rvSubjects);
        emptySubjectContainer = view.findViewById(R.id.emptySubjectContainer);
        emptySearchContainer = view.findViewById(R.id.emptySearchContainer);
        tvEmptySearchSubtitle = view.findViewById(R.id.tvEmptySearchSubtitle);
        View btnAddFirstSubject = view.findViewById(R.id.btnAddFirstSubject);
        View btnSeedTHCSSubjects = view.findViewById(R.id.btnSeedTHCSSubjects);
        View btnQuickSeedSubjects = view.findViewById(R.id.btnQuickSeedSubjects);

        if (btnAddFirstSubject != null) {
            btnAddFirstSubject.setOnClickListener(v -> {
                Intent intent = new Intent(requireContext(), SubjectFormActivity.class);
                startActivity(intent);
            });
        }

        View.OnClickListener seedClickListener = v -> {
            int added = viewModel.seedTHCSSubjects();
            if (added > 0) {
                Toast.makeText(requireContext(), "Đã nạp thêm " + added + " môn học chuẩn THCS!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "Đã có đủ trọn bộ 13 môn chuẩn THCS!", Toast.LENGTH_SHORT).show();
            }
        };
        if (btnSeedTHCSSubjects != null) btnSeedTHCSSubjects.setOnClickListener(seedClickListener);
        if (btnQuickSeedSubjects != null) btnQuickSeedSubjects.setOnClickListener(seedClickListener);

        viewModel = new ViewModelProvider(this).get(SubjectViewModel.class);

        rvSubjects.setLayoutManager(new LinearLayoutManager(requireContext()));
        subjectAdapter = new SubjectAdapter(new SubjectAdapter.OnSubjectActionListener() {
            @Override
            public void onEditSubject(Subject subject) {
                Intent intent = new Intent(requireContext(), SubjectFormActivity.class);
                intent.putExtra(SubjectFormActivity.EXTRA_SUBJECT_ID, subject.getId());
                startActivity(intent);
            }

            @Override
            public void onDeleteSubject(Subject subject) {
                String msg = "Bạn có chắc chắn muốn xóa môn học “"
                        + subject.getName() + "” (" + subject.getCode()
                        + ")? Các lịch học thuộc môn này cũng sẽ bị xóa.";
                DeleteConfirmDialog.show(requireContext(), msg, () -> {
                    viewModel.deleteSubject(subject.getId());
                });
            }
        });
        rvSubjects.setAdapter(subjectAdapter);

        observeViewModel();

        etSearchSubject.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s != null ? s.toString() : "";
                btnClearSearch.setVisibility(query.isEmpty() ? View.GONE : View.VISIBLE);
                viewModel.loadSubjects(query);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnClearSearch.setOnClickListener(v -> etSearchSubject.setText(""));
    }

    private void observeViewModel() {
        viewModel.getSubjects().observe(getViewLifecycleOwner(), results -> {
            String query = etSearchSubject.getText().toString();
            if (results == null || results.isEmpty()) {
                if (query.trim().isEmpty()) {
                    // Case 1: Chưa có môn học nào (Hình 22)
                    subjectSummaryRow.setVisibility(View.GONE);
                    rvSubjects.setVisibility(View.GONE);
                    emptySearchContainer.setVisibility(View.GONE);
                    emptySubjectContainer.setVisibility(View.VISIBLE);
                } else {
                    // Case 2: Tìm kiếm không thấy kết quả (Hình 24)
                    subjectSummaryRow.setVisibility(View.GONE);
                    rvSubjects.setVisibility(View.GONE);
                    emptySubjectContainer.setVisibility(View.GONE);
                    emptySearchContainer.setVisibility(View.VISIBLE);
                    tvEmptySearchSubtitle.setText(
                            "Không có kết quả phù hợp với “" + query.trim() + "”.\nHãy thử tìm theo tên hoặc mã môn khác."
                    );
                }
            } else {
                // Case 3: Danh sách môn học hiển thị bình thường (Hình 21)
                emptySubjectContainer.setVisibility(View.GONE);
                emptySearchContainer.setVisibility(View.GONE);
                subjectSummaryRow.setVisibility(View.VISIBLE);
                rvSubjects.setVisibility(View.VISIBLE);
                subjectAdapter.submitList(results);
            }
        });

        viewModel.getTotalSubjects().observe(getViewLifecycleOwner(), count -> {
            if (count != null) {
                tvTotalSubjects.setText(count + " môn học");
            }
        });

        viewModel.getTotalCredits().observe(getViewLifecycleOwner(), credits -> {
            if (credits != null) {
                tvTotalCredits.setText(credits + " tiết/tuần");
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null && etSearchSubject != null) {
            viewModel.loadSubjects(etSearchSubject.getText().toString());
        }
    }
}

