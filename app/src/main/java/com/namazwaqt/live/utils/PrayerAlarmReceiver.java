package com.namazwaqt.live.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class PrayerAlarmReceiver extends BroadcastReceiver {

    public static final String EXTRA_PRAYER_NAME = "prayer_name";
    public static final String EXTRA_PRAYER_TIME = "prayer_time";

    @Override
    public void onReceive(Context context, Intent intent) {
        String prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME);
        String prayerTime = intent.getStringExtra(EXTRA_PRAYER_TIME);

        if (prayerName != null && prayerTime != null) {
            NotificationHelper.showPrayerNotification(context, prayerName, prayerTime);
        }
    }
}
