package vn.edu.vhu.studenttimetable.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.Subject;

public class SubjectAdapter extends RecyclerView.Adapter<SubjectAdapter.SubjectViewHolder> {

    public interface OnSubjectActionListener {
        void onEditSubject(Subject subject);
        void onDeleteSubject(Subject subject);
    }

    private final List<Subject> subjects = new ArrayList<>();
    private final OnSubjectActionListener listener;

    public SubjectAdapter(OnSubjectActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Subject> newList) {
        subjects.clear();
        if (newList != null) {
            subjects.addAll(newList);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SubjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_subject, parent, false);
        return new SubjectViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull SubjectViewHolder holder, int position) {
        Subject subject = subjects.get(position);
        Context context = holder.itemView.getContext();

        int colorIdx = Math.abs(subject.getColorIndex()) % TimetableRepository.PASTEL_BG_COLORS.length;
        int pastelColor = ContextCompat.getColor(context, TimetableRepository.PASTEL_BG_COLORS[colorIdx]);
        int accentColor = ContextCompat.getColor(context, TimetableRepository.ACCENT_COLORS[colorIdx]);

        holder.flSubjectIconBox.setBackgroundTintList(ColorStateList.valueOf(pastelColor));

        if (subject.hasIcon()) {
            holder.ivSubjectIcon.setVisibility(View.VISIBLE);
            holder.ivSubjectIcon.setImageResource(subject.getIconDrawableRes());
            holder.tvSubjectInitials.setVisibility(View.GONE);
        } else {
            holder.ivSubjectIcon.setVisibility(View.GONE);
            holder.tvSubjectInitials.setVisibility(View.VISIBLE);
            holder.tvSubjectInitials.setText(subject.getInitials());
            holder.tvSubjectInitials.setTextColor(accentColor);
        }

        holder.tvItemSubjectName.setText(subject.getName());
        holder.tvItemSubjectCode.setText(subject.getCode());
        holder.tvItemSubjectCode.setBackgroundTintList(ColorStateList.valueOf(pastelColor));
        holder.tvItemSubjectCode.setTextColor(accentColor);

        holder.tvItemCredits.setText(subject.getCredits() + " tiết/tuần");
        String teacher = subject.getLecturer();
        if (teacher == null || teacher.trim().isEmpty()) {
            holder.tvItemLecturer.setText("Chưa ghi tên Thầy/Cô");
            holder.tvItemLecturer.setTextColor(ContextCompat.getColor(context, R.color.text_hint));
        } else {
            holder.tvItemLecturer.setText(teacher);
            holder.tvItemLecturer.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        }

        holder.btnEditSubject.setOnClickListener(v -> {
            if (listener != null) {
                listener.onEditSubject(subject);
            }
        });

        holder.btnDeleteSubject.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDeleteSubject(subject);
            }
        });
    }

    @Override
    public int getItemCount() {
        return subjects.size();
    }

    static class SubjectViewHolder extends RecyclerView.ViewHolder {
        final FrameLayout flSubjectIconBox;
        final ImageView ivSubjectIcon;
        final TextView tvSubjectInitials;
        final TextView tvItemSubjectName;
        final TextView tvItemSubjectCode;
        final TextView tvItemCredits;
        final TextView tvItemLecturer;
        final ImageButton btnEditSubject;
        final ImageButton btnDeleteSubject;

        SubjectViewHolder(@NonNull View itemView) {
            super(itemView);
            flSubjectIconBox = itemView.findViewById(R.id.flSubjectIconBox);
            ivSubjectIcon = itemView.findViewById(R.id.ivSubjectIcon);
            tvSubjectInitials = itemView.findViewById(R.id.tvSubjectInitials);
            tvItemSubjectName = itemView.findViewById(R.id.tvItemSubjectName);
            tvItemSubjectCode = itemView.findViewById(R.id.tvItemSubjectCode);
            tvItemCredits = itemView.findViewById(R.id.tvItemCredits);
            tvItemLecturer = itemView.findViewById(R.id.tvItemLecturer);
            btnEditSubject = itemView.findViewById(R.id.btnEditSubject);
            btnDeleteSubject = itemView.findViewById(R.id.btnDeleteSubject);
        }
    }
}
