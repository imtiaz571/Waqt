package com.namazwaqt.live.api

data class NvidiaResponse(
    var choices: List<Choice>? = null
) {
    val text: String?
        get() = choices?.getOrNull(0)?.message?.content

    data class Choice(var message: Message? = null)
    data class Message(var role: String? = null, var content: String? = null)
}
