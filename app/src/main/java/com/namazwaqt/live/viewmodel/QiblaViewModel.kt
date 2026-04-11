package com.namazwaqt.live.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.namazwaqt.live.utils.Constants
import kotlin.math.*

class QiblaViewModel(application: Application) : AndroidViewModel(application) {

    private val _qiblaBearing = MutableLiveData(0f)
    val qiblaBearing: LiveData<Float> = _qiblaBearing

    private val _compassRotation = MutableLiveData(0f)
    val compassRotation: LiveData<Float> = _compassRotation

    fun calculateQiblaBearing(userLat: Double, userLon: Double) {
        val lat1 = Math.toRadians(userLat)
        val lon1 = Math.toRadians(userLon)
        val lat2 = Math.toRadians(Constants.KAABA_LATITUDE)
        val lon2 = Math.toRadians(Constants.KAABA_LONGITUDE)

        val dLon = lon2 - lon1

        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) -
                sin(lat1) * cos(lat2) * cos(dLon)

        var bearing = Math.toDegrees(atan2(y, x))
        bearing = (bearing + 360) % 360

        _qiblaBearing.postValue(bearing.toFloat())
    }

    fun updateCompassRotation(azimuth: Float) {
        _compassRotation.postValue(-azimuth)
    }
}
