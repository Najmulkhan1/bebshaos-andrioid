package com.bebshaos.app.data.remote.api

import com.bebshaos.app.domain.model.MetalRate
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

@Serializable
data class MetalRatesEnvelope(val success: Boolean? = true, val data: List<MetalRate> = emptyList())

@Serializable
data class MetalRateInputDto(val metal: String, val purity: String, val ratePerBhori: Double)

@Serializable
data class SetMetalRatesRequestDto(val rates: List<MetalRateInputDto>)

interface MetalRateApiService {
    @GET("metal-rates")
    suspend fun getRates(): Response<MetalRatesEnvelope>

    @POST("metal-rates")
    suspend fun setRates(@Body request: SetMetalRatesRequestDto): Response<MetalRatesEnvelope>
}
