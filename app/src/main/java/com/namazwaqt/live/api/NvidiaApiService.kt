package com.namazwaqt.live.api

import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface NvidiaApiService {
    @POST("v1/chat/completions")
    fun chatCompletions(
        @Header("Authorization") bearerToken: String,
        @Body request: NvidiaRequest
    ): Call<NvidiaResponse>
}
