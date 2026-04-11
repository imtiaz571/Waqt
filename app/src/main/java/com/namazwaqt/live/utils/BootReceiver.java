package com.namazwaqt.live.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * Re-schedules prayer alarms after device reboot.
 */
public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.d(TAG, "Device rebooted — re-scheduling prayer alarms");
            // Prayer alarms should be re-scheduled here
            // This would use the LocationHelper to get coordinates
            // and PrayerTimesRepository to recalculate times
            // For now, alarms will be re-set when the app is opened
        }
    }
}
