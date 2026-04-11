package com.namazwaqt.live.repository;

import android.location.Location;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.batoulapps.adhan.CalculationMethod;
import com.batoulapps.adhan.CalculationParameters;
import com.batoulapps.adhan.Coordinates;
import com.batoulapps.adhan.Madhab;
import com.batoulapps.adhan.PrayerTimes;
import com.batoulapps.adhan.data.DateComponents;
import com.namazwaqt.live.model.PrayerTime;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import android.util.Log;

import com.namazwaqt.live.api.NvidiaApiService;
import com.namazwaqt.live.api.NvidiaRequest;
import com.namazwaqt.live.api.NvidiaResponse;
import com.namazwaqt.live.utils.Constants;

import org.json.JSONObject;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class PrayerTimesRepository {

    private final MutableLiveData<List<PrayerTime>> prayerTimesLiveData = new MutableLiveData<>();
    private final MutableLiveData<PrayerTime> nextPrayerLiveData = new MutableLiveData<>();
    private final MutableLiveData<Long> countdownLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoadingLiveData = new MutableLiveData<>(false);

    private PrayerTimes prayerTimes;
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("hh:mm a", Locale.ENGLISH);

    public LiveData<List<PrayerTime>> getPrayerTimes() {
        return prayerTimesLiveData;
    }

    public LiveData<PrayerTime> getNextPrayer() {
        return nextPrayerLiveData;
    }

    public LiveData<Long> getCountdown() {
        return countdownLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoadingLiveData;
    }

    public List<PrayerTime> calculatePrayerTimesList(double latitude, double longitude, CalculationMethod method, Madhab madhab) {
        Log.i("PrayerTimes", "Calculating for: " + latitude + ", " + longitude + " using method: " + method.name() + " and madhab: " + madhab.name());
        try {
            Coordinates coordinates = new Coordinates(latitude, longitude);
            DateComponents dateComponents = DateComponents.from(new Date());
            CalculationParameters params = method.getParameters();
            params.madhab = madhab;

            prayerTimes = new PrayerTimes(coordinates, dateComponents, params);

            List<PrayerTime> times = new ArrayList<>();
            Date now = new Date();

            // Build prayer time list
            times.add(createPrayerTime("Fajr", prayerTimes.fajr, now));
            times.add(createPrayerTime("Sunrise", prayerTimes.sunrise, now));
            times.add(createPrayerTime("Dhuhr", prayerTimes.dhuhr, now));
            times.add(createPrayerTime("Asr", prayerTimes.asr, now));
            times.add(createPrayerTime("Maghrib", prayerTimes.maghrib, now));
            times.add(createPrayerTime("Isha", prayerTimes.isha, now));

            // Find next prayer
            PrayerTime nextPrayer = null;
            for (int i = 0; i < times.size(); i++) {
                PrayerTime pt = times.get(i);
                if (pt.getTimeInMillis() > now.getTime()) {
                    pt.setNext(true);
                    nextPrayer = pt;
                    break;
                }
            }

            // If no next prayer today, next is Fajr tomorrow
            if (nextPrayer == null && !times.isEmpty()) {
                nextPrayer = times.get(0); // Fajr
                nextPrayer.setNext(true);
            }

            if (nextPrayer != null) {
                nextPrayerLiveData.postValue(nextPrayer);
            }

            Log.i("PrayerTimes", "Calculation successful, 6 times found");
            return times;
        } catch (Exception e) {
            Log.e("PrayerTimes", "Calculation failed: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

    public void calculatePrayerTimes(double latitude, double longitude, CalculationMethod method, Madhab madhab) {
        List<PrayerTime> times = calculatePrayerTimesList(latitude, longitude, method, madhab);
        prayerTimesLiveData.postValue(times);
    }

    public void fetchJamaatTimesFromAI(String locationName, String dateStr, double fallbackLat, double fallbackLon, CalculationMethod fallbackMethod, Madhab fallbackMadhab) {
        isLoadingLiveData.postValue(true);

        HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(Constants.NVIDIA_BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        NvidiaApiService service = retrofit.create(NvidiaApiService.class);

        String prompt = "Provide the typical Jamaat (congregation) times for mosques at coordinates (" 
                + fallbackLat + ", " + fallbackLon + ") near " + locationName + " on " + dateStr + ". "
                + "IMPORTANT: The user follows the " + fallbackMadhab.name() + " madhab. "
                + "Ensure accuracy by considering local regional customs. In many areas (e.g., South Asia, UK), "
                + "mosques use FIXED congregation times at 15, 30, or 45-minute increments (e.g., 1:15 PM, 1:30 PM, 1:45 PM for Dhuhr). "
                + "Lean towards these standardized local patterns if applicable. "
                + "Reply ONLY with a compact JSON object. "
                + "Use exactly these keys: Fajr, Dhuhr, Asr, Maghrib, Isha. "
                + "Values must be in \"hh:mm a\" format (e.g. \"05:10 AM\"). "
                + "Do NOT include any explanation, markdown, or extra text. Only the JSON object.";

        NvidiaRequest request = new NvidiaRequest(Constants.NVIDIA_MODEL, prompt);
        String bearerToken = "Bearer " + Constants.NVIDIA_API_KEY;

        Log.i("NvidiaAPI", "Sending request to NVIDIA NIM with model: " + Constants.NVIDIA_MODEL);

        service.chatCompletions(bearerToken, request).enqueue(new Callback<NvidiaResponse>() {
            @Override
            public void onResponse(Call<NvidiaResponse> call, Response<NvidiaResponse> response) {
                isLoadingLiveData.postValue(false);
                if (response.isSuccessful() && response.body() != null) {
                    try {
                        String jsonString = response.body().getText();
                        Log.i("NvidiaAPI", "Raw text from NVIDIA: " + jsonString);
                        if (jsonString != null && !jsonString.trim().isEmpty()) {
                            // Strip any potential markdown wrappers or non-JSON text
                            int firstBrace = jsonString.indexOf('{');
                            int lastBrace = jsonString.lastIndexOf('}');
                            if (firstBrace != -1 && lastBrace != -1 && lastBrace > firstBrace) {
                                jsonString = jsonString.substring(firstBrace, lastBrace + 1);
                            }

                            JSONObject json = new JSONObject(jsonString);

                            // Calculate standard Waqt times to get the structure
                            List<PrayerTime> times = calculatePrayerTimesList(fallbackLat, fallbackLon, fallbackMethod, fallbackMadhab);

                            if (times != null) {
                                String[] keys = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
                                for (PrayerTime pt : times) {
                                    for (String key : keys) {
                                        if (pt.getName().equalsIgnoreCase(key) && json.has(key)) {
                                            pt.setJamaatTime(json.getString(key));
                                        }
                                    }
                                }
                                Log.d("NvidiaAPI", "Successfully parsed and set Jamaat times");
                                prayerTimesLiveData.postValue(times);
                            }
                            return;
                        }
                    } catch (Exception e) {
                        Log.e("NvidiaAPI", "Parse error: " + e.getMessage(), e);
                    }
                } else {
                    String errorMsg = "Unknown error";
                    try {
                        if (response.errorBody() != null) {
                            errorMsg = response.errorBody().string();
                        } else {
                            errorMsg = response.message();
                        }
                    } catch (java.io.IOException e) {
                        Log.e("NvidiaAPI", "Error reading error body", e);
                    }
                    Log.e("NvidiaAPI", "API Error: " + response.code() + " " + errorMsg);
                }
                // Fallback to offline calculation
                calculatePrayerTimes(fallbackLat, fallbackLon, fallbackMethod, fallbackMadhab);
            }

            @Override
            public void onFailure(Call<NvidiaResponse> call, Throwable t) {
                isLoadingLiveData.postValue(false);
                Log.e("NvidiaAPI", "Network error: " + t.getMessage());
                calculatePrayerTimes(fallbackLat, fallbackLon, fallbackMethod, fallbackMadhab);
            }
        });
    }

    private PrayerTime createPrayerTime(String name, Date time, Date now) {
        if (time == null) {
            Log.w("PrayerTimes", "Time is null for " + name);
            return new PrayerTime(name, "--:--", 0, false);
        }
        String formattedTime = timeFormat.format(time);
        return new PrayerTime(name, formattedTime, time.getTime(), false);
    }

    public void updateCountdown() {
        PrayerTime nextPrayer = nextPrayerLiveData.getValue();
        if (nextPrayer != null) {
            long diff = nextPrayer.getTimeInMillis() - System.currentTimeMillis();
            if (diff < 0) {
                // Add 24 hours if past midnight
                diff += 24 * 60 * 60 * 1000;
            }
            countdownLiveData.postValue(diff);
        }
    }

    public CalculationMethod getMethodFromString(String methodName) {
        switch (methodName) {
            case "ISNA": return CalculationMethod.NORTH_AMERICA;
            case "Egyptian": return CalculationMethod.EGYPTIAN;
            case "Karachi": return CalculationMethod.KARACHI;
            case "Umm Al-Qura": return CalculationMethod.UMM_AL_QURA;
            case "Dubai": return CalculationMethod.DUBAI;
            case "Qatar": return CalculationMethod.QATAR;
            case "Kuwait": return CalculationMethod.KUWAIT;
            case "Singapore": return CalculationMethod.SINGAPORE;
            // Tehran and Turkey removed: unsupported in Adhan v1.2.1.
            // They will safely fall through to the default MUSLIM_WORLD_LEAGUE method.
            default: return CalculationMethod.MUSLIM_WORLD_LEAGUE;
        }
    }
}