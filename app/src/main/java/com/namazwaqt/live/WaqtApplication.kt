package com.namazwaqt.live

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class WaqtApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val prayerChannel = NotificationChannel(
                CHANNEL_PRAYER,
                getString(R.string.notification_channel_prayer),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notification_channel_prayer_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
            }

            val liveChannel = NotificationChannel(
                CHANNEL_LIVE,
                getString(R.string.notification_channel_live),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notification_channel_live_desc)
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(prayerChannel)
            manager?.createNotificationChannel(liveChannel)
        }
    }

    companion object {
        const val CHANNEL_PRAYER = "prayer_channel"
        const val CHANNEL_LIVE = "live_channel"
    }
}
