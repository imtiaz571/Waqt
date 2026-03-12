package com.namazwaqt.live.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.search.SearchBar;
import com.google.firebase.auth.FirebaseAuth;

import com.namazwaqt.live.R;
import com.namazwaqt.live.fragments.MapFragment;
import com.namazwaqt.live.fragments.SettingsFragment;
import com.namazwaqt.live.services.LocationService;
import com.namazwaqt.live.viewmodels.MapViewModel;

/**
 * MainActivity — Main screen hosting MapFragment, search bar, FABs,
 * and bottom navigation. Built like Google Maps with a mosque focus.
 */
public class MainActivity extends AppCompatActivity {

    private static final int LOCATION_PERMISSION_REQUEST = 2001;
    private static final int BACKGROUND_LOCATION_REQUEST = 2002;

    private MapViewModel mapViewModel;

    // Views
    private FloatingActionButton fabMyLocation, fabQibla, fabRadius;
    private ImageButton btnProfile;
    private View searchBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize ViewModel
        mapViewModel = new ViewModelProvider(this).get(MapViewModel.class);

        // Initialize views
        initViews();

        // Setup listeners
        setupListeners();

        // Check permissions and start location service
        checkAndRequestPermissions();

        // Load the map fragment
        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new MapFragment())
                    .commit();
        }

        // Request notification permission (Android 13+)
        requestNotificationPermission();
    }

    private void initViews() {
        fabMyLocation = findViewById(R.id.fab_my_location);
        fabQibla = findViewById(R.id.fab_qibla);
        fabRadius = findViewById(R.id.fab_radius);
        btnProfile = findViewById(R.id.btn_profile);
        searchBar = findViewById(R.id.search_bar);
    }

    private void setupListeners() {
        // My Location FAB
        fabMyLocation.setOnClickListener(v -> {
            // Tell MapFragment to center on user's location
            MapFragment mapFragment = getMapFragment();
            if (mapFragment != null) {
                mapFragment.centerOnUserLocation();
            }
        });

        // Qibla FAB
        fabQibla.setOnClickListener(v -> {
            startActivity(new Intent(this, QiblaActivity.class));
        });

        // Radius filter FAB
        fabRadius.setOnClickListener(v -> showRadiusMenu(v));

        // Profile button
        btnProfile.setOnClickListener(v -> showProfileMenu(v));

        // Search bar
        if (searchBar != null) {
            searchBar.setOnClickListener(v -> {
                // Open search functionality
                Toast.makeText(this, "Search mosques...", Toast.LENGTH_SHORT).show();
            });
        }
    }

    /**
     * Shows the radius filter popup menu.
     */
    private void showRadiusMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, "1 km");
        popup.getMenu().add(0, 3, 1, "3 km");
        popup.getMenu().add(0, 5, 2, "5 km");
        popup.getMenu().add(0, 10, 3, "10 km");

        popup.setOnMenuItemClickListener(item -> {
            int radius = item.getItemId();
            mapViewModel.setSearchRadius(radius);
            Toast.makeText(this, "Radius: " + radius + " km", Toast.LENGTH_SHORT).show();
            return true;
        });

        popup.show();
    }

    /**
     * Shows the profile/settings popup menu.
     */
    private void showProfileMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, "Settings");
        popup.getMenu().add(0, 2, 1, "Admin Dashboard");
        popup.getMenu().add(0, 3, 2, "Sign Out");

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1:
                    // Open Settings
                    getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container, new SettingsFragment())
                            .addToBackStack(null)
                            .commit();
                    return true;
                case 2:
                    // Open Admin Dashboard
                    startActivity(new Intent(this, AdminDashboardActivity.class));
                    return true;
                case 3:
                    // Sign out
                    FirebaseAuth.getInstance().signOut();
                    startActivity(new Intent(this, AuthActivity.class));
                    finish();
                    return true;
            }
            return false;
        });

        popup.show();
    }

    /**
     * Gets the currently displayed MapFragment.
     */
    private MapFragment getMapFragment() {
        return (MapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.fragment_container);
    }

    // ==================== Permissions ====================

    private void checkAndRequestPermissions() {
        if (ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[] {
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                    },
                    LOCATION_PERMISSION_REQUEST);
        } else {
            startLocationService();
            requestBackgroundLocationPermission();
        }
    }

    private void requestBackgroundLocationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[] { Manifest.permission.ACCESS_BACKGROUND_LOCATION },
                        BACKGROUND_LOCATION_REQUEST);
            }
        }
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this,
                    Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this,
                        new String[] { Manifest.permission.POST_NOTIFICATIONS }, 3001);
            }
        }
    }

    private void startLocationService() {
        Intent serviceIntent = new Intent(this, LocationService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                startLocationService();
                requestBackgroundLocationPermission();
                // Refresh map fragment
                MapFragment mapFragment = getMapFragment();
                if (mapFragment != null) {
                    mapFragment.onLocationPermissionGranted();
                }
            } else {
                Toast.makeText(this, R.string.location_permission_message, Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Stop location service when app is closed
        stopService(new Intent(this, LocationService.class));
    }
}
