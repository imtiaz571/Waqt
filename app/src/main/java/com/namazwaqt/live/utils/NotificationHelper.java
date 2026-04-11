package com.namazwaqt.live.utils;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import androidx.core.app.NotificationCompat;

import com.namazwaqt.live.MainActivity;
import com.namazwaqt.live.R;

public class NotificationHelper {

    public static void showPrayerNotification(Context context, String prayerName, String prayerTime) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, Constants.CHANNEL_PRAYER)
                .setSmallIcon(R.drawable.ic_crescent_logo)
                .setContentTitle("🕌 " + prayerName + " Prayer Time")
                .setContentText("It's time for " + prayerName + " prayer (" + prayerTime + ")")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setVibrate(new long[]{0, 500, 200, 500})
                .setColor(context.getResources().getColor(R.color.gold, null));

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(Constants.NOTIFICATION_ID_PRAYER + prayerName.hashCode(), builder.build());
        }
    }

    public static void showLiveNotification(Context context, String mosqueName) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);

        PendingIntent pendingIntent = PendingIntent.getActivity(context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, Constants.CHANNEL_LIVE)
                .setSmallIcon(R.drawable.ic_live)
                .setContentTitle("🔴 Live Broadcast")
                .setContentText(mosqueName + " is now broadcasting live")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setColor(context.getResources().getColor(R.color.live_red, null));

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(Constants.NOTIFICATION_ID_LIVE, builder.build());
        }
    }
}
