package vn.edu.vhu.studenttimetable.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.data.TimetableRepository;
import vn.edu.vhu.studenttimetable.model.ScheduleItem;
import vn.edu.vhu.studenttimetable.model.Subject;

public class ScheduleAdapter extends RecyclerView.Adapter<ScheduleAdapter.ScheduleViewHolder> {

    public interface OnScheduleClickListener {
        void onScheduleClick(ScheduleItem item);
    }

    private final List<ScheduleItem> items = new ArrayList<>();
    private final boolean showSubjectCodeBadge;
    private final boolean showStatusBadge;
    private final OnScheduleClickListener listener;

    public ScheduleAdapter(boolean showSubjectCodeBadge, boolean showStatusBadge, OnScheduleClickListener listener) {
        this.showSubjectCodeBadge = showSubjectCodeBadge;
        this.showStatusBadge = showStatusBadge;
        this.listener = listener;
    }

    public ScheduleAdapter(boolean showSubjectCodeBadge, OnScheduleClickListener listener) {
        this(showSubjectCodeBadge, false, listener);
    }

    public void submitList(List<ScheduleItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ScheduleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_schedule, parent, false);
        return new ScheduleViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ScheduleViewHolder holder, int position) {
        ScheduleItem item = items.get(position);
        Context context = holder.itemView.getContext();
        Subject subject = TimetableRepository.getInstance().getSubjectById(item.getSubjectId());

        // 1. Màu cố định theo BUỔI (Sáng / Chiều / Tối / HỌC BÙ nổi bật / ĐƯỢC NGHỈ nổi bật)
        int sessionBgColor = ContextCompat.getColor(context, item.getSessionBgColorRes());
        int sessionAccentColor = ContextCompat.getColor(context, item.getSessionAccentColorRes());
        int sessionBorderColor = ContextCompat.getColor(context, item.getSessionBorderColorRes());

        holder.cardSchedule.setCardBackgroundColor(sessionBgColor);
        holder.cardSchedule.setStrokeColor(sessionBorderColor);
        holder.cardSchedule.setStrokeWidth(dpToPx(context, item.isSpecialSession() ? 2.2f : 1.2f));
        holder.viewAccentBar.setBackgroundTintList(ColorStateList.valueOf(sessionAccentColor));
        holder.viewTimeDivider.setBackgroundColor(sessionAccentColor);

        // 2. Màu cố định riêng của MÔN HỌC (12 màu cố định)
        int subjectColorIdx = subject != null
                ? Math.abs(subject.getColorIndex()) % TimetableRepository.ACCENT_COLORS.length
                : 0;
        int subjectAccentColor = ContextCompat.getColor(context, TimetableRepository.ACCENT_COLORS[subjectColorIdx]);

        holder.tvStartTime.setText(item.getStartTime());
        holder.tvStartTime.setTextColor(item.isSpecialSession()
                ? sessionAccentColor
                : ContextCompat.getColor(context, R.color.text_primary));
        holder.tvEndTime.setText(item.getEndTime());
        holder.tvSubjectName.setText(subject != null ? subject.getName() : "Môn học");

        if (holder.ivScheduleSubjectIcon != null) {
            if (subject != null && subject.hasIcon()) {
                holder.ivScheduleSubjectIcon.setImageResource(subject.getIconDrawableRes());
                holder.ivScheduleSubjectIcon.setVisibility(View.VISIBLE);
            } else {
                holder.ivScheduleSubjectIcon.setVisibility(View.GONE);
            }
        }

        // Nhãn buổi cố định (☀️ Buổi sáng / 🌤️ Buổi chiều / 🌙 Buổi tối / 🔥 BUỔI HỌC BÙ / 🎉 ĐƯỢC NGHỈ)
        if (holder.tvSessionTypeBadge != null) {
            holder.tvSessionTypeBadge.setVisibility(View.VISIBLE);
            holder.tvSessionTypeBadge.setText(item.getSessionBadgeLabel());
            holder.tvSessionTypeBadge.setBackgroundTintList(ColorStateList.valueOf(sessionAccentColor));
        }

        // Nhãn mã môn mang MÀU CỐ ĐỊNH CỦA MÔN HỌC (hiển thị cả ở Trang chủ và Thời khóa biểu để dễ phân biệt môn)
        if (subject != null && holder.tvSubjectCodeBadge != null) {
            holder.tvSubjectCodeBadge.setVisibility(View.VISIBLE);
            holder.tvSubjectCodeBadge.setText(subject.getCode());
            holder.tvSubjectCodeBadge.setBackgroundTintList(ColorStateList.valueOf(subjectAccentColor));
        } else if (holder.tvSubjectCodeBadge != null) {
            holder.tvSubjectCodeBadge.setVisibility(View.GONE);
        }

        String roomText = item.getRoom();
        if (roomText == null || roomText.trim().isEmpty()) {
            roomText = TimetableRepository.getInstance().getStudentClassName();
        } else {
            String lower = roomText.trim().toLowerCase();
            if (!lower.startsWith("phòng") && !lower.startsWith("lớp") && !lower.startsWith("sân") && !lower.startsWith("nhà")) {
                roomText = "Phòng " + roomText.trim();
            }
        }
        holder.tvRoom.setText(roomText);

        String teacher = subject != null ? subject.getLecturer() : "";
        if (teacher == null || teacher.trim().isEmpty()) {
            holder.tvLecturer.setText("Tự học / Chưa ghi tên GV");
        } else {
            holder.tvLecturer.setText(teacher);
        }

        ImageViewCompat.setImageTintList(holder.ivRoomIcon, ColorStateList.valueOf(sessionAccentColor));
        ImageViewCompat.setImageTintList(holder.ivLecturerIcon, ColorStateList.valueOf(sessionAccentColor));

        // 3. Hộp Ghi chú nổi bật cho Buổi học bù / Buổi được nghỉ (và ghi chú dặn dò thường)
        String effectiveNote = item.getEffectiveNote();
        if (holder.cardScheduleNoteBox != null && holder.tvScheduleNote != null) {
            if (item.isMakeup()) {
                holder.cardScheduleNoteBox.setVisibility(View.VISIBLE);
                holder.cardScheduleNoteBox.setCardBackgroundColor(ContextCompat.getColor(context, R.color.session_makeup_note_bg));
                holder.cardScheduleNoteBox.setStrokeColor(ContextCompat.getColor(context, R.color.session_makeup_border));
                holder.cardScheduleNoteBox.setStrokeWidth(dpToPx(context, 1.2f));
                holder.tvScheduleNote.setText("📝 " + effectiveNote);
                holder.tvScheduleNote.setTextColor(ContextCompat.getColor(context, R.color.session_makeup_accent));
                holder.tvScheduleNote.setTypeface(null, Typeface.BOLD);
            } else if (item.isOff()) {
                holder.cardScheduleNoteBox.setVisibility(View.VISIBLE);
                holder.cardScheduleNoteBox.setCardBackgroundColor(ContextCompat.getColor(context, R.color.session_off_note_bg));
                holder.cardScheduleNoteBox.setStrokeColor(ContextCompat.getColor(context, R.color.session_off_border));
                holder.cardScheduleNoteBox.setStrokeWidth(dpToPx(context, 1.2f));
                holder.tvScheduleNote.setText("📝 " + effectiveNote);
                holder.tvScheduleNote.setTextColor(ContextCompat.getColor(context, R.color.session_off_accent));
                holder.tvScheduleNote.setTypeface(null, Typeface.BOLD);
            } else if (!effectiveNote.isEmpty()) {
                holder.cardScheduleNoteBox.setVisibility(View.VISIBLE);
                holder.cardScheduleNoteBox.setCardBackgroundColor(Color.parseColor("#B8FFFFFF"));
                holder.cardScheduleNoteBox.setStrokeColor(sessionBorderColor);
                holder.cardScheduleNoteBox.setStrokeWidth(dpToPx(context, 0.8f));
                holder.tvScheduleNote.setText("📝 " + effectiveNote);
                holder.tvScheduleNote.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
                holder.tvScheduleNote.setTypeface(null, Typeface.NORMAL);
            } else {
                holder.cardScheduleNoteBox.setVisibility(View.GONE);
            }
        }

        // 4. Nhãn trạng thái ca học ở Trang chủ
        if (showStatusBadge) {
            bindStatusBadge(holder, item, position, sessionAccentColor, context);
        } else {
            holder.tvStatusBadge.setVisibility(View.GONE);
        }

        holder.cardSchedule.setOnClickListener(v -> {
            if (listener != null) {
                listener.onScheduleClick(item);
            }
        });
    }

    private void bindStatusBadge(ScheduleViewHolder holder, ScheduleItem item, int position, int accentColor, Context context) {
        if (item.isOff()) {
            holder.tvStatusBadge.setVisibility(View.VISIBLE);
            holder.tvStatusBadge.setText("Nghỉ tiết");
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_code_pill);
            holder.tvStatusBadge.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.session_off_accent)));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.white));
            return;
        }

        Calendar now = Calendar.getInstance();
        int currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);

        int startMin = TimetableRepository.timeToMinutes(item.getStartTime());
        int endMin = TimetableRepository.timeToMinutes(item.getEndTime());

        if (currentMinutes > endMin) {
            holder.tvStatusBadge.setVisibility(View.VISIBLE);
            holder.tvStatusBadge.setText(R.string.status_done);
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_status_badge_done);
            holder.tvStatusBadge.setBackgroundTintList(null);
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.text_secondary));
        } else if (currentMinutes >= startMin && currentMinutes <= endMin) {
            holder.tvStatusBadge.setVisibility(View.VISIBLE);
            holder.tvStatusBadge.setText(R.string.status_ongoing);
            holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_code_pill);
            holder.tvStatusBadge.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.accent_green)));
            holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.white));
        } else {
            int firstUpcomingIndex = -1;
            for (int i = 0; i < items.size(); i++) {
                if (items.get(i).isOff()) continue;
                int itemStart = TimetableRepository.timeToMinutes(items.get(i).getStartTime());
                if (currentMinutes < itemStart) {
                    firstUpcomingIndex = i;
                    break;
                }
            }

            if (position == firstUpcomingIndex) {
                holder.tvStatusBadge.setVisibility(View.VISIBLE);
                holder.tvStatusBadge.setText(R.string.status_starting_soon);
                holder.tvStatusBadge.setBackgroundResource(R.drawable.bg_code_pill);
                holder.tvStatusBadge.setBackgroundTintList(ColorStateList.valueOf(accentColor));
                holder.tvStatusBadge.setTextColor(ContextCompat.getColor(context, R.color.white));
            } else {
                holder.tvStatusBadge.setVisibility(View.GONE);
            }
        }
    }

    private int dpToPx(Context context, float dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                dp,
                context.getResources().getDisplayMetrics()
        );
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ScheduleViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardSchedule;
        final View viewAccentBar;
        final View viewTimeDivider;
        final TextView tvStartTime;
        final TextView tvEndTime;
        final ImageView ivScheduleSubjectIcon;
        final TextView tvSubjectName;
        final TextView tvSessionTypeBadge;
        final TextView tvSubjectCodeBadge;
        final ImageView ivRoomIcon;
        final TextView tvRoom;
        final ImageView ivLecturerIcon;
        final TextView tvLecturer;
        final TextView tvStatusBadge;
        final MaterialCardView cardScheduleNoteBox;
        final TextView tvScheduleNote;

        ScheduleViewHolder(@NonNull View itemView) {
            super(itemView);
            cardSchedule = itemView.findViewById(R.id.cardSchedule);
            viewAccentBar = itemView.findViewById(R.id.viewAccentBar);
            viewTimeDivider = itemView.findViewById(R.id.viewTimeDivider);
            tvStartTime = itemView.findViewById(R.id.tvStartTime);
            tvEndTime = itemView.findViewById(R.id.tvEndTime);
            ivScheduleSubjectIcon = itemView.findViewById(R.id.ivScheduleSubjectIcon);
            tvSubjectName = itemView.findViewById(R.id.tvSubjectName);
            tvSessionTypeBadge = itemView.findViewById(R.id.tvSessionTypeBadge);
            tvSubjectCodeBadge = itemView.findViewById(R.id.tvSubjectCodeBadge);
            ivRoomIcon = itemView.findViewById(R.id.ivRoomIcon);
            tvRoom = itemView.findViewById(R.id.tvRoom);
            ivLecturerIcon = itemView.findViewById(R.id.ivLecturerIcon);
            tvLecturer = itemView.findViewById(R.id.tvLecturer);
            tvStatusBadge = itemView.findViewById(R.id.tvStatusBadge);
            cardScheduleNoteBox = itemView.findViewById(R.id.cardScheduleNoteBox);
            tvScheduleNote = itemView.findViewById(R.id.tvScheduleNote);
        }
    }
}
