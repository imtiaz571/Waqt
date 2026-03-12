package com.namazwaqt.live.fragments;

import android.content.Intent;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;

import com.namazwaqt.live.R;
import com.namazwaqt.live.activities.DigitalBoardActivity;
import com.namazwaqt.live.activities.MosqueDetailActivity;
import com.namazwaqt.live.adapters.MosqueListAdapter;
import com.namazwaqt.live.models.Mosque;
import com.namazwaqt.live.services.PrayerCalculationService;
import com.namazwaqt.live.utils.GeofenceHelper;
import com.namazwaqt.live.viewmodels.MapViewModel;

import java.util.List;

/**
 * MapFragment — Main screen showing nearby mosques in Sylhet city.
 * 
 * Uses a static location header instead of a live map (no map API required).
 * Mosque cards and bottom sheet details still work normally.
 */
public class MapFragment extends Fragment {

    private static final String TAG = "MapFragment";

    private MapViewModel mapViewModel;
    private PrayerCalculationService prayerService;
    private GeofenceHelper geofenceHelper;

    // Bottom sheet
    private BottomSheetBehavior<View> bottomSheetBehavior;
    private TextView tvBottomMosqueName, tvBottomDistance, tvBottomNextPrayer;
    private Button btnDirections, btnSubscribe, btnDigitalBoard;

    // Mosque card RecyclerView
    private RecyclerView rvMosqueCards;
    private MosqueListAdapter mosqueListAdapter;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mapViewModel = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        prayerService = new PrayerCalculationService();
        geofenceHelper = new GeofenceHelper(requireContext());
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

        // Initialize bottom sheet
        setupBottomSheet(view);

        // Initialize mosque card RecyclerView
        setupMosqueCards(view);

        // Observe ViewModel
        observeViewModel();

        // Load mosques immediately (no need to wait for map)
        mapViewModel.loadNearbyMosques();
    }

    // ==================== Bottom Sheet ====================

    private void setupBottomSheet(View view) {
        View bottomSheet = view.findViewById(R.id.bottom_sheet);
        if (bottomSheet != null) {
            bottomSheetBehavior = BottomSheetBehavior.from(bottomSheet);
            bottomSheetBehavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
            bottomSheetBehavior.setPeekHeight(0);

            tvBottomMosqueName = view.findViewById(R.id.tv_bottom_mosque_name);
            tvBottomDistance = view.findViewById(R.id.tv_bottom_distance);
            tvBottomNextPrayer = view.findViewById(R.id.tv_bottom_next_prayer);
            btnDirections = view.findViewById(R.id.btn_directions);
            btnSubscribe = view.findViewById(R.id.btn_subscribe);
            btnDigitalBoard = view.findViewById(R.id.btn_digital_board);
        }
    }

    private void showMosqueBottomSheet(String mosqueId) {
        List<Mosque> mosques = mapViewModel.getNearbyMosques().getValue();
        if (mosques == null)
            return;

        for (Mosque mosque : mosques) {
            if (mosqueId.equals(mosque.getMosqueId())) {
                mapViewModel.selectMosque(mosque);

                // Update bottom sheet UI
                if (tvBottomMosqueName != null) {
                    tvBottomMosqueName.setText(mosque.getName());
                }
                if (tvBottomDistance != null) {
                    tvBottomDistance.setText(mosque.getFormattedDistance() + " away");
                }
                if (tvBottomNextPrayer != null) {
                    prayerService.calculateForLocation(mosque.getLatitude(), mosque.getLongitude());
                    String nextPrayer = prayerService.getNextPrayerName();
                    String countdown = prayerService.getShortCountdown();
                    tvBottomNextPrayer.setText(nextPrayer + " in " + countdown);
                }

                // Button listeners
                if (btnDirections != null) {
                    btnDirections.setOnClickListener(v -> openDirections(mosque));
                }
                if (btnDigitalBoard != null) {
                    btnDigitalBoard.setOnClickListener(v -> {
                        Intent intent = new Intent(requireContext(), DigitalBoardActivity.class);
                        intent.putExtra("mosqueId", mosque.getMosqueId());
                        startActivity(intent);
                    });
                }

                // Show bottom sheet
                if (bottomSheetBehavior != null) {
                    bottomSheetBehavior.setPeekHeight(400);
                    bottomSheetBehavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                }

                break;
            }
        }
    }

    // ==================== Mosque Cards ====================

    private void setupMosqueCards(View view) {
        rvMosqueCards = view.findViewById(R.id.rv_mosque_cards);
        if (rvMosqueCards != null) {
            mosqueListAdapter = new MosqueListAdapter(mosque -> {
                // On card click, show bottom sheet with details
                showMosqueBottomSheet(mosque.getMosqueId());
            });
            rvMosqueCards.setLayoutManager(
                    new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
            rvMosqueCards.setAdapter(mosqueListAdapter);
        }
    }

    // ==================== ViewModel Observers ====================

    private void observeViewModel() {
        // Observe user location
        mapViewModel.getUserLocation().observe(getViewLifecycleOwner(), location -> {
            if (location != null) {
                mapViewModel.onLocationChanged(location);

                // Calculate prayer times for user's location
                prayerService.calculateForLocation(location);
            }
        });

        // Observe nearby mosques
        mapViewModel.getNearbyMosques().observe(getViewLifecycleOwner(), mosques -> {
            if (mosques != null) {
                if (mosqueListAdapter != null) {
                    mosqueListAdapter.setMosques(mosques);
                }
                // Update geofences
                Location location = mapViewModel.getUserLocation().getValue();
                if (location != null) {
                    List<Mosque> nearest = GeofenceHelper.getNearestMosques(mosques, location, 10);
                    geofenceHelper.registerGeofences(nearest);
                }
            }
        });
    }

    // ==================== Public Methods ====================

    /**
     * Centers on user location — no-op without a map, kept for API compatibility.
     */
    public void centerOnUserLocation() {
        // No map to center — this is a no-op in static mode
    }

    /**
     * Called when location permission is granted — no-op without a map.
     */
    public void onLocationPermissionGranted() {
        // No map to configure — this is a no-op in static mode
    }

    // ==================== Helpers ====================

    private void openDirections(Mosque mosque) {
        try {
            // Try to open in any available navigation app
            String uri = "geo:" + mosque.getLatitude() + "," + mosque.getLongitude() +
                    "?q=" + mosque.getLatitude() + "," + mosque.getLongitude() +
                    "(" + android.net.Uri.encode(mosque.getName()) + ")";
            Intent intent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(uri));
            startActivity(intent);
        } catch (Exception e) {
            // Fallback to web maps
            String url = "https://www.google.com/maps/dir/?api=1&destination=" +
                    mosque.getLatitude() + "," + mosque.getLongitude();
            Intent intent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url));
            startActivity(intent);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        geofenceHelper.removeAllGeofences();
    }
}
