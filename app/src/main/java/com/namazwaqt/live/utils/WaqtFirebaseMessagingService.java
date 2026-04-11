package com.namazwaqt.live.utils;

import android.util.Log;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class WaqtFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "WaqtFCM";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "FCM Token refreshed: " + token);
        // Token can be sent to your server for push notification targeting
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        if (remoteMessage.getData().size() > 0) {
            String type = remoteMessage.getData().get("type");

            if ("prayer".equals(type)) {
                String prayerName = remoteMessage.getData().get("prayer_name");
                String prayerTime = remoteMessage.getData().get("prayer_time");
                if (prayerName != null && prayerTime != null) {
                    NotificationHelper.showPrayerNotification(this, prayerName, prayerTime);
                }
            } else if ("live".equals(type)) {
                String mosqueName = remoteMessage.getData().get("mosque_name");
                if (mosqueName != null) {
                    NotificationHelper.showLiveNotification(this, mosqueName);
                }
            }
        }

        // Handle notification payload (when app is in foreground)
        if (remoteMessage.getNotification() != null) {
            String title = remoteMessage.getNotification().getTitle();
            String body = remoteMessage.getNotification().getBody();
            if (title != null && body != null) {
                NotificationHelper.showPrayerNotification(this, title, body);
            }
        }
    }
}
