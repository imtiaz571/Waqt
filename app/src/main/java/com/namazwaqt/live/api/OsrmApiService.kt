package com.namazwaqt.live.api

import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OsrmApiService {
    @GET("route/v1/driving/{coords}")
    fun getRoute(
        @Path("coords") coords: String,
        @Query("overview") overview: String
    ): Call<OsrmResponse>

    data class OsrmResponse(
        @SerializedName("routes")
        val routes: List<Route>
    ) {
        data class Route(
            @SerializedName("distance")
            val distance: Double, // in meters

            @SerializedName("duration")
            val duration: Double // in seconds
        )
    }
}
