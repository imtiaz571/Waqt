package com.namazwaqt.live.model.quran

import com.google.gson.annotations.SerializedName

data class Ayah(
    @SerializedName("number")
    val number: Int,

    @SerializedName("text")
    val text: String,

    @SerializedName("numberInSurah")
    val numberInSurah: Int,

    @SerializedName("juz")
    val juz: Int,

    @SerializedName("page")
    val page: Int,

    @SerializedName("sajda")
    val sajda: Any // Api can return boolean or object, using Any or softening to Boolean if confident
) {
    // Note: API doc says sajda can be Boolean or Object. 
    // For simplicity, we can keep it as Any or Boolean if the app only cares about true/false.
    fun isSajda(): Boolean {
        return if (sajda is Boolean) sajda else true // if it's an object, it's a sajda
    }
}
