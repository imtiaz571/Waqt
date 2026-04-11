package com.namazwaqt.live.model.quran;

import com.google.gson.annotations.SerializedName;

/**
 * Response wrapper for GET /v1/surah/{number}/quran-uthmani (single surah with ayahs)
 */
public class SurahDetailResponse {
    @SerializedName("code")
    private int code;

    @SerializedName("status")
    private String status;

    @SerializedName("data")
    private Surah data;

    public int getCode() { return code; }
    public String getStatus() { return status; }
    public Surah getData() { return data; }
}
