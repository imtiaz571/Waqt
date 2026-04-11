package com.namazwaqt.live.api;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface NvidiaApiService {
    @POST("v1/chat/completions")
    Call<NvidiaResponse> chatCompletions(
            @Header("Authorization") String bearerToken,
            @Body NvidiaRequest request
    );
}
