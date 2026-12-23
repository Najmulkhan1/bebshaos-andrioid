package com.bebshaos.app.data.repository

import android.content.SharedPreferences
import com.bebshaos.app.data.remote.api.MetalRateApiService
import com.bebshaos.app.data.remote.api.MetalRateInputDto
import com.bebshaos.app.data.remote.api.MetalRatesEnvelope
import com.bebshaos.app.data.remote.api.SetMetalRatesRequestDto
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.domain.repository.MetalRateRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.util.concurrent.ConcurrentHashMap

class MetalRateRepositoryImpl(
    private val api: MetalRateApiService,
    private val prefs: SharedPreferences? = null,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : MetalRateRepository {

    private val rates = ConcurrentHashMap<String, MutableStateFlow<List<MetalRate>>>()

    private fun flowFor(organizationId: String) = rates.getOrPut(organizationId) {
        val saved = prefs?.getString(key(organizationId), null)
        MutableStateFlow(
            saved?.let { runCatching { json.decodeFromString<List<MetalRate>>(it) }.getOrNull() }.orEmpty()
        )
    }

    private fun key(organizationId: String) = "metal_rates_$organizationId"

    override fun observeRates(organizationId: String): Flow<List<MetalRate>> = flowFor(organizationId)

    override suspend fun refresh(organizationId: String) = call(organizationId, "রেট আনা যায়নি") { api.getRates() }

    override suspend fun setRates(organizationId: String, rates: List<MetalRate>) =
        call(organizationId, "রেট সেভ হয়নি") {
            api.setRates(SetMetalRatesRequestDto(rates.map { MetalRateInputDto(it.metal, it.purity, it.rate.toDouble()) }))
        }

    private suspend fun call(
        organizationId: String,
        failure: String,
        request: suspend () -> Response<MetalRatesEnvelope>
    ): Result<List<MetalRate>> = withContext(Dispatchers.IO) {
        try {
            val response = request()
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                val hint = if (response.code() == 403) "রেট বদলানোর অনুমতি নেই" else "$failure (${response.code()})"
                return@withContext Result.failure(Exception(hint))
            }
            flowFor(organizationId).value = body.data
            prefs?.edit()?.putString(key(organizationId), json.encodeToString(body.data))?.apply()
            Result.success(body.data)
        } catch (e: java.io.IOException) {
            Result.failure(Exception("$failure, ইন্টারনেট সংযোগ দেখুন"))
        }
    }
}
