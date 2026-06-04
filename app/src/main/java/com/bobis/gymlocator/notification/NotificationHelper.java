package com.bobis.gymlocator.notification;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.bobis.gymlocator.R;
import com.bobis.gymlocator.ui.splash.SplashActivity;

public final class NotificationHelper {

    public static final String CHANNEL_GENERAL = "gymlocator_general";

    private static volatile boolean channelCreated = false;

    public static void ensureChannel(@NonNull Context ctx) {
        if (channelCreated) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = ctx.getSystemService(NotificationManager.class);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_GENERAL,
                    "Gym updates",
                    NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("New gyms, promos, and fee changes");
            nm.createNotificationChannel(ch);
        }
        channelCreated = true;
    }

    public static void show(@NonNull Context ctx,
                            int id,
                            @NonNull String title,
                            @NonNull String body) {
        ensureChannel(ctx);
        Intent openApp = new Intent(ctx, SplashActivity.class);
        openApp.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pi = PendingIntent.getActivity(ctx, id, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder b = new NotificationCompat.Builder(ctx, CHANNEL_GENERAL)
                .setSmallIcon(R.drawable.ic_dumbbell_lightblue)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pi);

        NotificationManager nm = ctx.getSystemService(NotificationManager.class);
        if (nm != null) {
            try {
                nm.notify(id, b.build());
            } catch (SecurityException ignored) {
            }
        }
    }

    private NotificationHelper() {}
}
