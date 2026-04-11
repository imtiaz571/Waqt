package com.namazwaqt.live.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME)
        val prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME)

        if (prayerName != null && prayerTime != null) {
            NotificationHelper.showPrayerNotification(context, prayerName, prayerTime)
        }
    }

    companion object {
        const val EXTRA_PRAYER_NAME = "prayer_name"
        const val EXTRA_PRAYER_TIME = "prayer_time"
    }
}
