package com.bebshaos.app.data.repository

import com.bebshaos.app.data.remote.dto.ApiJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import retrofit2.Response

/** Runs a request that only works online and turns every failure into a message in Bangla. */
internal suspend fun <T : Any> apiCall(offline: String, request: suspend () -> Response<T>): Result<T> = withContext(Dispatchers.IO) {
    try {
        val response = request()
        val body = response.body()
        if (response.isSuccessful && body != null) Result.success(body)
        else Result.failure(Exception(refusal(response)))
    } catch (e: java.io.IOException) {
        Result.failure(Exception(offline))
    } catch (e: SerializationException) {
        Result.failure(Exception("সার্ভারের উত্তর পড়া যায়নি, আবার চেষ্টা করুন"))
    }
}

/** The server explains refusals in Bangla followed by English in brackets; show only the Bangla. */
private fun refusal(response: Response<*>): String {
    val text = runCatching {
        when (val m = ApiJson.parseToJsonElement(response.errorBody()!!.string()).jsonObject["message"]) {
            is JsonArray -> (m.firstOrNull() as? JsonPrimitive)?.contentOrNull
            is JsonPrimitive -> m.contentOrNull
            else -> null
        }
    }.getOrNull()
    if (response.code() == 403) {
        // The plan's limits also come as 403
        return if (text?.contains("limit reached") == true) "আপনার প্যাকেজের সীমা শেষ। বড় প্যাকেজ নিন।" else "এই কাজের অনুমতি নেই"
    }
    return text?.replace(Regex("""\s*\([A-Za-z][^)]*\)\s*$"""), "")?.takeIf { it.isNotBlank() }
        ?: "কাজটি হয়নি (${response.code()})"
}
