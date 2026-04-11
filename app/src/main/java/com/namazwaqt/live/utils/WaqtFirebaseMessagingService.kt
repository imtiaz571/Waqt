package com.namazwaqt.live.utils

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class WaqtFirebaseMessagingService : FirebaseMessagingService() {

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        // Handle data payload
        if (remoteMessage.data.isNotEmpty()) {
            val type = remoteMessage.data["type"]
            if ("prayer" == type) {
                val prayerName = remoteMessage.data["prayer_name"]
                val prayerTime = remoteMessage.data["prayer_time"]
                if (prayerName != null && prayerTime != null) {
                    NotificationHelper.showPrayerNotification(this, prayerName, prayerTime)
                }
            } else if ("live" == type) {
                val mosqueName = remoteMessage.data["mosque_name"]
                if (mosqueName != null) {
                    NotificationHelper.showLiveNotification(this, mosqueName)
                }
            }
        }

        // Handle notification payload (when app is in foreground)
        remoteMessage.notification?.let {
            val title = it.title
            val body = it.body
            if (title != null && body != null) {
                NotificationHelper.showPrayerNotification(this, title, body)
            }
        }
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Store the token in Firestore or SharedPreferences if needed
    }
}
