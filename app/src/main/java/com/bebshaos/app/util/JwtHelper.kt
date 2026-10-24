package com.bebshaos.app.util

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.Base64

object JwtHelper {
    private val json = Json { ignoreUnknownKeys = true }

    fun extractSessionId(jwtToken: String): String? {
        return try {
            val parts = jwtToken.split(".")
            if (parts.size < 2) return null
            val base64Part = parts[1]
            val decoder = Base64.getUrlDecoder()
            val payloadBytes = decoder.decode(base64Part)
            val payloadString = String(payloadBytes, Charsets.UTF_8)
            val jsonObject = json.parseToJsonElement(payloadString).jsonObject
            jsonObject["sessionId"]?.jsonPrimitive?.content
        } catch (_: Exception) {
            null
        }
    }
}
