package com.namazwaqt.live.api;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface OverpassApiService {
    @GET("interpreter")
    Call<OverpassResponse> query(@Query("data") String data);
}
