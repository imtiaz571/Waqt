package com.namazwaqt.live.repository;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface OverpassApiService {
    @GET("interpreter")
    Call<OverpassResponse> query(@Query("data") String data);
}
