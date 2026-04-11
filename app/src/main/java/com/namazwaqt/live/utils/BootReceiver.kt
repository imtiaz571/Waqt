package com.namazwaqt.live.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d("BootReceiver", "Device rebooted, rescheduling alarms...")
            // Prayer alarms should be re-scheduled here
            // This would use the LocationHelper to get coordinates
            // and PrayerTimesRepository to recalculate times
            // For now, alarms will be re-set when the app is opened
        }
    }
}
