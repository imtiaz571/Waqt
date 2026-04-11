package com.namazwaqt.live.api;

import com.namazwaqt.live.model.quran.SurahDetailResponse;
import com.namazwaqt.live.model.quran.SurahListResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface QuranApiService {

    /**
     * Fetch metadata for all 114 Surahs (no ayah text).
     */
    @GET("v1/surah")
    Call<SurahListResponse> getAllSurahs();

    /**
     * Fetch a single Surah with full Uthmani ayah text.
     */
    @GET("v1/surah/{number}/quran-uthmani")
    Call<SurahDetailResponse> getSurah(@Path("number") int surahNumber);
}
