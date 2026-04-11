package com.namazwaqt.live.api

data class GeminiResponse(
    var candidates: List<Candidate>? = null
) {
    val text: String?
        get() = candidates?.getOrNull(0)?.content?.parts?.getOrNull(0)?.text

    data class Candidate(var content: Content? = null)
    data class Content(var parts: List<Part>? = null)
    data class Part(var text: String? = null)
}
