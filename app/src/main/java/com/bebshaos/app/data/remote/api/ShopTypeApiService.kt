package com.bebshaos.app.data.remote.api

import com.bebshaos.app.data.remote.dto.ProductDto
import com.bebshaos.app.domain.model.FuelDip
import com.bebshaos.app.domain.model.FuelDipInput
import com.bebshaos.app.domain.model.FuelReadingInput
import com.bebshaos.app.domain.model.FuelShift
import com.bebshaos.app.domain.model.FuelStation
import com.bebshaos.app.domain.model.SerialRecord
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class RegisterSerialsRequest(val branchId: String, val productId: String, val serials: List<String>)

@Serializable
data class VariantRequest(val size: String? = null, val color: String? = null, val barcode: String? = null, val sellingPrice: Double)

@Serializable
data class CreateVariantsRequest(
    val name: String,
    val categoryId: String? = null,
    val brand: String? = null,
    val unit: String,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val variantGroup: String? = null,
    val variants: List<VariantRequest>
)

@Serializable
data class CreateFuelTankRequest(val branchId: String, val productId: String, val name: String, val capacity: Double)

@Serializable
data class CreateFuelNozzleRequest(val tankId: String, val name: String, val meter: Double)

@Serializable
data class FuelMeterRequest(val meter: Double)

@Serializable
data class OpenFuelShiftRequest(val branchId: String, val attendant: String? = null)

@Serializable
data class CloseFuelShiftRequest(val readings: List<FuelReadingInput>, val countedCash: Double? = null, val note: String? = null)

@Serializable
data class FuelDipsRequest(val branchId: String, val dips: List<FuelDipInput>)

/** IMEI numbers (electronics), sizes and colors (clothing) and fuel stations. */
interface ShopTypeApiService {
    @GET("serials")
    suspend fun serials(@Query("search") search: String?, @Query("page") page: Int, @Query("limit") limit: Int): Response<DataEnvelope<List<SerialRecord>>>

    @POST("serials")
    suspend fun registerSerials(@Body request: RegisterSerialsRequest): Response<DataEnvelope<JsonElement>>

    @DELETE("serials/{id}")
    suspend fun deleteSerial(@Path("id") id: String): Response<DataEnvelope<JsonElement>>

    @POST("products/variants")
    suspend fun createVariants(@Body request: CreateVariantsRequest): Response<DataEnvelope<List<ProductDto>>>

    @GET("fuel/station")
    suspend fun station(@Query("branchId") branchId: String): Response<DataEnvelope<FuelStation>>

    @POST("fuel/tanks")
    suspend fun createTank(@Body request: CreateFuelTankRequest): Response<DataEnvelope<JsonElement>>

    @DELETE("fuel/tanks/{id}")
    suspend fun deleteTank(@Path("id") id: String): Response<DataEnvelope<JsonElement>>

    @POST("fuel/nozzles")
    suspend fun createNozzle(@Body request: CreateFuelNozzleRequest): Response<DataEnvelope<JsonElement>>

    @PATCH("fuel/nozzles/{id}")
    suspend fun setMeter(@Path("id") id: String, @Body request: FuelMeterRequest): Response<DataEnvelope<JsonElement>>

    @DELETE("fuel/nozzles/{id}")
    suspend fun deleteNozzle(@Path("id") id: String): Response<DataEnvelope<JsonElement>>

    @GET("fuel/shifts")
    suspend fun shifts(@Query("branchId") branchId: String): Response<DataEnvelope<List<FuelShift>>>

    @POST("fuel/shifts")
    suspend fun openShift(@Body request: OpenFuelShiftRequest): Response<DataEnvelope<FuelShift>>

    @POST("fuel/shifts/{id}/close")
    suspend fun closeShift(@Path("id") id: String, @Body request: CloseFuelShiftRequest): Response<DataEnvelope<FuelShift>>

    @GET("fuel/dips")
    suspend fun dips(@Query("branchId") branchId: String): Response<DataEnvelope<List<FuelDip>>>

    @POST("fuel/dips")
    suspend fun recordDips(@Body request: FuelDipsRequest): Response<DataEnvelope<JsonElement>>
}
