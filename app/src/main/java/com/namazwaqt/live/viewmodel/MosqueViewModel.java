package com.namazwaqt.live.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import androidx.lifecycle.MutableLiveData;
import com.namazwaqt.live.model.Mosque;
import com.namazwaqt.live.repository.MosqueRepository;
import com.namazwaqt.live.utils.Constants;
import org.osmdroid.util.GeoPoint;
import java.util.List;

public class MosqueViewModel extends AndroidViewModel {

    private final MosqueRepository repository;
    private final MutableLiveData<GeoPoint> userLocation = new MutableLiveData<>();
    private GeoPoint lastFetchedLocation;

    public MosqueViewModel(@NonNull Application application) {
        super(application);
        repository = new MosqueRepository();
    }

    public LiveData<List<Mosque>> getMosques() {
        return repository.getMosques();
    }

    public LiveData<Boolean> getIsLoading() {
        return repository.getIsLoading();
    }

    public LiveData<String> getErrorMessage() {
        return repository.getErrorMessage();
    }

    public LiveData<GeoPoint> getUserLocation() {
        return userLocation;
    }

    public void setUserLocation(double lat, double lon) {
        GeoPoint point = new GeoPoint(lat, lon);
        userLocation.postValue(point);

        // Optimization: Only refetch if the user has moved more than 500 meters 
        // OR if we haven't fetched anything yet.
        if (lastFetchedLocation == null || 
            MosqueRepository.calculateDistance(lat, lon, 
                lastFetchedLocation.getLatitude(), lastFetchedLocation.getLongitude()) > 500) {
            
            lastFetchedLocation = point;
            loadNearbyMosques(lat, lon);
        }
    }

    public void loadNearbyMosques(double latitude, double longitude) {
        repository.fetchNearbyMosques(latitude, longitude, Constants.MOSQUE_SEARCH_RADIUS);
    }
}
