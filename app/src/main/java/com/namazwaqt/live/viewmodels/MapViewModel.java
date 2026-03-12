package com.namazwaqt.live.viewmodels;

import android.app.Application;
import android.location.Location;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.namazwaqt.live.models.Mosque;
import com.namazwaqt.live.services.FirestoreService;
import com.namazwaqt.live.services.LocationService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * MapViewModel — ViewModel for the map screen.
 * 
 * Manages:
 * - User's current location (from LocationService)
 * - List of nearby mosques (from Firestore)
 * - Search radius filter
 * - Selected mosque for bottom sheet
 * 
 * Uses MVVM pattern with LiveData for reactive UI updates.
 */
public class MapViewModel extends AndroidViewModel {

    private static final String TAG = "MapViewModel";

    // LiveData for user location
    private final LiveData<Location> userLocation;

    // LiveData for mosque list
    private final MutableLiveData<List<Mosque>> nearbyMosques;
    private final MutableLiveData<List<Mosque>> filteredMosques;

    // LiveData for selected mosque (bottom sheet)
    private final MutableLiveData<Mosque> selectedMosque;

    // LiveData for search radius
    private final MutableLiveData<Integer> searchRadiusKm;

    // LiveData for loading and error states
    private final MutableLiveData<Boolean> isLoading;
    private final MutableLiveData<String> errorMessage;

    // Firestore service
    private final FirestoreService firestoreService;

    // All loaded mosques (before filtering)
    private List<Mosque> allMosques;

    // Firestore listener key
    private String mosquesListenerKey;

    // ==================== Constructor ====================

    public MapViewModel(@NonNull Application application) {
        super(application);

        // Initialize LiveData
        userLocation = LocationService.getLocationLiveData();
        nearbyMosques = new MutableLiveData<>(new ArrayList<>());
        filteredMosques = new MutableLiveData<>(new ArrayList<>());
        selectedMosque = new MutableLiveData<>();
        searchRadiusKm = new MutableLiveData<>(5); // Default 5km radius
        isLoading = new MutableLiveData<>(false);
        errorMessage = new MutableLiveData<>();

        // Initialize services
        firestoreService = FirestoreService.getInstance();
        allMosques = new ArrayList<>();
    }

    // ==================== LiveData Getters ====================

    public LiveData<Location> getUserLocation() {
        return userLocation;
    }

    public LiveData<List<Mosque>> getNearbyMosques() {
        return nearbyMosques;
    }

    public LiveData<List<Mosque>> getFilteredMosques() {
        return filteredMosques;
    }

    public LiveData<Mosque> getSelectedMosque() {
        return selectedMosque;
    }

    public LiveData<Integer> getSearchRadiusKm() {
        return searchRadiusKm;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    // ==================== Data Loading ====================

    /**
     * Loads nearby mosques from Firestore using a real-time listener.
     * Mosques are updated automatically when data changes.
     */
    public void loadNearbyMosques() {
        isLoading.setValue(true);

        // Remove existing listener if any
        if (mosquesListenerKey != null) {
            firestoreService.removeListener(mosquesListenerKey);
        }

        // Add real-time listener for all mosques
        mosquesListenerKey = firestoreService.addAllMosquesListener(
                new FirestoreService.OnMosquesRealtimeListener() {
                    @Override
                    public void onMosquesUpdated(List<Mosque> mosques) {
                        allMosques = mosques;
                        updateMosqueDistances();
                        filterByRadius();
                        isLoading.setValue(false);
                    }

                    @Override
                    public void onError(Exception e) {
                        errorMessage.setValue(e.getMessage());
                        isLoading.setValue(false);
                    }
                });
    }

    /**
     * Calculates and updates the distance from the user for each mosque.
     */
    private void updateMosqueDistances() {
        Location location = userLocation.getValue();
        if (location == null || allMosques == null)
            return;

        for (Mosque mosque : allMosques) {
            float[] results = new float[1];
            Location.distanceBetween(
                    location.getLatitude(), location.getLongitude(),
                    mosque.getLatitude(), mosque.getLongitude(),
                    results);
            mosque.setDistanceFromUser(results[0]);
        }

        // Sort by distance
        Collections.sort(allMosques, (a, b) -> Float.compare(a.getDistanceFromUser(), b.getDistanceFromUser()));
    }

    /**
     * Filters the mosque list by the current search radius.
     */
    public void filterByRadius() {
        Integer radius = searchRadiusKm.getValue();
        if (radius == null)
            radius = 5;

        float radiusMeters = radius * 1000f;

        List<Mosque> filtered = new ArrayList<>();
        for (Mosque mosque : allMosques) {
            if (mosque.getDistanceFromUser() <= radiusMeters) {
                filtered.add(mosque);
            }
        }

        filteredMosques.setValue(filtered);
        nearbyMosques.setValue(filtered);
    }

    // ==================== Actions ====================

    /**
     * Sets the search radius in kilometers and re-filters.
     * 
     * @param radiusKm Radius in km (1, 3, 5, or 10)
     */
    public void setSearchRadius(int radiusKm) {
        searchRadiusKm.setValue(radiusKm);
        updateMosqueDistances();
        filterByRadius();
    }

    /**
     * Selects a mosque to display in the bottom sheet.
     * 
     * @param mosque The selected mosque
     */
    public void selectMosque(Mosque mosque) {
        selectedMosque.setValue(mosque);
    }

    /**
     * Clears the selected mosque (closes bottom sheet).
     */
    public void clearSelection() {
        selectedMosque.setValue(null);
    }

    /**
     * Refreshes mosque distances using the latest location.
     * Call this when user location changes.
     */
    public void onLocationChanged(Location location) {
        if (location != null && !allMosques.isEmpty()) {
            updateMosqueDistances();
            filterByRadius();
        }
    }

    // ==================== Cleanup ====================

    @Override
    protected void onCleared() {
        super.onCleared();
        // Remove Firestore listeners
        if (mosquesListenerKey != null) {
            firestoreService.removeListener(mosquesListenerKey);
        }
    }
}
