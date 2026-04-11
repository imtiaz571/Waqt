package com.namazwaqt.live.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.namazwaqt.live.model.PrayerTime

class PrayerAlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleAlarms(prayerTimes: List<PrayerTime>) {
        // Clear previous alarms first
        cancelAlarms(prayerTimes)

        for (prayer in prayerTimes) {
            if (prayer.timeInMillis > System.currentTimeMillis()) {
                scheduleAlarm(prayer)
            }
        }
    }

    private fun scheduleAlarm(prayer: PrayerTime) {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, prayer.name)
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME, prayer.time)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            prayer.name.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            prayer.timeInMillis,
            pendingIntent
        )
    }

    private fun cancelAlarms(prayerTimes: List<PrayerTime>) {
        for (prayer in prayerTimes) {
            val intent = Intent(context, PrayerAlarmReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                prayer.name.hashCode(),
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
            }
        }
    }
}
