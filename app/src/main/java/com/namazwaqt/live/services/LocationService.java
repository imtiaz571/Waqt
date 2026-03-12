package com.namazwaqt.live.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.location.Location;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.lifecycle.MutableLiveData;

import com.namazwaqt.live.NamazWaqtApp;
import com.namazwaqt.live.R;
import com.namazwaqt.live.activities.MainActivity;

/**
 * LocationService — Foreground service that provides location data.
 * 
 * For local development, this uses hardcoded Sylhet city coordinates
 * instead of real GPS to avoid needing Google Play Services.
 * 
 * Sylhet, Bangladesh: 24.8949°N, 91.8687°E
 */
public class LocationService extends Service {

    private static final String TAG = "LocationService";

    // Hardcoded Sylhet city coordinates
    private static final double SYLHET_LATITUDE = 24.8949;
    private static final double SYLHET_LONGITUDE = 91.8687;

    // Foreground notification ID
    private static final int NOTIFICATION_ID = 1001;

    // Static LiveData for location — accessible from ViewModels
    private static final MutableLiveData<Location> locationLiveData = new MutableLiveData<>();

    // ==================== Static Access ====================

    /**
     * Gets the LiveData for observing location updates.
     * ViewModels should observe this to get real-time location.
     * 
     * @return MutableLiveData<Location> containing the latest location
     */
    public static MutableLiveData<Location> getLocationLiveData() {
        return locationLiveData;
    }

    // ==================== Service Lifecycle ====================

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "LocationService created (using hardcoded Sylhet location)");

        // Post hardcoded Sylhet city location immediately
        postSylhetLocation();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Log.d(TAG, "LocationService started");

        // Start as a foreground service with notification
        startForeground(NOTIFICATION_ID, createNotification());

        // Post Sylhet location again in case LiveData wasn't observed yet
        postSylhetLocation();

        // If the system kills the service, restart it
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.d(TAG, "LocationService destroyed");
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        // Not a bound service
        return null;
    }

    // ==================== Hardcoded Location ====================

    /**
     * Posts a hardcoded Location for Sylhet city to the LiveData.
     * This allows the app to work without GPS or Google Play Services.
     */
    private void postSylhetLocation() {
        Location sylhetLocation = new Location("hardcoded");
        sylhetLocation.setLatitude(SYLHET_LATITUDE);
        sylhetLocation.setLongitude(SYLHET_LONGITUDE);
        sylhetLocation.setAccuracy(10.0f); // 10m accuracy (simulated)
        sylhetLocation.setTime(System.currentTimeMillis());

        Log.d(TAG, String.format("Posting Sylhet location: %.4f, %.4f",
                SYLHET_LATITUDE, SYLHET_LONGITUDE));
        locationLiveData.postValue(sylhetLocation);
    }

    // ==================== Notification ====================

    /**
     * Creates the foreground service notification.
     * This is required for foreground services on Android 8.0+.
     * 
     * @return Notification for the foreground service
     */
    private Notification createNotification() {
        // Create intent that opens the main activity when notification is tapped
        Intent notificationIntent = new Intent(this, MainActivity.class);
        notificationIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // Build the notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(
                this, NamazWaqtApp.CHANNEL_LOCATION)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("Using Sylhet city location")
                .setSmallIcon(R.drawable.ic_mosque)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE);

        return builder.build();
    }
}
