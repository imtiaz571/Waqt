package com.namazwaqt.live.activities;

import android.hardware.SensorManager;
import android.location.Location;
import android.os.Bundle;
import android.view.animation.RotateAnimation;
import android.view.animation.Animation;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.namazwaqt.live.R;
import com.namazwaqt.live.services.LocationService;
import com.namazwaqt.live.utils.QiblaHelper;

/**
 * QiblaActivity — Full-screen Qibla compass using device magnetometer
 * and accelerometer sensors.
 * 
 * Features:
 * - Compass rose that rotates with device heading
 * - Arrow pointing toward Mecca (Kaaba)
 * - Degrees and distance to Mecca displayed
 * - Kaaba image at center
 */
public class QiblaActivity extends AppCompatActivity {

    private QiblaHelper qiblaHelper;

    // Views
    private ImageView ivCompass, ivQiblaArrow, ivKaaba;
    private TextView tvDegrees, tvDistance, tvHeading;

    // Previous rotation for smooth animation
    private float previousRotation = 0f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_qibla);

        initViews();

        // Initialize Qibla helper
        qiblaHelper = new QiblaHelper(this);

        // Get user's location
        Location location = LocationService.getLocationLiveData().getValue();
        if (location != null) {
            qiblaHelper.setUserLocation(location);
            if (tvDistance != null) {
                tvDistance.setText("Distance to Mecca: " + qiblaHelper.getFormattedDistanceToKaaba());
            }
        }

        // Listen to location changes
        LocationService.getLocationLiveData().observe(this, loc -> {
            if (loc != null) {
                qiblaHelper.setUserLocation(loc);
                if (tvDistance != null) {
                    tvDistance.setText("Distance to Mecca: " + qiblaHelper.getFormattedDistanceToKaaba());
                }
            }
        });

        // Set direction change listener
        qiblaHelper.setOnQiblaDirectionChangedListener((direction, azimuth) -> {
            runOnUiThread(() -> updateCompass(direction, azimuth));
        });

        // Back button
        ImageView btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }
    }

    private void initViews() {
        ivCompass = findViewById(R.id.iv_compass);
        ivQiblaArrow = findViewById(R.id.iv_qibla_arrow);
        ivKaaba = findViewById(R.id.iv_kaaba);
        tvDegrees = findViewById(R.id.tv_degrees);
        tvDistance = findViewById(R.id.tv_distance);
        tvHeading = findViewById(R.id.tv_heading);
    }

    /**
     * Updates the compass rotation and Qibla arrow based on sensor data.
     */
    private void updateCompass(float qiblaDirection, float azimuth) {
        // Rotate compass rose (opposite of device heading)
        if (ivCompass != null) {
            RotateAnimation compassRotation = new RotateAnimation(
                    previousRotation, -azimuth,
                    Animation.RELATIVE_TO_SELF, 0.5f,
                    Animation.RELATIVE_TO_SELF, 0.5f);
            compassRotation.setDuration(200);
            compassRotation.setFillAfter(true);
            ivCompass.startAnimation(compassRotation);
        }

        // Rotate Qibla arrow to point toward Mecca
        if (ivQiblaArrow != null) {
            float arrowRotation = qiblaDirection - azimuth;
            RotateAnimation qiblaRotation = new RotateAnimation(
                    previousRotation, -azimuth + qiblaDirection,
                    Animation.RELATIVE_TO_SELF, 0.5f,
                    Animation.RELATIVE_TO_SELF, 0.5f);
            qiblaRotation.setDuration(200);
            qiblaRotation.setFillAfter(true);
            ivQiblaArrow.startAnimation(qiblaRotation);
        }

        previousRotation = -azimuth;

        // Update degrees display
        if (tvDegrees != null) {
            tvDegrees.setText(String.format("%.1f°", qiblaDirection));
        }

        // Update heading
        if (tvHeading != null) {
            tvHeading.setText(getCardinalDirection(azimuth));
        }
    }

    /**
     * Converts degrees to cardinal direction (N, NE, E, etc.)
     */
    private String getCardinalDirection(float degrees) {
        String[] directions = { "N", "NE", "E", "SE", "S", "SW", "W", "NW", "N" };
        int index = Math.round(degrees / 45f) % 8;
        return directions[index];
    }

    @Override
    protected void onResume() {
        super.onResume();
        qiblaHelper.start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        qiblaHelper.stop();
    }
}
