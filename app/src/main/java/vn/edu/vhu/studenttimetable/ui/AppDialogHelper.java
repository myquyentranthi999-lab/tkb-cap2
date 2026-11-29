package vn.edu.vhu.studenttimetable.ui;

import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;

import com.google.android.material.button.MaterialButton;

import vn.edu.vhu.studenttimetable.R;

public class AppDialogHelper {

    public interface OnConfirmListener {
        void onConfirm();
    }

    /**
     * Hộp thoại Đăng xuất (Hình 9)
     */
    public static void showLogoutDialog(Context context, OnConfirmListener listener) {
        Dialog dialog = createBaseDialog(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_custom_alert, null, false);
        dialog.setContentView(view);

        FrameLayout flIconBg = view.findViewById(R.id.flDialogIconBg);
        ImageView ivIcon = view.findViewById(R.id.ivDialogIcon);
        TextView tvTitle = view.findViewById(R.id.tvCustomDialogTitle);
        TextView tvMessage = view.findViewById(R.id.tvCustomDialogMessage);
        MaterialButton btnCancel = view.findViewById(R.id.btnCustomDialogCancel);
        MaterialButton btnConfirm = view.findViewById(R.id.btnCustomDialogConfirm);

        flIconBg.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.pastel_blue)));
        ivIcon.setImageResource(R.drawable.ic_person);
        ImageViewCompat.setImageTintList(ivIcon, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.primary_blue)));

        tvTitle.setText(R.string.dialog_logout_title);
        tvMessage.setText(R.string.dialog_logout_msg);

        btnCancel.setText(R.string.btn_cancel);
        btnConfirm.setText(R.string.btn_logout);
        btnConfirm.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.primary_blue)));

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            if (listener != null) listener.onConfirm();
        });

        dialog.show();
    }

    /**
     * Hộp thoại Xóa toàn bộ dữ liệu (Hình 10)
     */
    public static void showClearAllDataDialog(Context context, OnConfirmListener listener) {
        Dialog dialog = createBaseDialog(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_custom_alert, null, false);
        dialog.setContentView(view);

        FrameLayout flIconBg = view.findViewById(R.id.flDialogIconBg);
        ImageView ivIcon = view.findViewById(R.id.ivDialogIcon);
        TextView tvTitle = view.findViewById(R.id.tvCustomDialogTitle);
        TextView tvMessage = view.findViewById(R.id.tvCustomDialogMessage);
        MaterialButton btnCancel = view.findViewById(R.id.btnCustomDialogCancel);
        MaterialButton btnConfirm = view.findViewById(R.id.btnCustomDialogConfirm);

        flIconBg.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.danger_red_light)));
        ivIcon.setImageResource(R.drawable.ic_delete);
        ImageViewCompat.setImageTintList(ivIcon, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.danger_red)));

        tvTitle.setText(R.string.dialog_clear_data_title);
        tvMessage.setText(R.string.dialog_clear_data_msg);

        btnCancel.setText(R.string.btn_cancel);
        btnConfirm.setText(R.string.btn_confirm);
        btnConfirm.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.danger_red)));

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            if (listener != null) listener.onConfirm();
        });

        dialog.show();
    }

    /**
     * Cảnh báo trùng lịch học (Hình 17)
     */
    public static void showScheduleConflictDialog(Context context, vn.edu.vhu.studenttimetable.model.ScheduleItem conflict, OnConfirmListener onKeepSaving) {
        vn.edu.vhu.studenttimetable.data.TimetableRepository repo = vn.edu.vhu.studenttimetable.data.TimetableRepository.getInstance();
        vn.edu.vhu.studenttimetable.model.Subject subject = repo.getSubjectById(conflict.getSubjectId());
        String subjectName = subject != null ? subject.getName() : "Môn học";
        String subjectCode = subject != null ? subject.getCode() : "";
        String msg = "Ca học này trùng thời gian với môn:\n" + subjectName + " (" + subjectCode + ")\n"
                + conflict.getStartTime() + " – " + conflict.getEndTime()
                + "\n\nBạn có chắc chắn muốn lưu ca học này không?";
        showScheduleConflictDialog(context, msg, onKeepSaving);
    }

    public static void showScheduleConflictDialog(Context context, String conflictMessage, OnConfirmListener onKeepSaving) {
        Dialog dialog = createBaseDialog(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_custom_alert, null, false);
        dialog.setContentView(view);

        FrameLayout flIconBg = view.findViewById(R.id.flDialogIconBg);
        ImageView ivIcon = view.findViewById(R.id.ivDialogIcon);
        TextView tvTitle = view.findViewById(R.id.tvCustomDialogTitle);
        TextView tvMessage = view.findViewById(R.id.tvCustomDialogMessage);
        MaterialButton btnCancel = view.findViewById(R.id.btnCustomDialogCancel);
        MaterialButton btnConfirm = view.findViewById(R.id.btnCustomDialogConfirm);

        flIconBg.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.warning_orange_light)));
        ivIcon.setImageResource(R.drawable.ic_warning);
        ImageViewCompat.setImageTintList(ivIcon, ColorStateList.valueOf(ContextCompat.getColor(context, R.color.warning_orange)));

        tvTitle.setText(R.string.dialog_conflict_title);
        tvMessage.setText(conflictMessage);

        btnCancel.setText(R.string.btn_edit_again);
        btnConfirm.setText(R.string.btn_keep_saving);
        btnConfirm.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.primary_blue)));

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            if (onKeepSaving != null) onKeepSaving.onConfirm();
        });

        dialog.show();
    }

    private static Dialog createBaseDialog(Context context) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setOnShowListener(d -> {
            if (dialog.getWindow() != null) {
                int width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.88f);
                dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        });
        return dialog;
    }
}
