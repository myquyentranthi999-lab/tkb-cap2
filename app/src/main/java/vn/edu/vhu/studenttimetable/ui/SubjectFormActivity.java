package vn.edu.vhu.studenttimetable.ui;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.data.THCSPresets;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.Subject;
import vn.edu.vhu.studenttimetable.viewmodel.SubjectFormViewModel;

public class SubjectFormActivity extends AppCompatActivity {

    public static final String EXTRA_SUBJECT_ID = "extra_subject_id";

    private SubjectFormViewModel viewModel;
    private String subjectId;

    private LinearLayout quickSubjectFormRow;
    private EditText etSubjectName;
    private TextView tvSubjectNameError;
    private EditText etSubjectCode;
    private TextView tvSubjectCodeError;
    private EditText etCredits;
    private TextView tvCreditsError;
    private EditText etLecturerName;
    private TextView tvLecturerError;

    private MaterialCardView cardFixedSubjectColor;
    private View viewFixedColorSwatch;
    private TextView tvFixedColorName;

    private IconPickerHelper iconPickerHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_subject_form);

        View statusBarScrim = findViewById(R.id.statusBarScrim);
        View bottomBar = findViewById(R.id.bottomSubjectActionBar);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.subjectFormRoot), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            statusBarScrim.getLayoutParams().height = systemBars.top;
            statusBarScrim.requestLayout();
            bottomBar.setPadding(0, 0, 0, systemBars.bottom);
            return insets;
        });

        subjectId = getIntent().getStringExtra(EXTRA_SUBJECT_ID);

        ImageButton btnBackSubject = findViewById(R.id.btnBackSubject);
        TextView tvSubjectFormTitle = findViewById(R.id.tvSubjectFormTitle);
        quickSubjectFormRow = findViewById(R.id.quickSubjectFormRow);
        etSubjectName = findViewById(R.id.etSubjectName);
        tvSubjectNameError = findViewById(R.id.tvSubjectNameError);
        etSubjectCode = findViewById(R.id.etSubjectCode);
        tvSubjectCodeError = findViewById(R.id.tvSubjectCodeError);
        etCredits = findViewById(R.id.etCredits);
        tvCreditsError = findViewById(R.id.tvCreditsError);
        etLecturerName = findViewById(R.id.etLecturerName);
        tvLecturerError = findViewById(R.id.tvLecturerError);
        MaterialButton btnCancelSubject = findViewById(R.id.btnCancelSubject);
        MaterialButton btnSaveSubject = findViewById(R.id.btnSaveSubject);

        cardFixedSubjectColor = findViewById(R.id.cardFixedSubjectColor);
        viewFixedColorSwatch = findViewById(R.id.viewFixedColorSwatch);
        tvFixedColorName = findViewById(R.id.tvFixedColorName);

        LinearLayout iconPickerContainer = findViewById(R.id.iconPickerContainer);
        iconPickerHelper = new IconPickerHelper(this, iconPickerContainer, code -> viewModel.setIconCode(code));

        btnBackSubject.setOnClickListener(v -> finish());
        btnCancelSubject.setOnClickListener(v -> finish());

        viewModel = new ViewModelProvider(this).get(SubjectFormViewModel.class);

        buildTHCSPresetChips();

        if (subjectId != null) {
            tvSubjectFormTitle.setText(R.string.edit_subject_title);
            viewModel.loadSubject(subjectId);
        } else {
            tvSubjectFormTitle.setText(R.string.add_subject_title);
            etCredits.setText("2");
            updateFixedColorPreview(0);
        }

        viewModel.getSubject().observe(this, subject -> {
            if (subject != null) {
                etSubjectName.setText(subject.getName());
                etSubjectCode.setText(subject.getCode());
                etCredits.setText(String.valueOf(subject.getCredits()));
                etLecturerName.setText(subject.getLecturer());
                int fixedIdx = THCSPresets.resolveFixedColorIndex(subject.getName());
                viewModel.setColorIndex(fixedIdx);
            }
        });

        viewModel.getSelectedColorIndex().observe(this, this::updateFixedColorPreview);
        viewModel.getSelectedIconCode().observe(this, code -> {
            if (iconPickerHelper != null) {
                iconPickerHelper.setSelectedIconCode(code);
            }
        });

        viewModel.getNameError().observe(this, error -> {
            if (error != null) {
                tvSubjectNameError.setText(error);
                tvSubjectNameError.setVisibility(View.VISIBLE);
                etSubjectName.setBackgroundResource(R.drawable.bg_input_field_error);
            } else {
                tvSubjectNameError.setVisibility(View.GONE);
                etSubjectName.setBackgroundResource(R.drawable.bg_input_field);
            }
        });

        viewModel.getCodeError().observe(this, error -> {
            if (error != null) {
                tvSubjectCodeError.setText(error);
                tvSubjectCodeError.setVisibility(View.VISIBLE);
                etSubjectCode.setBackgroundResource(R.drawable.bg_input_field_error);
            } else {
                tvSubjectCodeError.setVisibility(View.GONE);
                etSubjectCode.setBackgroundResource(R.drawable.bg_input_field);
            }
        });

        viewModel.getCreditsError().observe(this, error -> {
            if (error != null) {
                tvCreditsError.setText(error);
                tvCreditsError.setVisibility(View.VISIBLE);
                etCredits.setBackgroundResource(R.drawable.bg_input_field_error);
            } else {
                tvCreditsError.setVisibility(View.GONE);
                etCredits.setBackgroundResource(R.drawable.bg_input_field);
            }
        });

        viewModel.getLecturerError().observe(this, error -> {
            if (error != null) {
                tvLecturerError.setText(error);
                tvLecturerError.setVisibility(View.VISIBLE);
                etLecturerName.setBackgroundResource(R.drawable.bg_input_field_error);
            } else {
                tvLecturerError.setVisibility(View.GONE);
                etLecturerName.setBackgroundResource(R.drawable.bg_input_field);
            }
        });

        viewModel.getSaveSuccess().observe(this, success -> {
            if (Boolean.TRUE.equals(success)) {
                finish();
            }
        });

        setupInputClearErrors();

        btnSaveSubject.setOnClickListener(v -> {
            String name = etSubjectName.getText().toString();
            String code = etSubjectCode.getText().toString();
            String creditsStr = etCredits.getText().toString();
            String lecturer = etLecturerName.getText().toString();
            viewModel.saveSubject(subjectId, name, code, creditsStr, lecturer);
        });
    }

    private void buildTHCSPresetChips() {
        if (quickSubjectFormRow == null) return;
        quickSubjectFormRow.removeAllViews();

        for (final THCSPresets.SubjectPreset p : THCSPresets.SUBJECTS) {
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setBackgroundResource(R.drawable.bg_chip_unselected);
            chip.setPadding(dpToPx(11), dpToPx(7), dpToPx(12), dpToPx(7));
            chip.setClickable(true);
            chip.setFocusable(true);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd(dpToPx(8));
            chip.setLayoutParams(lp);

            ImageView iv = new ImageView(this);
            LinearLayout.LayoutParams ivLp = new LinearLayout.LayoutParams(dpToPx(18), dpToPx(18));
            ivLp.setMarginEnd(dpToPx(6));
            iv.setLayoutParams(ivLp);
            iv.setImageResource(Subject.getIconDrawableRes(p.iconCode));
            chip.addView(iv);

            TextView tv = new TextView(this);
            tv.setText(p.name);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            tv.setTypeface(null, Typeface.BOLD);
            tv.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            chip.addView(tv);

            chip.setOnClickListener(v -> {
                etSubjectName.setText(p.name);
                etSubjectCode.setText(p.code);
                etCredits.setText(String.valueOf(p.periodsPerWeek));
                viewModel.setColorIndex(p.fixedColorIndex);
                viewModel.setIconCode(p.iconCode);
            });

            quickSubjectFormRow.addView(chip);
        }
    }

    private void updateFixedColorPreview(int colorIndex) {
        if (cardFixedSubjectColor == null) return;
        int safeIdx = Math.abs(colorIndex) % TimetableRepository.PASTEL_BG_COLORS.length;
        int pastelColor = ContextCompat.getColor(this, TimetableRepository.PASTEL_BG_COLORS[safeIdx]);
        int accentColor = ContextCompat.getColor(this, TimetableRepository.ACCENT_COLORS[safeIdx]);
        String colorName = THCSPresets.FIXED_COLOR_NAMES[safeIdx % THCSPresets.FIXED_COLOR_NAMES.length];

        cardFixedSubjectColor.setCardBackgroundColor(pastelColor);
        cardFixedSubjectColor.setStrokeColor(accentColor);
        viewFixedColorSwatch.setBackgroundTintList(ColorStateList.valueOf(accentColor));
        tvFixedColorName.setTextColor(accentColor);
        tvFixedColorName.setText("Màu cố định: " + colorName);
    }

    private void setupInputClearErrors() {
        etSubjectName.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tvSubjectNameError.setVisibility(View.GONE);
                etSubjectName.setBackgroundResource(R.drawable.bg_input_field);
                int fixedIdx = THCSPresets.resolveFixedColorIndex(s != null ? s.toString() : "");
                viewModel.setColorIndex(fixedIdx);
            }
        });

        etSubjectCode.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tvSubjectCodeError.setVisibility(View.GONE);
                etSubjectCode.setBackgroundResource(R.drawable.bg_input_field);
            }
        });

        etCredits.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tvCreditsError.setVisibility(View.GONE);
                etCredits.setBackgroundResource(R.drawable.bg_input_field);
            }
        });

        etLecturerName.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                tvLecturerError.setVisibility(View.GONE);
                etLecturerName.setBackgroundResource(R.drawable.bg_input_field);
            }
        });
    }

    private int dpToPx(float dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                getResources().getDisplayMetrics()
        );
    }

    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override
        public void afterTextChanged(Editable s) {}
    }
}
