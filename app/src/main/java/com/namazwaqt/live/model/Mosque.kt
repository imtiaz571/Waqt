package com.namazwaqt.live.model

data class Mosque(
    var id: String? = null,
    var name: String? = null,
    var address: String? = null,
    var contactNumber: String? = null,
    var streamUrl: String? = null,
    var latitude: Double = 0.0,
    var longitude: Double = 0.0,
    var distance: Double = 0.0,
    var roadDistance: Double = 0.0, // distance in meters
    var duration: Int = 0, // duration in seconds
    var isLive: Boolean = false,
    
    // Jamaat times
    var fajrJamaat: String? = null,
    var dhuhrJamaat: String? = null,
    var asrJamaat: String? = null,
    var maghribJamaat: String? = null,
    var ishaJamaat: String? = null,
    var jummahJamaat: String? = null
) {
    fun getFormattedDistance(): String {
        val distToUse = if (roadDistance > 0) roadDistance else distance
        val label = if (roadDistance > 0) " (Road)" else ""
        
        return if (distToUse < 1000) {
            String.format("~ %.0f m%s", distToUse, label)
        } else {
            String.format("~ %.1f km%s", distToUse / 1000, label)
        }
    }

    fun getFormattedDuration(): String {
        if (duration <= 0) return ""
        val mins = duration / 60
        return if (mins < 1) "< 1 min" else "$mins mins"
    }
}
