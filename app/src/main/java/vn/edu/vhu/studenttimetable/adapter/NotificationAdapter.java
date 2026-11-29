package vn.edu.vhu.studenttimetable.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

import vn.edu.vhu.studenttimetable.R;
import vn.edu.vhu.studenttimetable.model.NotificationItem;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder> {

    public interface OnNotificationClickListener {
        void onNotificationClick(NotificationItem item);
    }

    private final List<NotificationItem> items = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public NotificationAdapter(OnNotificationClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<NotificationItem> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NotificationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new NotificationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotificationViewHolder holder, int position) {
        NotificationItem item = items.get(position);
        Context context = holder.itemView.getContext();

        holder.tvNotifTitle.setText(item.getTitle());
        holder.tvNotifMessage.setText(item.getMessage());
        holder.tvNotifTime.setText(item.getTimeAgo());
        holder.viewUnreadDot.setVisibility(item.isUnread() ? View.VISIBLE : View.INVISIBLE);

        int bgRes;
        int iconRes;
        int tintRes;

        if (item.getType() == NotificationItem.TYPE_REMINDER_TOMORROW) {
            bgRes = R.color.pastel_green;
            iconRes = R.drawable.ic_calendar;
            tintRes = R.color.accent_green;
        } else if (item.getType() == NotificationItem.TYPE_SAVED) {
            bgRes = R.color.pastel_orange;
            iconRes = R.drawable.ic_check;
            tintRes = R.color.accent_orange;
        } else {
            bgRes = R.color.pastel_blue;
            iconRes = R.drawable.ic_clock;
            tintRes = R.color.accent_blue;
        }

        holder.flNotifIconBg.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(context, bgRes))
        );
        holder.ivNotifIcon.setImageResource(iconRes);
        ImageViewCompat.setImageTintList(
                holder.ivNotifIcon,
                ColorStateList.valueOf(ContextCompat.getColor(context, tintRes))
        );

        holder.cardNotification.setOnClickListener(v -> {
            if (listener != null) {
                listener.onNotificationClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class NotificationViewHolder extends RecyclerView.ViewHolder {
        final MaterialCardView cardNotification;
        final FrameLayout flNotifIconBg;
        final ImageView ivNotifIcon;
        final View viewUnreadDot;
        final TextView tvNotifTitle;
        final TextView tvNotifMessage;
        final TextView tvNotifTime;

        NotificationViewHolder(@NonNull View itemView) {
            super(itemView);
            cardNotification = itemView.findViewById(R.id.cardNotification);
            flNotifIconBg = itemView.findViewById(R.id.flNotifIconBg);
            ivNotifIcon = itemView.findViewById(R.id.ivNotifIcon);
            viewUnreadDot = itemView.findViewById(R.id.viewUnreadDot);
            tvNotifTitle = itemView.findViewById(R.id.tvNotifTitle);
            tvNotifMessage = itemView.findViewById(R.id.tvNotifMessage);
            tvNotifTime = itemView.findViewById(R.id.tvNotifTime);
        }
    }
}

