package com.namazwaqt.live.ui.map;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.namazwaqt.live.R;
import com.namazwaqt.live.model.Mosque;
import com.namazwaqt.live.ui.register.RegisterMosqueActivity;
import com.namazwaqt.live.utils.Constants;
import com.namazwaqt.live.viewmodel.MosqueViewModel;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.util.ArrayList;
import java.util.List;

public class MapFragment extends Fragment {

    private MosqueViewModel viewModel;
    private MapView mapView;
    private IMapController mapController;
    private MyLocationNewOverlay locationOverlay;
    private RecyclerView recyclerView;
    private MosqueListAdapter adapter;
    private ProgressBar progressBar;
    private TextView textEmpty;
    private FusedLocationProviderClient fusedLocationClient;
    private boolean isMapView = true;
    private GeoPoint userLocationGeoPoint;
    private Mosque selectedMosque;
    private FloatingActionButton fabDirections;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Optimization: Switch to shared activity-level ViewModel
        viewModel = new ViewModelProvider(requireActivity()).get(MosqueViewModel.class);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
        
        // Initialize osmdroid configuration
        Context ctx = requireActivity().getApplicationContext();
        SharedPreferences prefs = ctx.getSharedPreferences("osmdroid", Context.MODE_PRIVATE);
        Configuration.getInstance().load(ctx, prefs);
        Configuration.getInstance().setUserAgentValue(ctx.getPackageName());

        // Fix for Android 10+ storage issues to prevent map freezing
        java.io.File basePath = new java.io.File(ctx.getCacheDir().getAbsolutePath(), "osmdroid");
        basePath.mkdirs();
        Configuration.getInstance().setOsmdroidBasePath(basePath);
        java.io.File tileCache = new java.io.File(basePath.getAbsolutePath(), "tile");
        tileCache.mkdirs();
        Configuration.getInstance().setOsmdroidTileCache(tileCache);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_map, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mapView = view.findViewById(R.id.map_view);
        recyclerView = view.findViewById(R.id.recycler_mosques);
        progressBar = view.findViewById(R.id.progress_bar);
        textEmpty = view.findViewById(R.id.text_empty);

        FloatingActionButton fabRegister = view.findViewById(R.id.fab_register);
        FloatingActionButton fabMyLocation = view.findViewById(R.id.fab_my_location);
        fabDirections = view.findViewById(R.id.fab_directions);
        MaterialButtonToggleGroup toggleView = view.findViewById(R.id.toggle_view);
        
        View cardRetry = view.findViewById(R.id.card_retry);
        MaterialButton btnRetry = view.findViewById(R.id.btn_retry);
        btnRetry.setOnClickListener(v -> fetchLocationAndLoad());

        // Setup OSMDroid map
        mapView.setClickable(true);
        mapView.setFocusable(true);
        mapView.setFocusableInTouchMode(true);
        mapView.setMultiTouchControls(true);
        mapController = mapView.getController();
        mapController.setZoom(14.0);
        
        // Fallback center point in case location is delayed
        GeoPoint fallbackPoint = new GeoPoint(21.4225, 39.8262); // Makkah
        mapController.setCenter(fallbackPoint);
        
        // Custom Tile Source for Google Maps (XYZ)
        OnlineTileSourceBase googleTiles = new OnlineTileSourceBase(
                "Google", 
                0, 
                22, 
                256, 
                "", 
                new String[]{"https://mt1.google.com/vt/lyrs=m&x={x}&y={y}&z={z}"}
        ) {
            @Override
            public String getTileURLString(long pMapTileIndex) {
                return getBaseUrl()
                        .replace("{x}", org.osmdroid.util.MapTileIndex.getX(pMapTileIndex) + "")
                        .replace("{y}", org.osmdroid.util.MapTileIndex.getY(pMapTileIndex) + "")
                        .replace("{z}", org.osmdroid.util.MapTileIndex.getZoom(pMapTileIndex) + "");
            }
        };
        mapView.setTileSource(googleTiles);

        // Location overlay
        locationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(requireContext()), mapView);
        locationOverlay.enableMyLocation();
        mapView.getOverlays().add(locationOverlay);

        // Setup list view
        adapter = new MosqueListAdapter();
        adapter.setOnMosqueClickListener(new MosqueListAdapter.OnMosqueClickListener() {
            @Override
            public void onMosqueClick(Mosque mosque) {
                // Focus map on this mosque
                if (mapController != null) {
                    GeoPoint mosquePoint = new GeoPoint(mosque.getLatitude(), mosque.getLongitude());
                    mapController.animateTo(mosquePoint, 16.0, 1000L);
                    isMapView = true;
                    mapView.setVisibility(View.VISIBLE);
                    recyclerView.setVisibility(View.GONE);
                    toggleView.check(R.id.btn_map_view);
                }
            }

            @Override
            public void onJamaatTimeClick(Mosque mosque) {
                showJamaatTimesDialog(mosque);
            }
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        // Toggle Map/List
        toggleView.check(R.id.btn_map_view);
        toggleView.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btn_map_view) {
                    showMapView(toggleView);
                } else if (checkedId == R.id.btn_list_view) {
                    showListView(toggleView);
                }
            }
        });

        // Ensure we start in Map View every time the view is created or returned to
        showMapView(toggleView);

        // FAB: Register Mosque
        fabRegister.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), RegisterMosqueActivity.class));
        });

        // FAB: My Location
        fabMyLocation.setOnClickListener(v -> {
            if (userLocationGeoPoint != null && mapController != null) {
                mapController.animateTo(userLocationGeoPoint, 16.0, 1000L);
            } else {
                fetchLocationAndLoad();
            }
        });

        // FAB: Directions
        fabDirections.setOnClickListener(v -> {
            if (selectedMosque != null) {
                openNavigation(selectedMosque);
            }
        });

        // Observe data
        viewModel.getMosques().observe(getViewLifecycleOwner(), mosques -> {
            if (mosques == null) return;
            adapter.submitList(new ArrayList<>(mosques));
            textEmpty.setVisibility(mosques.isEmpty() ? View.VISIBLE : View.GONE);
            addMarkersToMap(mosques);
        });

        viewModel.getIsLoading().observe(getViewLifecycleOwner(), loading -> {
            progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
            if (loading) {
                cardRetry.setVisibility(View.GONE);
                textEmpty.setVisibility(View.GONE);
            }
        });

        viewModel.getErrorMessage().observe(getViewLifecycleOwner(), error -> {
            boolean hasError = error != null && !error.isEmpty();
            textEmpty.setVisibility(hasError ? View.VISIBLE : View.GONE);
            cardRetry.setVisibility(hasError ? View.VISIBLE : View.GONE);
            if (hasError) {
                textEmpty.setText(error);
            }
        });

        // Observe central location from Activity
        viewModel.getUserLocation().observe(getViewLifecycleOwner(), geoPoint -> {
            if (geoPoint != null) {
                userLocationGeoPoint = geoPoint;
                if (mapController != null && isMapView) {
                    mapController.setCenter(geoPoint);
                }
            }
        });
    }

    private void fetchLocationAndLoad() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null) {
                    viewModel.setUserLocation(location.getLatitude(), location.getLongitude());
                }
            });
        }
    }

    private void addMarkersToMap(List<Mosque> mosques) {
        if (mapView == null) return;
        
        // Clear previous markers
        mapView.getOverlays().removeIf(overlay -> overlay instanceof Marker);

        // Map click listener to deselect marker (once)
        mapView.getOverlays().add(new org.osmdroid.views.overlay.Overlay() {
            @Override
            public boolean onSingleTapConfirmed(android.view.MotionEvent e, MapView mapView) {
                selectedMosque = null;
                fabDirections.setVisibility(View.GONE);
                return false;
            }
        });

        Drawable icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_map_marker);

        for (Mosque mosque : mosques) {
            GeoPoint position = new GeoPoint(mosque.getLatitude(), mosque.getLongitude());
            
            StringBuilder snippetStr = new StringBuilder(mosque.getFormattedDistance() + " (straight-line)");
            if (mosque.getFajrJamaat() != null && !mosque.getFajrJamaat().isEmpty()) snippetStr.append("\nFajr: ").append(mosque.getFajrJamaat());
            if (mosque.getDhuhrJamaat() != null && !mosque.getDhuhrJamaat().isEmpty()) snippetStr.append("\nDhuhr: ").append(mosque.getDhuhrJamaat());
            if (mosque.getAsrJamaat() != null && !mosque.getAsrJamaat().isEmpty()) snippetStr.append("\nAsr: ").append(mosque.getAsrJamaat());
            if (mosque.getMaghribJamaat() != null && !mosque.getMaghribJamaat().isEmpty()) snippetStr.append("\nMaghrib: ").append(mosque.getMaghribJamaat());
            if (mosque.getIshaJamaat() != null && !mosque.getIshaJamaat().isEmpty()) snippetStr.append("\nIsha: ").append(mosque.getIshaJamaat());
            if (mosque.getJummahJamaat() != null && !mosque.getJummahJamaat().isEmpty()) snippetStr.append("\nJummah: ").append(mosque.getJummahJamaat());

            Marker marker = new Marker(mapView);
            marker.setPosition(position);
            marker.setTitle(mosque.getName());
            marker.setSnippet(snippetStr.toString());
            
            if (icon != null) {
                marker.setIcon(icon);
            }
            
            marker.setOnMarkerClickListener((m, mapView) -> {
                m.showInfoWindow();
                selectedMosque = mosque;
                fabDirections.setVisibility(View.VISIBLE);
                return true; // event consumed
            });

            mapView.getOverlays().add(marker);
        }
        
        mapView.invalidate(); // Refresh map to show markers
    }

    private void showJamaatTimesDialog(Mosque mosque) {
        StringBuilder sb = new StringBuilder();
        boolean hasTimes = false;

        if (mosque.getFajrJamaat() != null && !mosque.getFajrJamaat().isEmpty()) {
            sb.append("Fajr: ").append(mosque.getFajrJamaat()).append("\n");
            hasTimes = true;
        }
        if (mosque.getDhuhrJamaat() != null && !mosque.getDhuhrJamaat().isEmpty()) {
            sb.append("Dhuhr: ").append(mosque.getDhuhrJamaat()).append("\n");
            hasTimes = true;
        }
        if (mosque.getAsrJamaat() != null && !mosque.getAsrJamaat().isEmpty()) {
            sb.append("Asr: ").append(mosque.getAsrJamaat()).append("\n");
            hasTimes = true;
        }
        if (mosque.getMaghribJamaat() != null && !mosque.getMaghribJamaat().isEmpty()) {
            sb.append("Maghrib: ").append(mosque.getMaghribJamaat()).append("\n");
            hasTimes = true;
        }
        if (mosque.getIshaJamaat() != null && !mosque.getIshaJamaat().isEmpty()) {
            sb.append("Isha: ").append(mosque.getIshaJamaat()).append("\n");
            hasTimes = true;
        }
        if (mosque.getJummahJamaat() != null && !mosque.getJummahJamaat().isEmpty()) {
            sb.append("Jummah: ").append(mosque.getJummahJamaat()).append("\n");
            hasTimes = true;
        }

        if (!hasTimes) {
            sb.append("Specific Jamaat times have not been registered for this public mosque yet.");
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(mosque.getName() + " Jamaat Times")
                .setMessage(sb.toString().trim())
                .setPositiveButton("Close", null)
                .show();
    }

    private void openNavigation(Mosque mosque) {
        String uri = String.format(java.util.Locale.ENGLISH, "google.navigation:q=%f,%f", 
                mosque.getLatitude(), mosque.getLongitude());
        Intent mapIntent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(uri));
        mapIntent.setPackage("com.google.android.apps.maps");
        if (mapIntent.resolveActivity(requireContext().getPackageManager()) != null) {
            startActivity(mapIntent);
        } else {
            // Fallback: Open in any available map app
            Intent fallbackIntent = new Intent(Intent.ACTION_VIEW, 
                    android.net.Uri.parse("geo:0,0?q=" + mosque.getLatitude() + "," + mosque.getLongitude()));
            startActivity(fallbackIntent);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        View view = getView();
        if (view != null) {
            MaterialButtonToggleGroup toggleView = view.findViewById(R.id.toggle_view);
            showMapView(toggleView);
        }
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }

    private void showMapView(MaterialButtonToggleGroup toggleView) {
        if (mapView == null || recyclerView == null) return;
        isMapView = true;
        mapView.setVisibility(View.VISIBLE);
        recyclerView.setVisibility(View.GONE);
        if (toggleView != null) {
            toggleView.check(R.id.btn_map_view);
        }
    }

    private void showListView(MaterialButtonToggleGroup toggleView) {
        isMapView = false;
        mapView.setVisibility(View.GONE);
        recyclerView.setVisibility(View.VISIBLE);
        if (toggleView != null) {
            toggleView.check(R.id.btn_list_view);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        if (requestCode == Constants.REQUEST_LOCATION_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchLocationAndLoad();
                if (locationOverlay != null) {
                    locationOverlay.enableMyLocation();
                }
            }
        }
    }
}
