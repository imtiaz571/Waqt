package com.namazwaqt.live.repository;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.namazwaqt.live.api.OsrmApiService;
import com.namazwaqt.live.api.OverpassApiService;
import com.namazwaqt.live.api.OverpassResponse;
import com.namazwaqt.live.model.Mosque;
import com.namazwaqt.live.utils.Constants;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class MosqueRepository {

    private static final String TAG = "MosqueRepository";

    private final MutableLiveData<List<Mosque>> mosquesLiveData = new MutableLiveData<>();
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final FirebaseFirestore firestore;
    private OverpassApiService overpassApi;
    private final OsrmApiService osrmApi;
    
    private static final String[] OVERPASS_MIRRORS = {
            "https://overpass-api.de/api/",
            "https://lz4.overpass-api.de/api/",
            "https://overpass.kumi.systems/api/",
            "https://overpass.nchc.org.tw/api/"
    };
    
    // Optimization: Track last successful mirror index
    private static int lastSuccessfulMirrorIndex = 0;
    
    // Optimization: Cache Osrm results to avoid redundant calls
    private static final java.util.Map<String, String> osrmDistanceCache = new java.util.HashMap<>();
    private static final java.util.Map<String, Integer> osrmDurationCache = new java.util.HashMap<>();

    public MosqueRepository() {
        firestore = FirebaseFirestore.getInstance();

        okhttp3.OkHttpClient client = new okhttp3.OkHttpClient.Builder()
                .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
                .build();

        Retrofit retrofitOsrm = new Retrofit.Builder()
                .baseUrl("http://router.project-osrm.org/")
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        osrmApi = retrofitOsrm.create(OsrmApiService.class);

        initializeOverpassApi(OVERPASS_MIRRORS[0]);
    }

    private void initializeOverpassApi(String baseUrl) {
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        overpassApi = retrofit.create(OverpassApiService.class);
    }

    public LiveData<List<Mosque>> getMosques() {
        return mosquesLiveData;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public void fetchNearbyMosques(double lat, double lon, int radius) {
        isLoading.postValue(true);
        errorMessage.postValue(null);
        // Optimization: Start from the mirror that worked last time
        tryMirror(lastSuccessfulMirrorIndex, lat, lon, radius, 0);
    }

    private void tryMirror(int index, double lat, double lon, int radius, int attemptCount) {
        if (attemptCount >= OVERPASS_MIRRORS.length) {
            Log.e(TAG, "All mirrors failed after full rotation");
            isLoading.postValue(false);
            errorMessage.postValue("Could not load mosques. Please try again.");
            return;
        }

        int mirrorToTry = index % OVERPASS_MIRRORS.length;
        initializeOverpassApi(OVERPASS_MIRRORS[mirrorToTry]);

        String query = String.format(java.util.Locale.US,
                "[out:json][timeout:30];" +
                        "(node[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:%d,%.4f,%.4f);" +
                        "way[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:%d,%.4f,%.4f);" +
                        ");out center;",
                radius, lat, lon,
                radius, lat, lon
        );

        Log.i(TAG, "Trying mirror " + index + ": " + OVERPASS_MIRRORS[index]);

        overpassApi.query(query).enqueue(new Callback<OverpassResponse>() {
            @Override
            public void onResponse(Call<OverpassResponse> call, Response<OverpassResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    lastSuccessfulMirrorIndex = mirrorToTry;
                    List<Mosque> mosques = parseMosques(response.body(), lat, lon);
                    if (mosques.isEmpty() && attemptCount == 0) {
                        fetchBroaderMosques(lat, lon, radius);
                    } else {
                        mosquesLiveData.postValue(new ArrayList<>(mosques));
                        fetchRegisteredMosques(mosques, lat, lon);
                    }
                } else {
                    Log.e(TAG, "Mirror " + mirrorToTry + " failed: " + response.code());
                    tryMirror(mirrorToTry + 1, lat, lon, radius, attemptCount + 1);
                }
            }

            @Override
            public void onFailure(Call<OverpassResponse> call, Throwable t) {
                Log.e(TAG, "Mirror " + mirrorToTry + " error", t);
                tryMirror(mirrorToTry + 1, lat, lon, radius, attemptCount + 1);
            }
        });
    }

    private void fetchBroaderMosques(double lat, double lon, int radius) {
        // Some mosques are tagged as just "mosque" without religion=muslim
        String query = String.format(java.util.Locale.US,
                "[out:json][timeout:30];" +
                        "(node[\"amenity\"=\"mosque\"](around:%d,%.4f,%.4f);" +
                        "way[\"amenity\"=\"mosque\"](around:%d,%.4f,%.4f);" +
                        ");out center;",
                radius, lat, lon,
                radius, lat, lon
        );

        overpassApi.query(query).enqueue(new Callback<OverpassResponse>() {
            @Override
            public void onResponse(Call<OverpassResponse> call, Response<OverpassResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Mosque> mosques = parseMosques(response.body(), lat, lon);
                    Log.i(TAG, "Broader query returned " + mosques.size() + " mosques");
                    mosquesLiveData.postValue(new ArrayList<>(mosques));
                    fetchRegisteredMosques(mosques, lat, lon);
                } else {
                    Log.e(TAG, "Broader query also failed: " + response.code());
                    // Fall back to Firestore only
                    fetchRegisteredMosques(new ArrayList<>(), lat, lon);
                }
            }

            @Override
            public void onFailure(Call<OverpassResponse> call, Throwable t) {
                Log.e(TAG, "Broader query network error", t);
                fetchRegisteredMosques(new ArrayList<>(), lat, lon);
            }
        });
    }

    // Legacy fallback replaced by tryMirror recursive logic.
    private void fetchFromAlternativeServer(double lat, double lon, int radius) {
        tryMirror(1, lat, lon, radius, 1);
    }

    private void fetchRegisteredMosques(List<Mosque> overpassMosques, double userLat, double userLon) {
        firestore.collection(Constants.COLLECTION_MOSQUES)
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    List<Mosque> allMosques = new ArrayList<>(overpassMosques);
                    for (QueryDocumentSnapshot doc : querySnapshot) {
                        try {
                            Mosque mosque = doc.toObject(Mosque.class);
                            mosque.setId(doc.getId());
                            mosque.setDistance(calculateDistance(userLat, userLon,
                                    mosque.getLatitude(), mosque.getLongitude()));

                            // Check if streaming
                            if (mosque.getStreamUrl() != null && !mosque.getStreamUrl().isEmpty()) {
                                mosque.setLive(true);
                            }

                            // Avoid duplicates if OSM also has it
                            boolean exists = false;
                            for (Mosque om : allMosques) {
                                if (calculateDistance(mosque.getLatitude(), mosque.getLongitude(), 
                                        om.getLatitude(), om.getLongitude()) < 50) {
                                    exists = true;
                                    break;
                                }
                            }
                            if (!exists) {
                                allMosques.add(mosque);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error parsing Firestore mosque", e);
                        }
                    }

                    // Sort by distance
                    allMosques.sort((a, b) -> Double.compare(a.getDistance(), b.getDistance()));
                    mosquesLiveData.postValue(allMosques);
                    
                    // Trigger OSRM road distance for top 10 mosques
                    fetchRoadDistances(allMosques, userLat, userLon);
                    
                    isLoading.postValue(false);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Firestore fetch failed", e);
                    // Still sort and post Overpass results
                    overpassMosques.sort((a, b) -> Double.compare(a.getDistance(), b.getDistance()));
                    mosquesLiveData.postValue(overpassMosques);
                    fetchRoadDistances(overpassMosques, userLat, userLon);
                    isLoading.postValue(false);
                });
    }

    private void fetchRoadDistances(List<Mosque> mosques, double userLat, double userLon) {
        int limit = Math.min(mosques.size(), 10);
        for (int i = 0; i < limit; i++) {
            final Mosque mosque = mosques.get(i);
            // Optimization: Check cache first
            String cacheKey = mosque.getId();
            if (osrmDistanceCache.containsKey(cacheKey)) {
                mosque.setRoadDistance(Double.parseDouble(osrmDistanceCache.get(cacheKey)));
                mosque.setDuration(osrmDurationCache.getOrDefault(cacheKey, 0));
                continue;
            }

            String coords = String.format(java.util.Locale.US, "%f,%f;%f,%f",
                    userLon, userLat, mosque.getLongitude(), mosque.getLatitude());

            osrmApi.getRoute(coords, "false").enqueue(new Callback<OsrmApiService.OsrmResponse>() {
                @Override
                public void onResponse(Call<OsrmApiService.OsrmResponse> call, Response<OsrmApiService.OsrmResponse> response) {
                    if (response.isSuccessful() && response.body() != null && !response.body().routes.isEmpty()) {
                        OsrmApiService.OsrmResponse.Route route = response.body().routes.get(0);
                        mosque.setRoadDistance(route.distance);
                        mosque.setDuration((int) route.duration);
                        
                        // Update cache
                        osrmDistanceCache.put(cacheKey, String.valueOf(route.distance));
                        osrmDurationCache.put(cacheKey, (int) route.duration);
                        
                        // Batch update LiveData (optimization: reduced refreshing)
                        mosquesLiveData.postValue(new ArrayList<>(mosques));
                    }
                }

                @Override
                public void onFailure(Call<OsrmApiService.OsrmResponse> call, Throwable t) {
                    Log.e(TAG, "OSRM fail for: " + mosque.getName(), t);
                }
            });
        }
    }

    private List<Mosque> parseMosques(OverpassResponse response, double userLat, double userLon) {
        List<Mosque> mosques = new ArrayList<>();
        if (response.elements != null) {
            for (OverpassResponse.Element element : response.elements) {
                double eLat = element.lat != 0 ? element.lat :
                        (element.center != null ? element.center.lat : 0);
                double eLon = element.lon != 0 ? element.lon :
                        (element.center != null ? element.center.lon : 0);

                if (eLat == 0 && eLon == 0) continue;

                Mosque mosque = new Mosque();
                mosque.setId("osm_" + element.id);

                if (element.tags != null) {
                    mosque.setName(element.tags.containsKey("name") ?
                            element.tags.get("name") : "Mosque");
                    mosque.setAddress(element.tags.getOrDefault("addr:street", ""));
                } else {
                    mosque.setName("Mosque");
                }

                mosque.setLatitude(eLat);
                mosque.setLongitude(eLon);
                mosque.setDistance(calculateDistance(userLat, userLon, eLat, eLon));
                mosques.add(mosque);
            }
        }
        return mosques;
    }

    public static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        try {
            double R = 6371000; // Earth radius in meters
            double dLat = Math.toRadians(lat2 - lat1);
            double dLon = Math.toRadians(lon2 - lon1);
            double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                    Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                            Math.sin(dLon / 2) * Math.sin(dLon / 2);
            double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
            return R * c;
        } catch (Exception e) {
            Log.e("DistanceError", "Error calculating distance", e);
            return 0;
        }
    }
}
