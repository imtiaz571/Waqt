package com.namazwaqt.live.viewmodel

import android.app.Application
import android.content.SharedPreferences
import android.os.CountDownTimer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Madhab
import com.namazwaqt.live.model.PrayerTime
import com.namazwaqt.live.repository.PrayerTimesRepository
import com.namazwaqt.live.utils.Constants
import java.text.SimpleDateFormat
import java.util.*

class PrayerTimesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PrayerTimesRepository()
    private val _calculationMethodName = MutableLiveData<String>()
    private val _selectedMadhab = MutableLiveData<Madhab>()
    private var countDownTimer: CountDownTimer? = null

    val prayerTimes: LiveData<List<PrayerTime>>
        get() = repository.prayerTimesLiveData

    val nextPrayer: LiveData<PrayerTime>
        get() = repository.nextPrayerLiveData

    val countdown: LiveData<Long>
        get() = repository.countdownLiveData

    val calculationMethodName: LiveData<String>
        get() = _calculationMethodName

    val isLoading: LiveData<Boolean>
        get() = repository.isLoading

    val selectedMadhab: LiveData<Madhab>
        get() = _selectedMadhab

    init {
        // Load saved calculation method
        val prefs = application.getSharedPreferences(Constants.PREFS_NAME, 0)
        val savedMethod = prefs.getString(Constants.KEY_CALC_METHOD, "Muslim World League") ?: "Muslim World League"
        _calculationMethodName.value = savedMethod

        val savedMadhab = prefs.getString(Constants.KEY_MADHAB, "SHAFI") ?: "SHAFI"
        _selectedMadhab.value = try {
            Madhab.valueOf(savedMadhab)
        } catch (e: Exception) {
            Madhab.SHAFI
        }
    }

    fun loadPrayerTimes(latitude: Double, longitude: Double) {
        val methodName = _calculationMethodName.value ?: return
        if ("Free AI (Jamaat)" == methodName) {
            // Already handled by explicit fetch or fallback.
            return
        }
        val method = repository.getMethodFromString(methodName)
        val madhab = _selectedMadhab.value ?: Madhab.SHAFI
        repository.calculatePrayerTimes(latitude, longitude, method, madhab)
        startCountdownTimer()
    }

    fun loadJamaatTimesFromAI(latitude: Double, longitude: Double, locationName: String) {
        _calculationMethodName.value = "Free AI (Jamaat)"
        val fallbackMethodName = "Muslim World League"
        val fallbackMethod = repository.getMethodFromString(fallbackMethodName)
        val madhab = _selectedMadhab.value ?: Madhab.SHAFI

        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        val dateStr = sdf.format(Date())

        repository.fetchJamaatTimesFromAI(locationName, dateStr, latitude, longitude, fallbackMethod, madhab)
        startCountdownTimer()
    }

    fun setCalculationMethod(methodName: String) {
        _calculationMethodName.value = methodName

        // Save preference
        val prefs = getApplication<Application>().getSharedPreferences(Constants.PREFS_NAME, 0)
        prefs.edit().putString(Constants.KEY_CALC_METHOD, methodName).apply()
    }

    fun setMadhab(madhab: Madhab) {
        _selectedMadhab.value = madhab

        // Save preference
        val prefs = getApplication<Application>().getSharedPreferences(Constants.PREFS_NAME, 0)
        prefs.edit().putString(Constants.KEY_MADHAB, madhab.name).apply()
    }

    fun startCountdownTimer() {
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(24L * 60 * 60 * 1000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                repository.updateCountdown()
            }

            override fun onFinish() {
                // Restart for next day if needed
            }
        }.apply { start() }
    }

    override fun onCleared() {
        super.onCleared()
        countDownTimer?.cancel()
    }
}
