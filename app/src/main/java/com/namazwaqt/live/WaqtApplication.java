package com.namazwaqt.live;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

public class WaqtApplication extends Application {

    public static final String CHANNEL_PRAYER = "prayer_channel";
    public static final String CHANNEL_LIVE = "live_channel";

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannels();
    }

    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel prayerChannel = new NotificationChannel(
                    CHANNEL_PRAYER,
                    getString(R.string.notification_channel_prayer),
                    NotificationManager.IMPORTANCE_HIGH);
            prayerChannel.setDescription(getString(R.string.notification_channel_prayer_desc));
            prayerChannel.enableVibration(true);
            prayerChannel.setVibrationPattern(new long[]{0, 500, 200, 500});

            NotificationChannel liveChannel = new NotificationChannel(
                    CHANNEL_LIVE,
                    getString(R.string.notification_channel_live),
                    NotificationManager.IMPORTANCE_DEFAULT);
            liveChannel.setDescription(getString(R.string.notification_channel_live_desc));

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(prayerChannel);
                manager.createNotificationChannel(liveChannel);
            }
        }
    }
}
