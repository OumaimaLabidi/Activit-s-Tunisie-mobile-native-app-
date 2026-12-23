package com.example.activitestunisie.ui.notifications;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.NotificationItem;
import com.example.activitestunisie.databinding.ItemNotificationBinding;
import com.example.activitestunisie.util.FormatUtils;
import java.util.ArrayList;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.ViewHolder> {
    private final Context context;
    private final List<NotificationItem> notifications = new ArrayList<>();
    private final OnNotificationClickListener listener;

    public interface OnNotificationClickListener {
        void onNotificationClick(NotificationItem notification);
    }

    public NotificationAdapter(Context context, OnNotificationClickListener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setNotifications(List<NotificationItem> list) {
        this.notifications.clear();
        if (list != null) {
            this.notifications.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNotificationBinding binding = ItemNotificationBinding.inflate(LayoutInflater.from(context), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        NotificationItem n = notifications.get(position);

        holder.binding.tvNotifMessage.setText(n.getMessage());
        holder.binding.tvNotifDate.setText(FormatUtils.formatDateDisplay(n.getCreatedAt()));

        // Unread Dot
        holder.binding.vUnreadDot.setVisibility(n.isLue() ? View.GONE : View.VISIBLE);

        // Icon based on notification type
        String type = n.getType() != null ? n.getType() : "";
        if (type.contains("confirmation") || type.contains("nouvelle")) {
            holder.binding.ivNotifIcon.setImageResource(R.drawable.ic_check);
        } else if (type.contains("annulation")) {
            holder.binding.ivNotifIcon.setImageResource(R.drawable.ic_favorite_border);
        } else if (type.contains("rappel")) {
            holder.binding.ivNotifIcon.setImageResource(R.drawable.ic_clock);
        } else {
            holder.binding.ivNotifIcon.setImageResource(R.drawable.ic_notifications);
        }

        holder.binding.getRoot().setOnClickListener(v -> {
            if (listener != null) listener.onNotificationClick(n);
        });
    }

    @Override
    public int getItemCount() {
        return notifications.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ItemNotificationBinding binding;
        ViewHolder(ItemNotificationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
