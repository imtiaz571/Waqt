package com.namazwaqt.live.utils

object Constants {
    // Firestore Collections
    const val COLLECTION_MOSQUES = "mosques"
    const val COLLECTION_STREAMS = "streams"

    // SharedPreferences
    const val PREFS_NAME = "waqt_prefs"
    const val KEY_FIRST_LAUNCH = "first_launch"
    const val KEY_CALC_METHOD = "calculation_method"
    const val KEY_LATITUDE = "last_latitude"
    const val KEY_LONGITUDE = "last_longitude"
    const val KEY_MADHAB = "selected_madhab"

    // Notification
    const val CHANNEL_PRAYER = "prayer_channel"
    const val CHANNEL_LIVE = "live_channel"
    const val NOTIFICATION_ID_PRAYER = 1001
    const val NOTIFICATION_ID_LIVE = 2001

    // Overpass API
    const val OVERPASS_BASE_URL = "https://overpass-api.de/api/"
    const val MOSQUE_SEARCH_RADIUS = 5000 // meters

    // NVIDIA NIM API (OpenAI-compatible)
    const val NVIDIA_BASE_URL = "https://integrate.api.nvidia.com/"
    const val NVIDIA_API_KEY = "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"
    const val NVIDIA_MODEL = "google/gemma-4-31b-it"

    // Kaaba coordinates (for Qibla calculation)
    const val KAABA_LATITUDE = 21.4225
    const val KAABA_LONGITUDE = 39.8262

    // Prayer names
    val PRAYER_NAMES = arrayOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")

    // Request codes
    const val REQUEST_LOCATION_PERMISSION = 100
    const val REQUEST_NOTIFICATION_PERMISSION = 101
}
