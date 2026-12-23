package com.example.activitestunisie.util;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.example.activitestunisie.MainActivity;
import com.example.activitestunisie.R;
import com.example.activitestunisie.data.model.NotificationItem;
import com.example.activitestunisie.data.repository.AppRepository;
import com.example.activitestunisie.data.repository.ResultCallback;
import java.util.List;

public class NotificationWorker extends Worker {
    private static final String CHANNEL_ID = "activites_channel";
    private final AppRepository repository;

    public NotificationWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        repository = AppRepository.getInstance(context);
    }

    @NonNull
    @Override
    public Result doWork() {
        createNotificationChannel();

        repository.triggerRappels(new ResultCallback<Integer>() {
            @Override
            public void onSuccess(Integer data) {
                checkAndShowNotifications();
            }

            @Override
            public void onError(String errorMessage) {
                checkAndShowNotifications();
            }
        });

        return Result.success();
    }

    private void checkAndShowNotifications() {
        repository.getNotifications(new ResultCallback<List<NotificationItem>>() {
            @Override
            public void onSuccess(List<NotificationItem> list) {
                for (NotificationItem item : list) {
                    if (!item.isLue()) {
                        showSystemNotification(item);
                    }
                }
            }

            @Override
            public void onError(String errorMessage) {}
        });
    }

    private void showSystemNotification(NotificationItem item) {
        Context context = getApplicationContext();
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        Intent intent = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(context, item.getId(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notifications)
                .setContentTitle("Activités Tunisie")
                .setContentText(item.getMessage())
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        if (manager != null) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                manager.notify(item.getId(), builder.build());
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Rappels Activités",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Notifications et rappels pour les activités en Tunisie");
            NotificationManager manager = getApplicationContext().getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }
}
