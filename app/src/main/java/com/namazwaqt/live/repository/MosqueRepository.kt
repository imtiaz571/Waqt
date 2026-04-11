package com.namazwaqt.live.repository

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.firebase.firestore.FirebaseFirestore
import com.namazwaqt.live.api.OsrmApiService
import com.namazwaqt.live.api.OverpassApiService
import com.namazwaqt.live.api.OverpassResponse
import com.namazwaqt.live.model.Mosque
import com.namazwaqt.live.utils.Constants
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.Locale
import java.util.concurrent.TimeUnit

class MosqueRepository {

    private val _mosquesLiveData = MutableLiveData<List<Mosque>>()
    val mosquesLiveData: LiveData<List<Mosque>> = _mosquesLiveData

    private val _isLoading = MutableLiveData(false)
    val isLoading: LiveData<Boolean> = _isLoading

    private val _errorMessage = MutableLiveData<String?>()
    val errorMessage: LiveData<String?> = _errorMessage

    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
    private lateinit var overpassApi: OverpassApiService
    private val osrmApi: OsrmApiService

    init {
        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        val retrofitOsrm = Retrofit.Builder()
            .baseUrl("http://router.project-osrm.org/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        osrmApi = retrofitOsrm.create(OsrmApiService::class.java)

        initializeOverpassApi(OVERPASS_MIRRORS[0])
    }

    private fun initializeOverpassApi(baseUrl: String) {
        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        overpassApi = retrofit.create(OverpassApiService::class.java)
    }

    fun fetchNearbyMosques(lat: Double, lon: Double, radius: Int) {
        _isLoading.postValue(true)
        _errorMessage.postValue(null)
        // Optimization: Start from the mirror that worked last time
        tryMirror(lastSuccessfulMirrorIndex, lat, lon, radius, 0)
    }

    private fun tryMirror(index: Int, lat: Double, lon: Double, radius: Int, attemptCount: Int) {
        if (attemptCount >= OVERPASS_MIRRORS.size) {
            Log.e(TAG, "All mirrors failed after full rotation")
            _isLoading.postValue(false)
            _errorMessage.postValue("Could not load mosques. Please try again.")
            return
        }

        val mirrorToTry = index % OVERPASS_MIRRORS.size
        initializeOverpassApi(OVERPASS_MIRRORS[mirrorToTry])

        val query = String.format(
            Locale.US,
            "[out:json][timeout:30];" +
                    "(node[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:%d,%.4f,%.4f);" +
                    "way[\"amenity\"=\"place_of_worship\"][\"religion\"=\"muslim\"](around:%d,%.4f,%.4f);" +
                    ");out center;",
            radius, lat, lon,
            radius, lat, lon
        )

        Log.i(TAG, "Trying mirror $mirrorToTry: ${OVERPASS_MIRRORS[mirrorToTry]}")

        overpassApi.query(query).enqueue(object : Callback<OverpassResponse> {
            override fun onResponse(call: Call<OverpassResponse>, response: Response<OverpassResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    lastSuccessfulMirrorIndex = mirrorToTry
                    val mosques = parseMosques(response.body()!!, lat, lon)
                    if (mosques.isEmpty() && attemptCount == 0) {
                        fetchBroaderMosques(lat, lon, radius)
                    } else {
                        _mosquesLiveData.postValue(ArrayList(mosques))
                        fetchRegisteredMosques(mosques, lat, lon)
                    }
                } else {
                    Log.e(TAG, "Mirror $mirrorToTry failed: ${response.code()}")
                    tryMirror(mirrorToTry + 1, lat, lon, radius, attemptCount + 1)
                }
            }

            override fun onFailure(call: Call<OverpassResponse>, t: Throwable) {
                Log.e(TAG, "Mirror $mirrorToTry error", t)
                tryMirror(mirrorToTry + 1, lat, lon, radius, attemptCount + 1)
            }
        })
    }

    private fun fetchBroaderMosques(lat: Double, lon: Double, radius: Int) {
        val query = String.format(
            Locale.US,
            "[out:json][timeout:30];" +
                    "(node[\"amenity\"=\"mosque\"](around:%d,%.4f,%.4f);" +
                    "way[\"amenity\"=\"mosque\"](around:%d,%.4f,%.4f);" +
                    ");out center;",
            radius, lat, lon,
            radius, lat, lon
        )

        overpassApi.query(query).enqueue(object : Callback<OverpassResponse> {
            override fun onResponse(call: Call<OverpassResponse>, response: Response<OverpassResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    val mosques = parseMosques(response.body()!!, lat, lon)
                    Log.i(TAG, "Broader query returned ${mosques.size} mosques")
                    _mosquesLiveData.postValue(ArrayList(mosques))
                    fetchRegisteredMosques(mosques, lat, lon)
                } else {
                    Log.e(TAG, "Broader query also failed: ${response.code()}")
                    fetchRegisteredMosques(emptyList(), lat, lon)
                }
            }

            override fun onFailure(call: Call<OverpassResponse>, t: Throwable) {
                Log.e(TAG, "Broader query network error", t)
                fetchRegisteredMosques(emptyList(), lat, lon)
            }
        })
    }

    private fun fetchRegisteredMosques(overpassMosques: List<Mosque>, userLat: Double, userLon: Double) {
        firestore.collection(Constants.COLLECTION_MOSQUES)
            .get()
            .addOnSuccessListener { querySnapshot ->
                val allMosques = ArrayList(overpassMosques)
                for (doc in querySnapshot) {
                    try {
                        val mosque = doc.toObject(Mosque::class.java).apply {
                            id = doc.id
                            distance = calculateDistance(
                                userLat, userLon,
                                latitude, longitude
                            )
                            if (!streamUrl.isNullOrEmpty()) {
                                isLive = true
                            }
                        }

                        // Avoid duplicates if OSM also has it
                        val exists = allMosques.any { om ->
                            calculateDistance(
                                mosque.latitude, mosque.longitude,
                                om.latitude, om.longitude
                            ) < 50
                        }
                        
                        if (!exists) {
                            allMosques.add(mosque)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Error parsing Firestore mosque", e)
                    }
                }

                // Sort by distance
                allMosques.sortBy { it.distance }
                _mosquesLiveData.postValue(allMosques)

                // Trigger OSRM road distance for top 10 mosques
                fetchRoadDistances(allMosques, userLat, userLon)

                _isLoading.postValue(false)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Firestore fetch failed", e)
                val sorted = ArrayList(overpassMosques).apply { sortBy { it.distance } }
                _mosquesLiveData.postValue(sorted)
                fetchRoadDistances(sorted, userLat, userLon)
                _isLoading.postValue(false)
            }
    }

    private fun fetchRoadDistances(mosques: List<Mosque>, userLat: Double, userLon: Double) {
        val limit = mosques.size.coerceAtMost(10)
        for (i in 0 until limit) {
            val mosque = mosques[i]
            val cacheKey = mosque.id ?: continue
            
            // Optimization: Check cache first
            if (osrmDistanceCache.containsKey(cacheKey)) {
                mosque.roadDistance = osrmDistanceCache[cacheKey]?.toDouble() ?: 0.0
                mosque.duration = osrmDurationCache.getOrDefault(cacheKey, 0)
                continue
            }

            val coords = String.format(
                Locale.US, "%f,%f;%f,%f",
                userLon, userLat, mosque.longitude, mosque.latitude
            )

            osrmApi.getRoute(coords, "false").enqueue(object : Callback<OsrmApiService.OsrmResponse> {
                override fun onResponse(
                    call: Call<OsrmApiService.OsrmResponse>,
                    response: Response<OsrmApiService.OsrmResponse>
                ) {
                    if (response.isSuccessful && response.body() != null && response.body()!!.routes.isNotEmpty()) {
                        val route = response.body()!!.routes[0]
                        mosque.roadDistance = route.distance
                        mosque.duration = route.duration.toInt()

                        // Update cache
                        osrmDistanceCache[cacheKey] = route.distance.toString()
                        osrmDurationCache[cacheKey] = route.duration.toInt()

                        // Batch update LiveData
                        _mosquesLiveData.postValue(ArrayList(mosques))
                    }
                }

                override fun onFailure(call: Call<OsrmApiService.OsrmResponse>, t: Throwable) {
                    Log.e(TAG, "OSRM fail for: ${mosque.name}", t)
                }
            })
        }
    }

    private fun parseMosques(response: OverpassResponse, userLat: Double, userLon: Double): List<Mosque> {
        val mosques = mutableListOf<Mosque>()
        response.elements?.forEach { element ->
            val eLat = if (element.lat != 0.0) element.lat else element.center?.lat ?: 0.0
            val eLon = if (element.lon != 0.0) element.lon else element.center?.lon ?: 0.0

            if (eLat == 0.0 && eLon == 0.0) return@forEach

            val mosque = Mosque().apply {
                id = "osm_${element.id}"
                name = element.tags?.get("name") ?: "Mosque"
                address = element.tags?.get("addr:street") ?: ""
                latitude = eLat
                longitude = eLon
                distance = calculateDistance(userLat, userLon, eLat, eLon)
            }
            mosques.add(mosque)
        }
        return mosques
    }

    companion object {
        private const val TAG = "MosqueRepository"

        private val OVERPASS_MIRRORS = arrayOf(
            "https://overpass-api.de/api/",
            "https://lz4.overpass-api.de/api/",
            "https://overpass.kumi.systems/api/",
            "https://overpass.nchc.org.tw/api/"
        )

        private var lastSuccessfulMirrorIndex = 0
        private val osrmDistanceCache = mutableMapOf<String, String>()
        private val osrmDurationCache = mutableMapOf<String, Int>()

        @JvmStatic
        fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            return try {
                val r = 6371000.0 // Earth radius in meters
                val dLat = Math.toRadians(lat2 - lat1)
                val dLon = Math.toRadians(lon2 - lon1)
                val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                        Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLon / 2) * Math.sin(dLon / 2)
                val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
                r * c
            } catch (e: Exception) {
                Log.e("DistanceError", "Error calculating distance", e)
                0.0
            }
        }
    }
}
