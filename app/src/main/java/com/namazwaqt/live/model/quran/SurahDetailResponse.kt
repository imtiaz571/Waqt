package com.namazwaqt.live.model.quran

import com.google.gson.annotations.SerializedName

data class SurahDetailResponse(
    @SerializedName("code")
    val code: Int,

    @SerializedName("status")
    val status: String,

    @SerializedName("data")
    val data: Surah?
)
