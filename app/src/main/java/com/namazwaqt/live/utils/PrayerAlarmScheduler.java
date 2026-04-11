package com.namazwaqt.live.utils;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.namazwaqt.live.model.PrayerTime;

import java.util.List;

/**
 * Schedules exact alarms for each prayer time to trigger notifications.
 */
public class PrayerAlarmScheduler {

    public static void schedulePrayerAlarms(Context context, List<PrayerTime> prayerTimes) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        for (int i = 0; i < prayerTimes.size(); i++) {
            PrayerTime pt = prayerTimes.get(i);

            // Skip Sunrise (not a prayer)
            if ("Sunrise".equals(pt.getName())) continue;

            // Don't schedule if time has passed
            if (pt.getTimeInMillis() < System.currentTimeMillis()) continue;

            Intent intent = new Intent(context, PrayerAlarmReceiver.class);
            intent.putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_NAME, pt.getName());
            intent.putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_TIME, pt.getTime());

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    i + 1000, // Unique request code
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                                AlarmManager.RTC_WAKEUP,
                                pt.getTimeInMillis(),
                                pendingIntent);
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            pt.getTimeInMillis(),
                            pendingIntent);
                }
            } catch (SecurityException e) {
                // Exact alarm permission not granted on Android 12+
                // Fall back to inexact alarm
                alarmManager.set(AlarmManager.RTC_WAKEUP, pt.getTimeInMillis(), pendingIntent);
            }
        }
    }

    public static void cancelAlarms(Context context) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        for (int i = 0; i < 6; i++) {
            Intent intent = new Intent(context, PrayerAlarmReceiver.class);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context, i + 1000, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            alarmManager.cancel(pendingIntent);
        }
    }
}
