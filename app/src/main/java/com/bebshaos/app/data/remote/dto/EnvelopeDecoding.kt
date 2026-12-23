package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/** Same settings as the Retrofit converter in AppContainer. */
val ApiJson: Json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
}

/**
 * The backend's ResponseInterceptor wraps every body as `{ success, data, meta }`.
 * Decodes `data` when the body has that wrapper, otherwise the body itself, so a call
 * keeps working if an endpoint ever bypasses the interceptor.
 */
inline fun <reified T> JsonElement.decodeDataOrSelf(json: Json = ApiJson): T {
    val payload = (this as? JsonObject)?.get("data")?.takeIf { it !is JsonNull && "success" in this } ?: this
    return json.decodeFromJsonElement(payload)
}
