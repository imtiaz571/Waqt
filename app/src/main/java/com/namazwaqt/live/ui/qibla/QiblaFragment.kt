package com.namazwaqt.live.ui.qibla

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.namazwaqt.live.R
import com.namazwaqt.live.utils.Constants
import com.namazwaqt.live.viewmodel.QiblaViewModel
import java.util.*

class QiblaFragment : Fragment(), SensorEventListener {

    private lateinit var viewModel: QiblaViewModel
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private var sensorManager: SensorManager? = null
    private var rotationVector: Sensor? = null
    private var accelerometer: Sensor? = null
    private var magnetometer: Sensor? = null

    private var gravity: FloatArray? = null
    private var geomagnetic: FloatArray? = null

    private lateinit var compassDial: View
    private lateinit var compassNeedle: View
    private lateinit var textBearing: TextView

    private var qiblaBearing = 0f
    private var currentAzimuth = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel = ViewModelProvider(this)[QiblaViewModel::class.java]
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())

        sensorManager = requireActivity().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        rotationVector = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_qibla, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        compassDial = view.findViewById(R.id.compass_dial)
        compassNeedle = view.findViewById(R.id.compass_needle)
        textBearing = view.findViewById(R.id.text_bearing)

        viewModel.qiblaBearing.observe(viewLifecycleOwner) { bearing ->
            qiblaBearing = bearing
            textBearing.text = String.format(Locale.getDefault(), "%.1f°", bearing)
        }

        // Get location for Qibla calculation
        fetchLocation()
    }

    private fun fetchLocation() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), Constants.REQUEST_LOCATION_PERMISSION)
            return
        }

        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            if (location != null) {
                viewModel.calculateQiblaBearing(location.latitude, location.longitude)
            } else {
                // Default: calculate from 0,0 as fallback
                viewModel.calculateQiblaBearing(0.0, 0.0)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        sensorManager?.let { sm ->
            // Use SENSOR_DELAY_GAME for responsive compass updates
            rotationVector?.let {
                sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            } ?: run {
                // Fallback to accelerometer + magnetometer combo
                accelerometer?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
                magnetometer?.let { sm.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        var rawAzimuth = Float.NaN

        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            val rotationMatrix = FloatArray(9)
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            val orientation = FloatArray(3)
            SensorManager.getOrientation(rotationMatrix, orientation)
            rawAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
            rawAzimuth = (rawAzimuth + 360) % 360
        } else {
            if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                gravity = lowPassFilter(event.values.clone(), gravity)
            }
            if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
                geomagnetic = lowPassFilter(event.values.clone(), geomagnetic)
            }

            val g = gravity
            val m = geomagnetic
            if (g != null && m != null) {
                val r = FloatArray(9)
                val i = FloatArray(9)

                if (SensorManager.getRotationMatrix(r, i, g, m)) {
                    val orientation = FloatArray(3)
                    SensorManager.getOrientation(r, orientation)
                    rawAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    rawAzimuth = (rawAzimuth + 360) % 360
                }
            }
        }

        if (!rawAzimuth.isNaN()) {
            // Smooth the azimuth to prevent jittery compass
            currentAzimuth = smoothAngle(currentAzimuth, rawAzimuth, AZIMUTH_SMOOTHING)

            // The compass dial rotates opposite to device heading so North stays correct
            compassDial.rotation = -currentAzimuth

            // The needle points to Qibla: rotate by the difference between qibla bearing and device heading
            val needleRotation = qiblaBearing - currentAzimuth
            compassNeedle.rotation = needleRotation
        }
    }

    override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
        // Not used
    }

    /**
     * Smooth an angle transition using shortest-path interpolation.
     * This prevents the compass from snapping 360° when crossing the 0/360 boundary.
     */
    private fun smoothAngle(current: Float, target: Float, factor: Float): Float {
        var delta = target - current

        // Normalize the delta to the range [-180, 180] so we always take the shortest path
        while (delta > 180) delta -= 360
        while (delta < -180) delta += 360

        val result = current + factor * delta
        // Normalize result to [0, 360)
        return (result + 360) % 360
    }

    /**
     * Low-pass filter to smooth raw sensor data (accelerometer/magnetometer).
     */
    private fun lowPassFilter(input: FloatArray, output: FloatArray?): FloatArray {
        val alpha = 0.25f
        val out = output ?: return input
        for (i in input.indices) {
            out[i] = out[i] + alpha * (input[i] - out[i])
        }
        return out
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode == Constants.REQUEST_LOCATION_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchLocation()
            }
        }
    }

    companion object {
        private const val AZIMUTH_SMOOTHING = 0.15f
    }
}
