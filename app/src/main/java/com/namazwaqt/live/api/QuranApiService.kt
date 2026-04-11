package com.namazwaqt.live.api

import com.namazwaqt.live.model.quran.SurahDetailResponse
import com.namazwaqt.live.model.quran.SurahListResponse
import retrofit2.Call
import retrofit2.http.GET
import retrofit2.http.Path

interface QuranApiService {

    /**
     * Fetch metadata for all 114 Surahs (no ayah text).
     */
    @GET("v1/surah")
    fun getAllSurahs(): Call<SurahListResponse>

    /**
     * Fetch a single Surah with full Uthmani ayah text.
     */
    @GET("v1/surah/{number}/quran-uthmani")
    fun getSurah(@Path("number") surahNumber: Int): Call<SurahDetailResponse>
}
