package com.namazwaqt.live.utils;

public class Constants {
    // Firestore Collections
    public static final String COLLECTION_MOSQUES = "mosques";
    public static final String COLLECTION_STREAMS = "streams";

    // SharedPreferences
    public static final String PREFS_NAME = "waqt_prefs";
    public static final String KEY_FIRST_LAUNCH = "first_launch";
    public static final String KEY_CALC_METHOD = "calculation_method";
    public static final String KEY_LATITUDE = "last_latitude";
    public static final String KEY_LONGITUDE = "last_longitude";
    public static final String KEY_MADHAB = "selected_madhab";

    // Notification
    public static final String CHANNEL_PRAYER = "prayer_channel";
    public static final String CHANNEL_LIVE = "live_channel";
    public static final int NOTIFICATION_ID_PRAYER = 1001;
    public static final int NOTIFICATION_ID_LIVE = 2001;

    // Overpass API
    public static final String OVERPASS_BASE_URL = "https://overpass-api.de/api/";
    public static final int MOSQUE_SEARCH_RADIUS = 5000; // meters

    // NVIDIA NIM API (OpenAI-compatible)
    public static final String NVIDIA_BASE_URL = "https://integrate.api.nvidia.com/";
    public static final String NVIDIA_API_KEY = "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";
    public static final String NVIDIA_MODEL = "google/gemma-4-31b-it";

    // Kaaba coordinates (for Qibla calculation)
    public static final double KAABA_LATITUDE = 21.4225;
    public static final double KAABA_LONGITUDE = 39.8262;

    // Prayer names
    public static final String[] PRAYER_NAMES = {"Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"};

    // Request codes
    public static final int REQUEST_LOCATION_PERMISSION = 100;
    public static final int REQUEST_NOTIFICATION_PERMISSION = 101;
}
