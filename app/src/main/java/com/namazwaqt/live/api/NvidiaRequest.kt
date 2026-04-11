package com.namazwaqt.live.api

import com.google.gson.annotations.SerializedName

data class NvidiaRequest(
    var model: String,
    var messages: List<Message>,
    @SerializedName("max_tokens") var maxTokens: Int = 512,
    var temperature: Double = 0.1,
    @SerializedName("top_p") var topP: Double = 0.95,
    var stream: Boolean = false
) {
    constructor(model: String, userPrompt: String) : this(
        model = model,
        messages = listOf(Message("user", userPrompt))
    )

    data class Message(
        var role: String,
        var content: String
    )
}
