package com.namazwaqt.live.api

import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Query

interface OverpassApiService {
    @GET("interpreter")
    fun query(@Query("data") data: String): Call<OverpassResponse>
}
