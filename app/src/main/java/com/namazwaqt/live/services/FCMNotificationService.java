package com.namazwaqt.live.services;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import com.namazwaqt.live.NamazWaqtApp;
import com.namazwaqt.live.R;
import com.namazwaqt.live.activities.MosqueDetailActivity;

import java.util.Map;

/**
 * FCMNotificationService — Handles Firebase Cloud Messaging notifications.
 * 
 * Notification types:
 * 1. PRAYER_APPROACHING — 15 min before each prayer
 * 2. LIVE_BROADCAST — when a mosque admin goes live
 * 3. NEARBY_MOSQUE — when user enters a mosque geofence
 * 
 * Each notification deep links to MosqueDetailActivity.
 */
public class FCMNotificationService extends FirebaseMessagingService {

    private static final String TAG = "FCMService";

    // Notification types
    public static final String TYPE_PRAYER_APPROACHING = "PRAYER_APPROACHING";
    public static final String TYPE_LIVE_BROADCAST = "LIVE_BROADCAST";
    public static final String TYPE_NEARBY_MOSQUE = "NEARBY_MOSQUE";

    // Data keys
    private static final String KEY_TYPE = "type";
    private static final String KEY_MOSQUE_ID = "mosqueId";
    private static final String KEY_MOSQUE_NAME = "mosqueName";
    private static final String KEY_PRAYER = "prayer";
    private static final String KEY_TIME = "time";
    private static final String KEY_MESSAGE = "message";
    private static final String KEY_TITLE = "title";
    private static final String KEY_BODY = "body";

    // Notification IDs
    private static int notificationId = 2000;

    // ==================== FCM Callbacks ====================

    /**
     * Called when a new FCM token is generated.
     * Save the token to Firestore for the current user.
     */
    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "New FCM token: " + token);
        // Token should be saved to Firestore under the user's document
        // This allows the server to target specific users for notifications
        saveTokenToServer(token);
    }

    /**
     * Called when an FCM message is received.
     * Handles both notification and data messages.
     */
    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        Log.d(TAG, "FCM message from: " + remoteMessage.getFrom());

        // Check for data payload (preferred for custom handling)
        if (remoteMessage.getData().size() > 0) {
            Log.d(TAG, "Data payload: " + remoteMessage.getData());
            handleDataMessage(remoteMessage.getData());
        }

        // Check for notification payload (auto-displayed when app is in background)
        if (remoteMessage.getNotification() != null) {
            Log.d(TAG, "Notification: " + remoteMessage.getNotification().getBody());
            String title = remoteMessage.getNotification().getTitle();
            String body = remoteMessage.getNotification().getBody();
            showSimpleNotification(title, body, NamazWaqtApp.CHANNEL_DEFAULT);
        }
    }

    // ==================== Message Handling ====================

    /**
     * Handles FCM data messages based on the notification type.
     * Routes to the appropriate notification builder.
     */
    private void handleDataMessage(Map<String, String> data) {
        String type = data.get(KEY_TYPE);
        if (type == null) {
            // Fallback: show generic notification
            showSimpleNotification(
                    data.get(KEY_TITLE),
                    data.get(KEY_BODY),
                    NamazWaqtApp.CHANNEL_DEFAULT);
            return;
        }

        switch (type) {
            case TYPE_PRAYER_APPROACHING:
                showPrayerApproachingNotification(data);
                break;
            case TYPE_LIVE_BROADCAST:
                showLiveBroadcastNotification(data);
                break;
            case TYPE_NEARBY_MOSQUE:
                showNearbyMosqueNotification(data);
                break;
            default:
                showSimpleNotification(
                        data.get(KEY_TITLE),
                        data.get(KEY_BODY),
                        NamazWaqtApp.CHANNEL_DEFAULT);
                break;
        }
    }

    /**
     * Shows a "Prayer time approaching" notification.
     * Example: "Asr at 3:45 PM — Masjid Al-Huda"
     */
    private void showPrayerApproachingNotification(Map<String, String> data) {
        String mosqueName = data.get(KEY_MOSQUE_NAME);
        String prayer = data.get(KEY_PRAYER);
        String time = data.get(KEY_TIME);
        String mosqueId = data.get(KEY_MOSQUE_ID);

        String title = prayer != null ? prayer + " Time Approaching" : "Prayer Time";
        String body = String.format("%s at %s — %s",
                prayer != null ? prayer : "Prayer",
                time != null ? time : "",
                mosqueName != null ? mosqueName : "");

        Intent intent = createMosqueDetailIntent(mosqueId);

        showNotification(title, body, NamazWaqtApp.CHANNEL_PRAYER, intent, true);
    }

    /**
     * Shows a "Live broadcast" notification.
     * Example: "🔴 Masjid Al-Huda: Asr delayed to 4:15 PM"
     */
    private void showLiveBroadcastNotification(Map<String, String> data) {
        String mosqueName = data.get(KEY_MOSQUE_NAME);
        String message = data.get(KEY_MESSAGE);
        String mosqueId = data.get(KEY_MOSQUE_ID);

        String title = "🔴 Live Update — " + (mosqueName != null ? mosqueName : "Mosque");
        String body = message != null ? message : "New live broadcast from " + mosqueName;

        Intent intent = createMosqueDetailIntent(mosqueId);

        showNotification(title, body, NamazWaqtApp.CHANNEL_BROADCAST, intent, true);
    }

    /**
     * Shows a "Nearby mosque" notification.
     * Example: "You are near Masjid Al-Huda. Asr in 18 min"
     */
    private void showNearbyMosqueNotification(Map<String, String> data) {
        String mosqueName = data.get(KEY_MOSQUE_NAME);
        String prayer = data.get(KEY_PRAYER);
        String time = data.get(KEY_TIME);
        String mosqueId = data.get(KEY_MOSQUE_ID);

        String title = "Mosque Nearby";
        String body = String.format("You are near %s. %s in %s",
                mosqueName != null ? mosqueName : "a mosque",
                prayer != null ? prayer : "Prayer",
                time != null ? time : "");

        Intent intent = createMosqueDetailIntent(mosqueId);

        showNotification(title, body, NamazWaqtApp.CHANNEL_GEOFENCE, intent, false);
    }

    // ==================== Notification Builders ====================

    /**
     * Builds and shows a notification with full options.
     */
    private void showNotification(String title, String body, String channelId,
            Intent intent, boolean withSound) {
        PendingIntent pendingIntent = null;
        if (intent != null) {
            pendingIntent = PendingIntent.getActivity(
                    this, notificationId, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_mosque)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body));

        if (pendingIntent != null) {
            builder.setContentIntent(pendingIntent);
        }

        if (withSound) {
            Uri soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            builder.setSound(soundUri);
            builder.setVibrate(new long[] { 0, 300, 200, 300 });
        }

        // Color the notification with the primary color
        builder.setColor(getResources().getColor(R.color.primary, null));

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (notificationManager != null) {
            notificationManager.notify(notificationId++, builder.build());
        }
    }

    /**
     * Shows a simple notification with just title and body.
     */
    private void showSimpleNotification(String title, String body, String channelId) {
        showNotification(
                title != null ? title : getString(R.string.app_name),
                body != null ? body : "",
                channelId,
                null,
                true);
    }

    // ==================== Helper Methods ====================

    /**
     * Creates an intent to open MosqueDetailActivity for a specific mosque.
     */
    private Intent createMosqueDetailIntent(String mosqueId) {
        Intent intent = new Intent(this, MosqueDetailActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        if (mosqueId != null) {
            intent.putExtra("mosqueId", mosqueId);
        }
        return intent;
    }

    /**
     * Saves the FCM token to the server (Firestore) for the current user.
     * This allows sending targeted notifications to specific devices.
     */
    private void saveTokenToServer(String token) {
        // In a production app, save this to Firestore under:
        // users/{uid}/fcmToken
        Log.d(TAG, "TODO: Save FCM token to Firestore: " + token);
    }

    // ==================== Static Helper for Sending Local Notifications
    // ====================

    /**
     * Static helper to show a geofence notification from a BroadcastReceiver
     * context.
     */
    public static void showGeofenceNotification(Context context, String mosqueName,
            String mosqueId, String prayer, String countdown) {
        String title = "Mosque Nearby";
        String body = String.format("You are near %s. %s in %s", mosqueName, prayer, countdown);

        Intent intent = new Intent(context, MosqueDetailActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.putExtra("mosqueId", mosqueId);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, notificationId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(
                context, NamazWaqtApp.CHANNEL_GEOFENCE)
                .setSmallIcon(R.drawable.ic_mosque)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setColor(context.getResources().getColor(R.color.primary, null));

        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(notificationId++, builder.build());
        }
    }
}
