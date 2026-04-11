package com.namazwaqt.live.model.quran;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * Response wrapper for GET /v1/surah (list of all 114 surahs metadata)
 */
public class SurahListResponse {
    @SerializedName("code")
    private int code;

    @SerializedName("status")
    private String status;

    @SerializedName("data")
    private List<Surah> data;

    public int getCode() { return code; }
    public String getStatus() { return status; }
    public List<Surah> getData() { return data; }
}
