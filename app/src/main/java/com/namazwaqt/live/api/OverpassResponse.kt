package com.namazwaqt.live.api

data class OverpassResponse(
    val elements: List<Element>? = null
) {
    data class Element(
        val id: Long,
        val type: String?,
        val lat: Double,
        val lon: Double,
        val center: Center?,
        val tags: Map<String, String>?
    )

    data class Center(
        val lat: Double,
        val lon: Double
    )
}
