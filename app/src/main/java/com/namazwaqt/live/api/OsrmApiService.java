package com.namazwaqt.live.api;

import java.util.List;
import com.google.gson.annotations.SerializedName;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface OsrmApiService {
    @GET("route/v1/driving/{coords}")
    Call<OsrmResponse> getRoute(
            @Path("coords") String coords,
            @Query("overview") String overview
    );

    class OsrmResponse {
        @SerializedName("routes")
        public List<Route> routes;

        public static class Route {
            @SerializedName("distance")
            public double distance; // in meters

            @SerializedName("duration")
            public double duration; // in seconds
        }
    }
}
