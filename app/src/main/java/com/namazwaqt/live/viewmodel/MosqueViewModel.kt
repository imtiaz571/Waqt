package com.namazwaqt.live.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.namazwaqt.live.model.Mosque
import com.namazwaqt.live.repository.MosqueRepository
import com.namazwaqt.live.utils.Constants
import org.osmdroid.util.GeoPoint

class MosqueViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MosqueRepository()
    private val _userLocation = MutableLiveData<GeoPoint>()
    val userLocation: LiveData<GeoPoint> = _userLocation
    
    private var lastFetchedLocation: GeoPoint? = null

    val mosques: LiveData<List<Mosque>>
        get() = repository.mosquesLiveData

    val isLoading: LiveData<Boolean>
        get() = repository.isLoading

    val errorMessage: LiveData<String?>
        get() = repository.errorMessage

    fun setUserLocation(lat: Double, lon: Double) {
        val point = GeoPoint(lat, lon)
        _userLocation.postValue(point)

        // Optimization: Only refetch if the user has moved more than 500 meters 
        // OR if we haven't fetched anything yet.
        val lastLocation = lastFetchedLocation
        if (lastLocation == null || 
            MosqueRepository.calculateDistance(lat, lon, 
                lastLocation.latitude, lastLocation.longitude) > 500) {
            
            lastFetchedLocation = point
            loadNearbyMosques(lat, lon)
        }
    }

    fun loadNearbyMosques(latitude: Double, longitude: Double) {
        repository.fetchNearbyMosques(latitude, longitude, Constants.MOSQUE_SEARCH_RADIUS)
    }
}
