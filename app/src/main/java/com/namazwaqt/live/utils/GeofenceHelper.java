package com.namazwaqt.live.utils;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.util.Log;

import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.Geofence;
import com.google.android.gms.location.GeofencingClient;
import com.google.android.gms.location.GeofencingRequest;
import com.google.android.gms.location.LocationServices;

import com.namazwaqt.live.models.Mosque;

import java.util.ArrayList;
import java.util.List;

/**
 * GeofenceHelper — Manages geofences around nearby mosques.
 * 
 * Creates 500-meter radius geofences around the top 10 nearest mosques.
 * On ENTER: shows "You are near [mosque]" notification
 * On EXIT: removes temporary subscription
 * 
 * Geofences are re-registered when:
 * - User's location changes significantly
 * - After device reboot (via BootCompletedReceiver)
 */
public class GeofenceHelper {

    private static final String TAG = "GeofenceHelper";

    // Geofence radius in meters
    private static final float GEOFENCE_RADIUS_METERS = 500f;

    // Maximum number of geofences to register
    private static final int MAX_GEOFENCES = 10;

    // Expiration time (24 hours in milliseconds)
    private static final long GEOFENCE_EXPIRATION_MS = 24 * 60 * 60 * 1000L;

    // Dwell time before triggering (30 seconds)
    private static final int LOITERING_DELAY_MS = 30 * 1000;

    private final Context context;
    private final GeofencingClient geofencingClient;
    private PendingIntent geofencePendingIntent;

    // Currently registered geofence IDs
    private final List<String> registeredGeofenceIds;

    // ==================== Constructor ====================

    public GeofenceHelper(Context context) {
        this.context = context.getApplicationContext();
        this.geofencingClient = LocationServices.getGeofencingClient(context);
        this.registeredGeofenceIds = new ArrayList<>();
    }

    // ==================== Geofence Management ====================

    /**
     * Registers geofences around the nearest mosques.
     * Removes any existing geofences first, then adds new ones.
     * 
     * @param mosques List of nearby mosques (sorted by distance)
     */
    public void registerGeofences(List<Mosque> mosques) {
        if (mosques == null || mosques.isEmpty()) {
            Log.d(TAG, "No mosques to create geofences for");
            return;
        }

        // Check permission
        if (ActivityCompat.checkSelfPermission(context,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.e(TAG, "Location permission not granted for geofencing");
            return;
        }

        // Remove existing geofences first
        removeAllGeofences();

        // Build geofence list (limit to MAX_GEOFENCES)
        List<Geofence> geofenceList = new ArrayList<>();
        int count = Math.min(mosques.size(), MAX_GEOFENCES);

        for (int i = 0; i < count; i++) {
            Mosque mosque = mosques.get(i);
            if (mosque.getMosqueId() == null)
                continue;

            Geofence geofence = new Geofence.Builder()
                    .setRequestId(mosque.getMosqueId())
                    .setCircularRegion(
                            mosque.getLatitude(),
                            mosque.getLongitude(),
                            GEOFENCE_RADIUS_METERS)
                    .setExpirationDuration(GEOFENCE_EXPIRATION_MS)
                    .setTransitionTypes(
                            Geofence.GEOFENCE_TRANSITION_ENTER |
                                    Geofence.GEOFENCE_TRANSITION_EXIT |
                                    Geofence.GEOFENCE_TRANSITION_DWELL)
                    .setLoiteringDelay(LOITERING_DELAY_MS)
                    .build();

            geofenceList.add(geofence);
            registeredGeofenceIds.add(mosque.getMosqueId());

            Log.d(TAG, String.format("Geofence added: %s at (%.4f, %.4f)",
                    mosque.getName(), mosque.getLatitude(), mosque.getLongitude()));
        }

        if (geofenceList.isEmpty()) {
            Log.d(TAG, "No valid geofences to register");
            return;
        }

        // Build the geofencing request
        GeofencingRequest geofencingRequest = new GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER |
                        GeofencingRequest.INITIAL_TRIGGER_DWELL)
                .addGeofences(geofenceList)
                .build();

        // Register the geofences
        geofencingClient.addGeofences(geofencingRequest, getGeofencePendingIntent())
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Geofences registered successfully: " + geofenceList.size());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to register geofences", e);
                });
    }

    /**
     * Removes all currently registered geofences.
     */
    public void removeAllGeofences() {
        if (!registeredGeofenceIds.isEmpty()) {
            geofencingClient.removeGeofences(registeredGeofenceIds)
                    .addOnSuccessListener(aVoid -> {
                        Log.d(TAG, "All geofences removed");
                    })
                    .addOnFailureListener(e -> {
                        Log.e(TAG, "Error removing geofences", e);
                    });
            registeredGeofenceIds.clear();
        }

        // Also remove by PendingIntent as a fallback
        if (geofencePendingIntent != null) {
            geofencingClient.removeGeofences(geofencePendingIntent);
        }
    }

    /**
     * Removes geofences for a specific mosque.
     * 
     * @param mosqueId The mosque ID whose geofence to remove
     */
    public void removeGeofence(String mosqueId) {
        List<String> ids = new ArrayList<>();
        ids.add(mosqueId);
        geofencingClient.removeGeofences(ids)
                .addOnSuccessListener(aVoid -> {
                    registeredGeofenceIds.remove(mosqueId);
                    Log.d(TAG, "Geofence removed: " + mosqueId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Error removing geofence: " + mosqueId, e);
                });
    }

    // ==================== PendingIntent ====================

    /**
     * Gets or creates the PendingIntent for geofence transitions.
     * Routes transitions to GeofenceBroadcastReceiver.
     */
    private PendingIntent getGeofencePendingIntent() {
        if (geofencePendingIntent != null) {
            return geofencePendingIntent;
        }

        Intent intent = new Intent(context, GeofenceBroadcastReceiver.class);
        geofencePendingIntent = PendingIntent.getBroadcast(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE);

        return geofencePendingIntent;
    }

    // ==================== Utility ====================

    /**
     * Sorts mosques by distance from a given location and returns the closest ones.
     * 
     * @param mosques      All mosques
     * @param userLocation User's current location
     * @param maxCount     Maximum number to return
     * @return Sorted list of nearest mosques
     */
    public static List<Mosque> getNearestMosques(List<Mosque> mosques, Location userLocation, int maxCount) {
        if (mosques == null || userLocation == null)
            return new ArrayList<>();

        // Calculate distances
        for (Mosque mosque : mosques) {
            float[] results = new float[1];
            Location.distanceBetween(
                    userLocation.getLatitude(), userLocation.getLongitude(),
                    mosque.getLatitude(), mosque.getLongitude(),
                    results);
            mosque.setDistanceFromUser(results[0]);
        }

        // Sort by distance
        List<Mosque> sorted = new ArrayList<>(mosques);
        sorted.sort((a, b) -> Float.compare(a.getDistanceFromUser(), b.getDistanceFromUser()));

        // Return the closest N
        int count = Math.min(sorted.size(), maxCount);
        return sorted.subList(0, count);
    }

    /**
     * Gets the number of currently registered geofences.
     */
    public int getRegisteredCount() {
        return registeredGeofenceIds.size();
    }
}
