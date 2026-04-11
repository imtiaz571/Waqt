package com.namazwaqt.live.ui.qibla;

import android.Manifest;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.namazwaqt.live.R;
import com.namazwaqt.live.utils.Constants;
import com.namazwaqt.live.viewmodel.QiblaViewModel;

import static android.content.Context.SENSOR_SERVICE;

public class QiblaFragment extends Fragment implements SensorEventListener {

    private QiblaViewModel viewModel;
    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor magnetometer;
    private Sensor rotationVector;
    private FusedLocationProviderClient fusedLocationClient;

    private ImageView compassDial;
    private ImageView compassNeedle;
    private TextView textBearing;

    private float[] gravity;
    private float[] geomagnetic;
    private float currentAzimuth = 0;
    private float qiblaBearing = 0;

    // Smoothing factor for the low-pass filter on the azimuth.
    // A lower value = smoother but more sluggish; higher = more responsive but jittery.
    private static final float AZIMUTH_SMOOTHING = 0.08f;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(QiblaViewModel.class);
        sensorManager = (SensorManager) requireContext().getSystemService(SENSOR_SERVICE);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
            rotationVector = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_qibla, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        compassDial = view.findViewById(R.id.compass_dial);
        compassNeedle = view.findViewById(R.id.compass_needle);
        textBearing = view.findViewById(R.id.text_bearing);

        // Observe Qibla bearing from ViewModel
        viewModel.getQiblaBearing().observe(getViewLifecycleOwner(), bearing -> {
            qiblaBearing = bearing;
            textBearing.setText(String.format("%.1f°", bearing));
        });

        // Get location for Qibla calculation
        fetchLocation();
    }

    private void fetchLocation() {
        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    Constants.REQUEST_LOCATION_PERMISSION);
            return;
        }

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                viewModel.calculateQiblaBearing(location.getLatitude(), location.getLongitude());
            } else {
                // Default: calculate from 0,0 as fallback
                viewModel.calculateQiblaBearing(0, 0);
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (sensorManager != null) {
            // Use SENSOR_DELAY_GAME for responsive compass updates
            if (rotationVector != null) {
                sensorManager.registerListener(this, rotationVector, SensorManager.SENSOR_DELAY_GAME);
            } else {
                // Fallback to accelerometer + magnetometer combo
                if (accelerometer != null) {
                    sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
                }
                if (magnetometer != null) {
                    sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_GAME);
                }
            }
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        float rawAzimuth = Float.NaN;

        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            float[] rotationMatrix = new float[9];
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotationMatrix, orientation);
            rawAzimuth = (float) Math.toDegrees(orientation[0]);
            rawAzimuth = (rawAzimuth + 360) % 360;
        } else {
            if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
                gravity = lowPassFilter(event.values.clone(), gravity);
            }
            if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
                geomagnetic = lowPassFilter(event.values.clone(), geomagnetic);
            }

            if (gravity != null && geomagnetic != null) {
                float[] R = new float[9];
                float[] I = new float[9];

                if (SensorManager.getRotationMatrix(R, I, gravity, geomagnetic)) {
                    float[] orientation = new float[3];
                    SensorManager.getOrientation(R, orientation);
                    rawAzimuth = (float) Math.toDegrees(orientation[0]);
                    rawAzimuth = (rawAzimuth + 360) % 360;
                }
            }
        }

        if (!Float.isNaN(rawAzimuth)) {
            // Smooth the azimuth to prevent jittery compass
            currentAzimuth = smoothAngle(currentAzimuth, rawAzimuth, AZIMUTH_SMOOTHING);

            // The compass dial rotates opposite to device heading so North stays correct
            compassDial.setRotation(-currentAzimuth);

            // The needle points to Qibla: rotate by the difference between qibla bearing and device heading
            float needleRotation = qiblaBearing - currentAzimuth;
            compassNeedle.setRotation(needleRotation);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not used
    }

    /**
     * Smooth an angle transition using shortest-path interpolation.
     * This prevents the compass from snapping 360° when crossing the 0/360 boundary.
     */
    private float smoothAngle(float current, float target, float factor) {
        float delta = target - current;

        // Normalize the delta to the range [-180, 180] so we always take the shortest path
        while (delta > 180) delta -= 360;
        while (delta < -180) delta += 360;

        float result = current + factor * delta;
        // Normalize result to [0, 360)
        return (result + 360) % 360;
    }

    /**
     * Low-pass filter to smooth raw sensor data (accelerometer/magnetometer).
     */
    private float[] lowPassFilter(float[] input, float[] output) {
        float ALPHA = 0.25f;
        if (output == null) return input;
        for (int i = 0; i < input.length; i++) {
            output[i] = output[i] + ALPHA * (input[i] - output[i]);
        }
        return output;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == Constants.REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchLocation();
            }
        }
    }
}
