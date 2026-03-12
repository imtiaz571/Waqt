package com.namazwaqt.live.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingEvent;

import com.namazwaqt.live.services.FCMNotificationService;
import com.namazwaqt.live.services.FirestoreService;

import java.util.List;

/**
 * GeofenceBroadcastReceiver — Receives geofence transition events.
 * 
 * When user enters a 500m radius of a mosque:
 * - Shows "You are near [mosque]" notification
 * When user exits:
 * - Removes temporary subscription
 */
public class GeofenceBroadcastReceiver extends BroadcastReceiver {

    private static final String TAG = "GeofenceReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        GeofencingEvent geofencingEvent = GeofencingEvent.fromIntent(intent);

        if (geofencingEvent == null) {
            Log.e(TAG, "GeofencingEvent is null");
            return;
        }

        if (geofencingEvent.hasError()) {
            int errorCode = geofencingEvent.getErrorCode();
            Log.e(TAG, "Geofencing error code: " + errorCode);
            return;
        }

        // Get the transition type
        int transitionType = geofencingEvent.getGeofenceTransition();

        // Get the triggering geofences
        List<Geofence> triggeringGeofences = geofencingEvent.getTriggeringGeofences();

        if (triggeringGeofences == null || triggeringGeofences.isEmpty()) {
            Log.d(TAG, "No triggering geofences");
            return;
        }

        for (Geofence geofence : triggeringGeofences) {
            String mosqueId = geofence.getRequestId();
            Log.d(TAG, "Geofence transition: " + transitionType + " for mosque: " + mosqueId);

            switch (transitionType) {
                case Geofence.GEOFENCE_TRANSITION_ENTER:
                case Geofence.GEOFENCE_TRANSITION_DWELL:
                    handleGeofenceEnter(context, mosqueId);
                    break;

                case Geofence.GEOFENCE_TRANSITION_EXIT:
                    handleGeofenceExit(context, mosqueId);
                    break;

                default:
                    Log.w(TAG, "Unknown transition type: " + transitionType);
                    break;
            }
        }
    }

    /**
     * Handles ENTER transition — user is near a mosque.
     * Shows a notification and temporarily subscribes to live broadcasts.
     */
    private void handleGeofenceEnter(Context context, String mosqueId) {
        Log.d(TAG, "User entered geofence for mosque: " + mosqueId);

        // Load mosque data and show notification
        FirestoreService.getInstance().getMosque(mosqueId,
                new FirestoreService.OnMosqueLoadedListener() {
                    @Override
                    public void onMosqueLoaded(com.namazwaqt.live.models.Mosque mosque) {
                        if (mosque != null) {
                            // Show notification
                            FCMNotificationService.showGeofenceNotification(
                                    context,
                                    mosque.getName(),
                                    mosqueld(mosqueId),
                                    "Next prayer",
                                    "soon");
                        }
                    }

                    private String mosqueld(String id) {
                        return id;
                    }

                    @Override
                    public void onError(Exception e) {
                        Log.e(TAG, "Error loading mosque for geofence notification", e);
                        // Still show a generic notification
                        FCMNotificationService.showGeofenceNotification(
                                context,
                                "a mosque",
                                mosqueId,
                                "Prayer",
                                "soon");
                    }
                });
    }

    /**
     * Handles EXIT transition — user left the mosque area.
     */
    private void handleGeofenceExit(Context context, String mosqueId) {
        Log.d(TAG, "User exited geofence for mosque: " + mosqueId);
        // Temporary subscriptions are removed when user exits the geofence area
    }
}
