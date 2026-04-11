package com.namazwaqt.live.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.namazwaqt.live.utils.Constants;

public class QiblaViewModel extends AndroidViewModel {

    private final MutableLiveData<Float> qiblaBearing = new MutableLiveData<>(0f);
    private final MutableLiveData<Float> compassRotation = new MutableLiveData<>(0f);

    public QiblaViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<Float> getQiblaBearing() {
        return qiblaBearing;
    }

    public LiveData<Float> getCompassRotation() {
        return compassRotation;
    }

    public void calculateQiblaBearing(double userLat, double userLon) {
        double lat1 = Math.toRadians(userLat);
        double lon1 = Math.toRadians(userLon);
        double lat2 = Math.toRadians(Constants.KAABA_LATITUDE);
        double lon2 = Math.toRadians(Constants.KAABA_LONGITUDE);

        double dLon = lon2 - lon1;

        double y = Math.sin(dLon) * Math.cos(lat2);
        double x = Math.cos(lat1) * Math.sin(lat2) -
                Math.sin(lat1) * Math.cos(lat2) * Math.cos(dLon);

        double bearing = Math.toDegrees(Math.atan2(y, x));
        bearing = (bearing + 360) % 360;

        qiblaBearing.postValue((float) bearing);
    }

    public void updateCompassRotation(float azimuth) {
        compassRotation.postValue(-azimuth);
    }
}
