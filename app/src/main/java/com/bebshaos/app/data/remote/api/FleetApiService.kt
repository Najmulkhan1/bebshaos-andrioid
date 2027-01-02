package com.bebshaos.app.data.remote.api

import com.bebshaos.app.domain.model.FleetEntries
import com.bebshaos.app.domain.model.FleetLimits
import com.bebshaos.app.domain.model.FleetSummary
import com.bebshaos.app.domain.model.FleetVehicle
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** No defaults: an emptied box must reach the server as null, and fields equal to their default are left out. */
@Serializable
data class VehicleRequest(
    val branchId: String,
    val type: String,
    val plate: String,
    val model: String?,
    val driverName: String?,
    val driverPhone: String?,
    val odometer: Int?,
    val nextServiceKm: Int?,
    val fitnessExpiry: String?,
    val taxTokenExpiry: String?,
    val insuranceExpiry: String?,
    val routePermitExpiry: String?,
    val note: String?
)

@Serializable
data class ArchiveVehicleRequest(val archived: Boolean)

@Serializable
data class TripRequest(
    val vehicleId: String,
    val kind: String,
    val date: String,
    val amount: Double,
    val paidAmount: Double,
    val paymentMethod: String,
    val idempotencyKey: String,
    val fromPlace: String? = null,
    val toPlace: String? = null,
    val customerId: String? = null,
    val note: String? = null
)

@Serializable
data class CostRequest(
    val vehicleId: String,
    val type: String,
    val date: String,
    val amount: Double,
    val paymentMethod: String,
    val idempotencyKey: String,
    val litres: Double? = null,
    val odometer: Int? = null,
    val note: String? = null
)

interface FleetApiService {
    @GET("fleet/vehicles")
    suspend fun vehicles(): Response<DataEnvelope<List<FleetVehicle>>>

    @GET("fleet/limits")
    suspend fun limits(): Response<DataEnvelope<FleetLimits>>

    @POST("fleet/vehicles")
    suspend fun createVehicle(@Body body: VehicleRequest): Response<DataEnvelope<FleetVehicle>>

    @PATCH("fleet/vehicles/{id}")
    suspend fun updateVehicle(@Path("id") id: String, @Body body: VehicleRequest): Response<DataEnvelope<FleetVehicle>>

    @PATCH("fleet/vehicles/{id}")
    suspend fun archiveVehicle(@Path("id") id: String, @Body body: ArchiveVehicleRequest): Response<DataEnvelope<FleetVehicle>>

    @GET("fleet/summary")
    suspend fun summary(@Query("from") from: String, @Query("to") to: String): Response<DataEnvelope<FleetSummary>>

    @GET("fleet/vehicles/{id}/entries")
    suspend fun entries(@Path("id") id: String, @Query("from") from: String, @Query("to") to: String): Response<DataEnvelope<FleetEntries>>

    @POST("fleet/trips")
    suspend fun createTrip(@Body body: TripRequest): Response<DataEnvelope<JsonElement>>

    @POST("fleet/trips/{id}/cancel")
    suspend fun cancelTrip(@Path("id") id: String): Response<DataEnvelope<JsonElement>>

    @POST("fleet/costs")
    suspend fun createCost(@Body body: CostRequest): Response<DataEnvelope<JsonElement>>

    @POST("fleet/costs/{id}/cancel")
    suspend fun cancelCost(@Path("id") id: String): Response<DataEnvelope<JsonElement>>
}
