package vn.edu.vhu.studenttimetable.ui;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;

import vn.edu.vhu.studenttimetable.R;

public class DeleteConfirmDialog {

    public interface OnConfirmListener {
        void onConfirm();
    }

    public static void show(Context context, String message, OnConfirmListener listener) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_confirm_delete, null, false);
        dialog.setContentView(view);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setOnShowListener(d -> {
            if (dialog.getWindow() != null) {
                int width = (int) (context.getResources().getDisplayMetrics().widthPixels * 0.88f);
                dialog.getWindow().setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        });

        TextView tvMessage = view.findViewById(R.id.tvDialogMessage);
        MaterialButton btnCancel = view.findViewById(R.id.btnDialogCancel);
        MaterialButton btnConfirm = view.findViewById(R.id.btnDialogConfirm);

        tvMessage.setText(message);

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            dialog.dismiss();
            if (listener != null) {
                listener.onConfirm();
            }
        });

        dialog.show();
    }
}

