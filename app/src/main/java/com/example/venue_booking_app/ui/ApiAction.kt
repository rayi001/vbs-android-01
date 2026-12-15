package com.example.venue_booking_app.ui

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import retrofit2.Response

internal fun Response<*>.requireSuccess() {
    if (isSuccessful) return
    val raw = errorBody()?.string().orEmpty()
    val message = runCatching {
        val json = JsonParser.parseString(raw)
        if (json.isJsonPrimitive) json.asString
        else json.asJsonObject.get("message")?.asString
            ?: json.asJsonObject.get("errors")?.asJsonObject?.entrySet()
                ?.flatMap { it.value.asJsonArray.map { value -> value.asString } }?.joinToString(" ")
    }.getOrNull()
    throw IllegalStateException(message ?: when (code()) {
        401 -> "Your session expired. Please sign in again."
        403 -> "You do not have permission to perform this action."
        else -> "Request failed (HTTP ${code()}). Please try again."
    })
}

internal fun JsonElement?.actionMessage(fallback: String): String =
    runCatching { this?.asJsonObject?.get("message")?.asString }.getOrNull() ?: fallback
