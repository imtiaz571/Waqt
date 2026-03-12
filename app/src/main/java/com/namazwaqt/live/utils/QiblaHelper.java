package com.namazwaqt.live.utils;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.util.Log;

/**
 * QiblaHelper — Calculates the Qibla direction using device sensors.
 * 
 * Uses the magnetometer and accelerometer to determine the device's heading,
 * then calculates the bearing from the user's location to the Kaaba in Mecca.
 * 
 * Kaaba coordinates: 21.4225° N, 39.8262° E
 * 
 * Usage:
 * QiblaHelper qibla = new QiblaHelper(context);
 * qibla.setUserLocation(lat, lng);
 * qibla.setOnQiblaDirectionChangedListener(listener);
 * qibla.start();
 * // ...
 * qibla.stop();
 */
public class QiblaHelper implements SensorEventListener {

    private static final String TAG = "QiblaHelper";

    // Kaaba (Makkah) coordinates
    public static final double KAABA_LATITUDE = 21.4225;
    public static final double KAABA_LONGITUDE = 39.8262;

    // Sensor manager
    private final SensorManager sensorManager;
    private final Sensor accelerometer;
    private final Sensor magnetometer;

    // Sensor data
    private float[] gravity;
    private float[] geomagnetic;

    // User's current location
    private double userLatitude;
    private double userLongitude;

    // Calculated values
    private float currentAzimuth; // Device heading in degrees
    private float qiblaBearing; // Bearing to Kaaba in degrees
    private float qiblaDirection; // Final Qibla direction relative to device

    // Callback listener
    private OnQiblaDirectionChangedListener listener;

    // Low-pass filter alpha
    private static final float ALPHA = 0.15f;

    // ==================== Listener Interface ====================

    public interface OnQiblaDirectionChangedListener {
        /**
         * Called when the Qibla direction changes.
         * 
         * @param direction Qibla direction in degrees (0-360, where 0 is North)
         * @param azimuth   Current device heading in degrees
         */
        void onQiblaDirectionChanged(float direction, float azimuth);
    }

    // ==================== Constructor ====================

    public QiblaHelper(Context context) {
        sensorManager = (SensorManager) context.getSystemService(Context.SENSOR_SERVICE);
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
    }

    // ==================== Lifecycle ====================

    /**
     * Starts listening to sensor updates.
     * Call this in onResume().
     */
    public void start() {
        if (accelerometer != null) {
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
        }
        if (magnetometer != null) {
            sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
        }
    }

    /**
     * Stops listening to sensor updates.
     * Call this in onPause().
     */
    public void stop() {
        sensorManager.unregisterListener(this);
    }

    // ==================== Configuration ====================

    /**
     * Sets the user's current GPS location for Qibla calculation.
     * 
     * @param latitude  User's latitude
     * @param longitude User's longitude
     */
    public void setUserLocation(double latitude, double longitude) {
        this.userLatitude = latitude;
        this.userLongitude = longitude;
        this.qiblaBearing = calculateBearing(latitude, longitude, KAABA_LATITUDE, KAABA_LONGITUDE);
    }

    /**
     * Sets the user's location from an Android Location object.
     */
    public void setUserLocation(Location location) {
        if (location != null) {
            setUserLocation(location.getLatitude(), location.getLongitude());
        }
    }

    /**
     * Sets the callback listener for direction changes.
     */
    public void setOnQiblaDirectionChangedListener(OnQiblaDirectionChangedListener listener) {
        this.listener = listener;
    }

    // ==================== Sensor Callbacks ====================

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            gravity = lowPassFilter(event.values.clone(), gravity);
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            geomagnetic = lowPassFilter(event.values.clone(), geomagnetic);
        }

        if (gravity != null && geomagnetic != null) {
            float[] R = new float[9];
            float[] I = new float[9];

            boolean success = SensorManager.getRotationMatrix(R, I, gravity, geomagnetic);
            if (success) {
                float[] orientation = new float[3];
                SensorManager.getOrientation(R, orientation);

                // Azimuth in degrees (0-360)
                currentAzimuth = (float) Math.toDegrees(orientation[0]);
                currentAzimuth = (currentAzimuth + 360) % 360;

                // Calculate Qibla direction relative to device heading
                qiblaDirection = (qiblaBearing - currentAzimuth + 360) % 360;

                // Notify listener
                if (listener != null) {
                    listener.onQiblaDirectionChanged(qiblaDirection, currentAzimuth);
                }
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Low accuracy might affect compass reliability
        if (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE) {
            Log.w(TAG, "Sensor accuracy is unreliable: " + sensor.getName());
        }
    }

    // ==================== Calculations ====================

    /**
     * Calculates the bearing (direction) from one point to another.
     * Uses the Haversine-based formula for initial bearing.
     * 
     * @param lat1 Start latitude
     * @param lon1 Start longitude
     * @param lat2 End latitude
     * @param lon2 End longitude
     * @return Bearing in degrees (0-360)
     */
    public static float calculateBearing(double lat1, double lon1, double lat2, double lon2) {
        double dLon = Math.toRadians(lon2 - lon1);
        double lat1Rad = Math.toRadians(lat1);
        double lat2Rad = Math.toRadians(lat2);

        double y = Math.sin(dLon) * Math.cos(lat2Rad);
        double x = Math.cos(lat1Rad) * Math.sin(lat2Rad) -
                Math.sin(lat1Rad) * Math.cos(lat2Rad) * Math.cos(dLon);

        double bearing = Math.toDegrees(Math.atan2(y, x));
        return (float) ((bearing + 360) % 360);
    }

    /**
     * Calculates the distance from the user to the Kaaba in kilometers.
     * Uses the Haversine formula.
     * 
     * @return Distance in kilometers
     */
    public double getDistanceToKaaba() {
        return calculateDistance(userLatitude, userLongitude, KAABA_LATITUDE, KAABA_LONGITUDE);
    }

    /**
     * Calculates the distance between two GPS coordinates in kilometers.
     * Uses the Haversine formula.
     */
    public static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371; // Earth's radius in kilometers

        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return R * c;
    }

    /**
     * Formats the distance to Kaaba as a readable string.
     * 
     * @return e.g., "7,842 km"
     */
    public String getFormattedDistanceToKaaba() {
        double distance = getDistanceToKaaba();
        if (distance < 1) {
            return String.format("%.0f m", distance * 1000);
        }
        return String.format("%,.0f km", distance);
    }

    // ==================== Low-Pass Filter ====================

    /**
     * Applies a low-pass filter to smooth sensor readings.
     * Reduces jitter in compass readings.
     */
    private float[] lowPassFilter(float[] input, float[] previous) {
        if (previous == null)
            return input;
        float[] output = new float[input.length];
        for (int i = 0; i < input.length; i++) {
            output[i] = previous[i] + ALPHA * (input[i] - previous[i]);
        }
        return output;
    }

    // ==================== Getters ====================

    public float getCurrentAzimuth() {
        return currentAzimuth;
    }

    public float getQiblaBearing() {
        return qiblaBearing;
    }

    public float getQiblaDirection() {
        return qiblaDirection;
    }
}
