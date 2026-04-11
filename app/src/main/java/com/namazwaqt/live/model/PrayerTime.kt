package com.namazwaqt.live.model

data class PrayerTime(
    var name: String = "",
    var time: String = "",
    var timeInMillis: Long = 0,
    var isNext: Boolean = false,
    var jamaatTime: String? = null,
    var isManual: Boolean = false
) {
    // Boilerplate for some frameworks/serialization if needed, 
    // though data class provides a lot out of the box.
    constructor(name: String, time: String, timeInMillis: Long, isNext: Boolean) : this(
        name = name,
        time = time,
        timeInMillis = timeInMillis,
        isNext = isNext,
        jamaatTime = null,
        isManual = false
    )
}
