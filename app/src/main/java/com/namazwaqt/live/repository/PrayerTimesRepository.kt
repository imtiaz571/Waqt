package com.namazwaqt.live.repository

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.batoulapps.adhan.*
import com.batoulapps.adhan.data.DateComponents
import com.namazwaqt.live.api.NvidiaApiService
import com.namazwaqt.live.api.NvidiaRequest
import com.namazwaqt.live.api.NvidiaResponse
import com.namazwaqt.live.model.PrayerTime
import com.namazwaqt.live.utils.Constants
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

class PrayerTimesRepository {

    private val _prayerTimesLiveData = MutableLiveData<List<PrayerTime>>()
    val prayerTimesLiveData: LiveData<List<PrayerTime>> = _prayerTimesLiveData

    private val _nextPrayerLiveData = MutableLiveData<PrayerTime>()
    val nextPrayerLiveData: LiveData<PrayerTime> = _nextPrayerLiveData

    private val _countdownLiveData = MutableLiveData<Long>()
    val countdownLiveData: LiveData<Long> = _countdownLiveData

    private val _isLoadingLiveData = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoadingLiveData

    private var prayerTimes: PrayerTimes? = null
    private val timeFormat = SimpleDateFormat("hh:mm a", Locale.ENGLISH)

    fun calculatePrayerTimesList(
        latitude: Double,
        longitude: Double,
        method: CalculationMethod,
        madhab: Madhab
    ): List<PrayerTime> {
        Log.i("PrayerTimes", "Calculating for: $latitude, $longitude using method: ${method.name} and madhab: ${madhab.name}")
        return try {
            val coordinates = Coordinates(latitude, longitude)
            val dateComponents = DateComponents.from(Date())
            val params = method.parameters.apply {
                this.madhab = madhab
            }

            val pt = PrayerTimes(coordinates, dateComponents, params)
            prayerTimes = pt

            val times = mutableListOf<PrayerTime>().apply {
                add(createPrayerTime("Fajr", pt.fajr))
                add(createPrayerTime("Sunrise", pt.sunrise))
                add(createPrayerTime("Dhuhr", pt.dhuhr))
                add(createPrayerTime("Asr", pt.asr))
                add(createPrayerTime("Maghrib", pt.maghrib))
                add(createPrayerTime("Isha", pt.isha))
            }

            val now = System.currentTimeMillis()
            var nextPrayer: PrayerTime? = null

            for (time in times) {
                if (time.timeInMillis > now) {
                    time.isNext = true
                    nextPrayer = time
                    break
                }
            }

            // If no next prayer today, next is Fajr tomorrow
            if (nextPrayer == null && times.isNotEmpty()) {
                nextPrayer = times[0].apply { isNext = true }
            }

            nextPrayer?.let {
                _nextPrayerLiveData.postValue(it)
            }

            Log.i("PrayerTimes", "Calculation successful, 6 times found")
            times
        } catch (e: Exception) {
            Log.e("PrayerTimes", "Calculation failed: ${e.message}", e)
            emptyList()
        }
    }

    fun calculatePrayerTimes(latitude: Double, longitude: Double, method: CalculationMethod, madhab: Madhab) {
        val times = calculatePrayerTimesList(latitude, longitude, method, madhab)
        _prayerTimesLiveData.postValue(times)
    }

    fun fetchJamaatTimesFromAI(
        locationName: String,
        dateStr: String,
        fallbackLat: Double,
        fallbackLon: Double,
        fallbackMethod: CalculationMethod,
        fallbackMadhab: Madhab
    ) {
        _isLoadingLiveData.postValue(true)

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(Constants.NVIDIA_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val service = retrofit.create(NvidiaApiService::class.java)

        val prompt = ("Provide the typical Jamaat (congregation) times for mosques at coordinates ("
                + "$fallbackLat, $fallbackLon) near $locationName on $dateStr. "
                + "IMPORTANT: The user follows the ${fallbackMadhab.name} madhab. "
                + "Ensure accuracy by considering local regional customs. In many areas (e.g., South Asia, UK), "
                + "mosques use FIXED congregation times at 15, 30, or 45-minute increments (e.g., 1:15 PM, 1:30 PM, 1:45 PM for Dhuhr). "
                + "Lean towards these standardized local patterns if applicable. "
                + "Reply ONLY with a compact JSON object. "
                + "Use exactly these keys: Fajr, Dhuhr, Asr, Maghrib, Isha. "
                + "Values must be in \"hh:mm a\" format (e.g. \"05:10 AM\"). "
                + "Do NOT include any explanation, markdown, or extra text. Only the JSON object.")

        val request = NvidiaRequest(Constants.NVIDIA_MODEL, prompt)
        val bearerToken = "Bearer ${Constants.NVIDIA_API_KEY}"

        Log.i("NvidiaAPI", "Sending request to NVIDIA NIM with model: ${Constants.NVIDIA_MODEL}")

        service.chatCompletions(bearerToken, request).enqueue(object : Callback<NvidiaResponse> {
            override fun onResponse(call: Call<NvidiaResponse>, response: Response<NvidiaResponse>) {
                _isLoadingLiveData.postValue(false)
                if (response.isSuccessful && response.body() != null) {
                    try {
                        var jsonString = response.body()!!.text
                        Log.i("NvidiaAPI", "Raw text from NVIDIA: $jsonString")
                        if (!jsonString.isNullOrBlank()) {
                            // Strip any potential markdown wrappers or non-JSON text
                            val firstBrace = jsonString.indexOf('{')
                            val lastBrace = jsonString.lastIndexOf('}')
                            if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
                                jsonString = jsonString.substring(firstBrace, lastBrace + 1)
                            }

                            val json = JSONObject(jsonString)

                            // Calculate standard Waqt times to get the structure
                            val times = calculatePrayerTimesList(fallbackLat, fallbackLon, fallbackMethod, fallbackMadhab)

                            if (times.isNotEmpty()) {
                                val keys = arrayOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
                                for (pt in times) {
                                    for (key in keys) {
                                        if (pt.name.equals(key, ignoreCase = true) && json.has(key)) {
                                            pt.jamaatTime = json.getString(key)
                                        }
                                    }
                                }
                                Log.d("NvidiaAPI", "Successfully parsed and set Jamaat times")
                                _prayerTimesLiveData.postValue(times)
                            }
                            return
                        }
                    } catch (e: Exception) {
                        Log.e("NvidiaAPI", "Parse error: ${e.message}", e)
                    }
                } else {
                    val errorMsg = response.errorBody()?.string() ?: response.message()
                    Log.e("NvidiaAPI", "API Error: ${response.code()} $errorMsg")
                }
                // Fallback to offline calculation
                calculatePrayerTimes(fallbackLat, fallbackLon, fallbackMethod, fallbackMadhab)
            }

            override fun onFailure(call: Call<NvidiaResponse>, t: Throwable) {
                _isLoadingLiveData.postValue(false)
                Log.e("NvidiaAPI", "Network error: ${t.message}")
                calculatePrayerTimes(fallbackLat, fallbackLon, fallbackMethod, fallbackMadhab)
            }
        })
    }

    private fun createPrayerTime(name: String, time: Date?): PrayerTime {
        return if (time == null) {
            Log.w("PrayerTimes", "Time is null for $name")
            PrayerTime(name, "--:--", 0, false)
        } else {
            val formattedTime = timeFormat.format(time)
            PrayerTime(name, formattedTime, time.time, false)
        }
    }

    fun updateCountdown() {
        val nextPrayer = _nextPrayerLiveData.value
        if (nextPrayer != null) {
            var diff = nextPrayer.timeInMillis - System.currentTimeMillis()
            if (diff < 0) {
                // Add 24 hours if past midnight
                diff += 24 * 60 * 60 * 1000
            }
            _countdownLiveData.postValue(diff)
        }
    }

    fun getMethodFromString(methodName: String): CalculationMethod {
        return when (methodName) {
            "ISNA" -> CalculationMethod.NORTH_AMERICA
            "Egyptian" -> CalculationMethod.EGYPTIAN
            "Karachi" -> CalculationMethod.KARACHI
            "Umm Al-Qura" -> CalculationMethod.UMM_AL_QURA
            "Dubai" -> CalculationMethod.DUBAI
            "Qatar" -> CalculationMethod.QATAR
            "Kuwait" -> CalculationMethod.KUWAIT
            "Singapore" -> CalculationMethod.SINGAPORE
            else -> CalculationMethod.MUSLIM_WORLD_LEAGUE
        }
    }
}
