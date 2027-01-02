package com.bebshaos.app.data.repository

import com.bebshaos.app.data.remote.api.ArchiveVehicleRequest
import com.bebshaos.app.data.remote.api.CostRequest
import com.bebshaos.app.data.remote.api.DataEnvelope
import com.bebshaos.app.data.remote.api.FleetApiService
import com.bebshaos.app.data.remote.api.TripRequest
import com.bebshaos.app.data.remote.api.VehicleRequest
import com.bebshaos.app.data.remote.dto.ApiJson
import com.bebshaos.app.domain.repository.FleetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import retrofit2.Response
import java.time.YearMonth

class FleetRepositoryImpl(private val api: FleetApiService) : FleetRepository {

    override suspend fun vehicles() = call { api.vehicles() }

    override suspend fun limits() = call { api.limits() }

    override suspend fun saveVehicle(id: String?, request: VehicleRequest) =
        call { if (id == null) api.createVehicle(request) else api.updateVehicle(id, request) }

    override suspend fun setArchived(id: String, archived: Boolean) = call { api.archiveVehicle(id, ArchiveVehicleRequest(archived)) }

    override suspend fun summary(month: YearMonth) = call { api.summary(month.atDay(1).toString(), month.atEndOfMonth().toString()) }

    override suspend fun entries(vehicleId: String, month: YearMonth) =
        call { api.entries(vehicleId, month.atDay(1).toString(), month.atEndOfMonth().toString()) }

    override suspend fun addTrip(request: TripRequest) = call { api.createTrip(request) }.map { }
    override suspend fun addCost(request: CostRequest) = call { api.createCost(request) }.map { }
    override suspend fun cancelTrip(id: String) = call { api.cancelTrip(id) }.map { }
    override suspend fun cancelCost(id: String) = call { api.cancelCost(id) }.map { }

    private suspend fun <T> call(request: suspend () -> Response<DataEnvelope<T>>): Result<T> = withContext(Dispatchers.IO) {
        try {
            val response = request()
            val body = response.body()
            if (response.isSuccessful && body != null) Result.success(body.data)
            else Result.failure(Exception(message(response)))
        } catch (e: java.io.IOException) {
            Result.failure(Exception("ইন্টারনেট সংযোগ নেই। গাড়ির হিসাবে ইন্টারনেট লাগবে।"))
        } catch (e: SerializationException) {
            Result.failure(Exception("সার্ভারের উত্তর পড়া যায়নি, আবার চেষ্টা করুন"))
        }
    }

    /** The server explains refusals in Bangla followed by English in brackets; show only the Bangla. */
    private fun message(response: Response<*>): String {
        val text = runCatching {
            when (val m = ApiJson.parseToJsonElement(response.errorBody()!!.string()).jsonObject["message"]) {
                is JsonArray -> (m.firstOrNull() as? JsonPrimitive)?.contentOrNull
                is JsonPrimitive -> m.contentOrNull
                else -> null
            }
        }.getOrNull()
        // A plan that has run out is explained in Bangla; a missing permission only in English
        if (response.code() == 403 && text?.any { it in '\u0980'..'\u09FF' } != true) return "এই কাজের অনুমতি নেই"
        return text?.replace(Regex("""\s*\([A-Za-z][^)]*\)\s*$"""), "")?.takeIf { it.isNotBlank() }
            ?: "কাজটি হয়নি (${response.code()})"
    }
}
