package com.gamenight.shared.protocol

import kotlinx.serialization.json.Json

val GameNightJson: Json = Json {
    classDiscriminator = "type"
    ignoreUnknownKeys = true
    encodeDefaults = true
}

fun encode(message: Message): String = GameNightJson.encodeToString(Message.serializer(), message)

/** null si el texto no es JSON válido o trae un tipo desconocido: el receptor lo ignora. */
fun decode(text: String): Message? = runCatching { GameNightJson.decodeFromString(Message.serializer(), text) }.getOrNull()
