package com.namazwaqt.live.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * BootCompletedReceiver — Re-registers geofences after device reboot.
 * 
 * Android clears all geofences on reboot, so we need to re-register them
 * when the device starts up.
 */
public class BootCompletedReceiver extends BroadcastReceiver {

    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || intent.getAction() == null)
            return;

        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.d(TAG, "Boot completed — geofences need to be re-registered");
            // Geofences will be re-registered when the user opens the app
            // and the location service starts. We could also start the
            // LocationService here if we want background geofencing.
        }
    }
}
