package com.namazwaqt.live.viewmodel;

import android.app.Application;
import android.content.SharedPreferences;
import android.os.CountDownTimer;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.batoulapps.adhan.CalculationMethod;
import com.batoulapps.adhan.Madhab;
import com.namazwaqt.live.model.PrayerTime;
import com.namazwaqt.live.repository.PrayerTimesRepository;
import com.namazwaqt.live.utils.Constants;

import java.util.List;

public class PrayerTimesViewModel extends AndroidViewModel {

    private final PrayerTimesRepository repository;
    private final MutableLiveData<String> calculationMethodName = new MutableLiveData<>("Muslim World League");
    private final MutableLiveData<Madhab> selectedMadhab = new MutableLiveData<>(Madhab.SHAFI);
    private CountDownTimer countDownTimer;

    public PrayerTimesViewModel(@NonNull Application application) {
        super(application);
        repository = new PrayerTimesRepository();

        // Load saved calculation method
        SharedPreferences prefs = application.getSharedPreferences(Constants.PREFS_NAME, 0);
        String savedMethod = prefs.getString(Constants.KEY_CALC_METHOD, "Muslim World League");
        calculationMethodName.setValue(savedMethod);

        String savedMadhab = prefs.getString(Constants.KEY_MADHAB, "SHAFI");
        selectedMadhab.setValue(Madhab.valueOf(savedMadhab));
    }

    public LiveData<List<PrayerTime>> getPrayerTimes() {
        return repository.getPrayerTimes();
    }

    public LiveData<PrayerTime> getNextPrayer() {
        return repository.getNextPrayer();
    }

    public LiveData<Long> getCountdown() {
        return repository.getCountdown();
    }

    public LiveData<String> getCalculationMethodName() {
        return calculationMethodName;
    }

    public LiveData<Boolean> getIsLoading() {
        return repository.getIsLoading();
    }

    public LiveData<Madhab> getSelectedMadhab() {
        return selectedMadhab;
    }

    public void loadPrayerTimes(double latitude, double longitude) {
        String methodName = calculationMethodName.getValue();
        if ("Free AI (Jamaat)".equals(methodName)) {
            // Already handled by explicit fetch or fallback.
            return;
        }
        CalculationMethod method = repository.getMethodFromString(methodName);
        Madhab madhab = selectedMadhab.getValue();
        repository.calculatePrayerTimes(latitude, longitude, method, madhab);
        startCountdownTimer();
    }

    public void loadJamaatTimesFromAI(double latitude, double longitude, String locationName) {
        calculationMethodName.setValue("Free AI (Jamaat)");
        String fallbackMethodName = "Muslim World League";
        CalculationMethod fallbackMethod = repository.getMethodFromString(fallbackMethodName);
        Madhab madhab = selectedMadhab.getValue();

        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ENGLISH);
        String dateStr = sdf.format(new java.util.Date());

        repository.fetchJamaatTimesFromAI(locationName, dateStr, latitude, longitude, fallbackMethod, madhab);
        startCountdownTimer();
    }

    public void setCalculationMethod(String methodName) {
        calculationMethodName.setValue(methodName);

        // Save preference
        SharedPreferences prefs = getApplication().getSharedPreferences(Constants.PREFS_NAME, 0);
        prefs.edit().putString(Constants.KEY_CALC_METHOD, methodName).apply();
    }

    public void setMadhab(Madhab madhab) {
        selectedMadhab.setValue(madhab);

        // Save preference
        SharedPreferences prefs = getApplication().getSharedPreferences(Constants.PREFS_NAME, 0);
        prefs.edit().putString(Constants.KEY_MADHAB, madhab.name()).apply();
    }

    public void startCountdownTimer() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
        countDownTimer = new CountDownTimer(24 * 60 * 60 * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                repository.updateCountdown();
            }

            @Override
            public void onFinish() {
                // Restart for next day
            }
        };
        countDownTimer.start();
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (countDownTimer != null) {
            countDownTimer.cancel();
        }
    }
}
