package com.namazwaqt.live.api;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Url;

public interface PollinationsApiService {
    @GET
    Call<ResponseBody> generateText(@Url String url);
}
