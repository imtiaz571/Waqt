package com.namazwaqt.live;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

/**
 * NamazWaqtApp — Application class for NamazWaqt Live.
 * Handles global initialization such as notification channels.
 */
public class NamazWaqtApp extends Application {

    // Notification Channel IDs
    public static final String CHANNEL_PRAYER = "namazwaqt_prayer";
    public static final String CHANNEL_BROADCAST = "namazwaqt_broadcast";
    public static final String CHANNEL_GEOFENCE = "namazwaqt_geofence";
    public static final String CHANNEL_LOCATION = "namazwaqt_location";
    public static final String CHANNEL_DEFAULT = "namazwaqt_default";

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannels();
    }

    /**
     * Creates all notification channels required by the app.
     * Channels are required on Android 8.0 (API 26) and above.
     */
    private void createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager manager = getSystemService(NotificationManager.class);

            // Prayer Times Channel — for upcoming prayer notifications
            NotificationChannel prayerChannel = new NotificationChannel(
                    CHANNEL_PRAYER,
                    getString(R.string.notification_channel_prayer),
                    NotificationManager.IMPORTANCE_HIGH);
            prayerChannel.setDescription("Notifications for upcoming prayer times");
            prayerChannel.enableVibration(true);
            prayerChannel.setShowBadge(true);

            // Live Broadcast Channel — for mosque admin live broadcasts
            NotificationChannel broadcastChannel = new NotificationChannel(
                    CHANNEL_BROADCAST,
                    getString(R.string.notification_channel_broadcast),
                    NotificationManager.IMPORTANCE_HIGH);
            broadcastChannel.setDescription("Live broadcast updates from subscribed mosques");
            broadcastChannel.enableVibration(true);
            broadcastChannel.setShowBadge(true);

            // Geofence Channel — for nearby mosque alerts
            NotificationChannel geofenceChannel = new NotificationChannel(
                    CHANNEL_GEOFENCE,
                    getString(R.string.notification_channel_geofence),
                    NotificationManager.IMPORTANCE_DEFAULT);
            geofenceChannel.setDescription("Alerts when you are near a mosque");
            geofenceChannel.enableVibration(false);

            // Location Service Channel — for foreground service notification
            NotificationChannel locationChannel = new NotificationChannel(
                    CHANNEL_LOCATION,
                    getString(R.string.notification_channel_location),
                    NotificationManager.IMPORTANCE_LOW);
            locationChannel.setDescription("Background location tracking for mosque finder");
            locationChannel.setShowBadge(false);

            // Default Channel — fallback for FCM
            NotificationChannel defaultChannel = new NotificationChannel(
                    CHANNEL_DEFAULT,
                    "General",
                    NotificationManager.IMPORTANCE_DEFAULT);
            defaultChannel.setDescription("General notifications");

            // Register all channels
            manager.createNotificationChannel(prayerChannel);
            manager.createNotificationChannel(broadcastChannel);
            manager.createNotificationChannel(geofenceChannel);
            manager.createNotificationChannel(locationChannel);
            manager.createNotificationChannel(defaultChannel);
        }
    }
}
