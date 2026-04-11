package com.namazwaqt.live

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.NavigationUI
import com.google.android.gms.location.*
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.namazwaqt.live.viewmodel.MosqueViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var mosqueViewModel: MosqueViewModel
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Persistent data: Scope MosqueViewModel to Activity
        mosqueViewModel = ViewModelProvider(this)[MosqueViewModel::class.java]
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setupNavigation()
        startPersistentLocationTracking()
    }

    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
        navHostFragment?.let {
            val navController = it.navController
            val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_nav)
            NavigationUI.setupWithNavController(bottomNav, navController)
        }
    }

    private fun startPersistentLocationTracking() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1001)
            return
        }

        // Fast Fix: Get last known location immediately on cold start
        fusedLocationClient.lastLocation.addOnSuccessListener(this) { location ->
            location?.let {
                mosqueViewModel.setUserLocation(it.latitude, it.longitude)
            }
        }

        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 60000)
            .setMinUpdateDistanceMeters(100f)
            .build()

        fusedLocationClient.requestLocationUpdates(locationRequest, object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { loc ->
                    mosqueViewModel.setUserLocation(loc.latitude, loc.longitude)
                }
            }
        }, Looper.getMainLooper())
    }
}
