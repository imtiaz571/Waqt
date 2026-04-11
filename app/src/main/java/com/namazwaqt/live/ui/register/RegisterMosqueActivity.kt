package com.namazwaqt.live.ui.register

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.LocationServices
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.FirebaseFirestore
import com.namazwaqt.live.R
import com.namazwaqt.live.model.Mosque
import com.namazwaqt.live.utils.Constants

class RegisterMosqueActivity : AppCompatActivity() {

    private lateinit var editName: TextInputEditText
    private lateinit var editAddress: TextInputEditText
    private lateinit var editLat: TextInputEditText
    private lateinit var editLon: TextInputEditText
    private lateinit var editFajr: TextInputEditText
    private lateinit var editDhuhr: TextInputEditText
    private lateinit var editAsr: TextInputEditText
    private lateinit var editMaghrib: TextInputEditText
    private lateinit var editIsha: TextInputEditText
    private lateinit var editJummah: TextInputEditText
    private lateinit var btnSubmit: MaterialButton
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register_mosque)

        // Initialize views
        editName = findViewById(R.id.input_name)
        editAddress = findViewById(R.id.input_address)
        editLat = findViewById(R.id.input_lat)
        editLon = findViewById(R.id.input_lon)
        editFajr = findViewById(R.id.input_fajr)
        editDhuhr = findViewById(R.id.input_dhuhr)
        editAsr = findViewById(R.id.input_asr)
        editMaghrib = findViewById(R.id.input_maghrib)
        editIsha = findViewById(R.id.input_isha)
        editJummah = findViewById(R.id.input_jummah)
        btnSubmit = findViewById(R.id.btn_submit)
        progressBar = findViewById(R.id.progress_bar)

        findViewById<View>(R.id.btn_use_location).setOnClickListener { checkLocationPermission() }
        btnSubmit.setOnClickListener { registerMosque() }
        findViewById<View>(R.id.btn_back).setOnClickListener { finish() }
    }

    private fun checkLocationPermission() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                Constants.REQUEST_LOCATION_PERMISSION
            )
        } else {
            useCurrentLocation()
        }
    }

    private fun useCurrentLocation() {
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    editLat.setText(location.latitude.toString())
                    editLon.setText(location.longitude.toString())
                } else {
                    Toast.makeText(this, "Could not get current location", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun registerMosque() {
        val name = getText(editName)
        val latStr = getText(editLat)
        val lonStr = getText(editLon)

        if (name.isEmpty() || latStr.isEmpty() || lonStr.isEmpty()) {
            Toast.makeText(this, "Name and coordinates are required", Toast.LENGTH_SHORT).show()
            return
        }

        val latitude = latStr.toDoubleOrNull() ?: 0.0
        val longitude = lonStr.toDoubleOrNull() ?: 0.0

        val mosque = Mosque().apply {
            this.name = name
            this.address = getText(editAddress)
            this.latitude = latitude
            this.longitude = longitude
            this.fajrJamaat = getText(editFajr)
            this.dhuhrJamaat = getText(editDhuhr)
            this.asrJamaat = getText(editAsr)
            this.maghribJamaat = getText(editMaghrib)
            this.ishaJamaat = getText(editIsha)
            this.jummahJamaat = getText(editJummah)
        }

        progressBar.visibility = View.VISIBLE
        btnSubmit.isEnabled = false

        FirebaseFirestore.getInstance().collection(Constants.COLLECTION_MOSQUES)
            .add(mosque)
            .addOnSuccessListener {
                progressBar.visibility = View.GONE
                Toast.makeText(this, R.string.registration_success, Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener {
                progressBar.visibility = View.GONE
                btnSubmit.isEnabled = true
                Toast.makeText(this, R.string.registration_error, Toast.LENGTH_LONG).show()
            }
    }

    private fun getText(editText: TextInputEditText): String {
        return editText.text?.toString()?.trim() ?: ""
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == Constants.REQUEST_LOCATION_PERMISSION) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                useCurrentLocation()
            }
        }
    }
}
