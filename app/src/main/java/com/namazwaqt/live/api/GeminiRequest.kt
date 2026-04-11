package com.namazwaqt.live.api

data class GeminiRequest(
    var contents: List<Content>,
    var generationConfig: GenerationConfig
) {
    constructor(text: String) : this(
        contents = listOf(Content(listOf(Part(text)))),
        generationConfig = GenerationConfig("application/json")
    )

    data class Content(var parts: List<Part>)
    data class Part(var text: String)
    data class GenerationConfig(var responseMimeType: String)
}
