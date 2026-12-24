package com.bebshaos.app.data.repository

import com.bebshaos.app.data.remote.api.AddFoodItemsRequest
import com.bebshaos.app.data.remote.api.CheckoutFoodOrderRequest
import com.bebshaos.app.data.remote.api.CreateFoodOrderRequest
import com.bebshaos.app.data.remote.api.CreateTableRequest
import com.bebshaos.app.data.remote.api.DataEnvelope
import com.bebshaos.app.data.remote.api.FoodItemStatusRequest
import com.bebshaos.app.data.remote.api.MoveTableRequest
import com.bebshaos.app.data.remote.api.RestaurantApiService
import com.bebshaos.app.data.remote.dto.ApiJson
import com.bebshaos.app.domain.model.FoodOrderLine
import com.bebshaos.app.domain.repository.RestaurantRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import retrofit2.Response
import java.math.BigDecimal

class RestaurantRepositoryImpl(private val api: RestaurantApiService) : RestaurantRepository {

    override suspend fun tables(branchId: String) = call { api.tables(branchId) }

    override suspend fun createTable(branchId: String, name: String, seats: Int) =
        call { api.createTable(CreateTableRequest(branchId, name, seats)) }.map { }

    override suspend fun deleteTable(id: String) = call { api.deleteTable(id) }.map { }

    override suspend fun orders(branchId: String) = call { api.orders(branchId) }

    override suspend fun kitchen(branchId: String) = call { api.kitchen(branchId) }

    override suspend fun createOrder(
        branchId: String, type: String, tableId: String?, customerName: String?, customerPhone: String?, address: String?,
        items: List<FoodOrderLine>
    ) = call { api.createOrder(CreateFoodOrderRequest(branchId, type, tableId, customerName, customerPhone, address, items)) }

    override suspend fun addItems(orderId: String, items: List<FoodOrderLine>) =
        call { api.addItems(orderId, AddFoodItemsRequest(items)) }

    override suspend fun moveTable(orderId: String, tableId: String) =
        call { api.moveTable(orderId, MoveTableRequest(tableId)) }

    override suspend fun setItemStatus(orderId: String, itemId: String, status: String) =
        call { api.setItemStatus(orderId, itemId, FoodItemStatusRequest(status)) }

    override suspend fun cancelOrder(orderId: String) = call { api.cancelOrder(orderId) }

    override suspend fun checkout(
        orderId: String, customerId: String?, discount: BigDecimal, vat: BigDecimal, paid: BigDecimal
    ) = call {
        api.checkout(orderId, CheckoutFoodOrderRequest(customerId, discount.toDouble(), vat.toDouble(), paid.toDouble()))
    }

    private suspend fun <T> call(request: suspend () -> Response<DataEnvelope<T>>): Result<T> = withContext(Dispatchers.IO) {
        try {
            val response = request()
            val body = response.body()
            if (response.isSuccessful && body != null) Result.success(body.data)
            else Result.failure(Exception(message(response)))
        } catch (e: java.io.IOException) {
            Result.failure(Exception("ইন্টারনেট সংযোগ নেই। অর্ডার নিতে ইন্টারনেট লাগবে।"))
        } catch (e: SerializationException) {
            Result.failure(Exception("সার্ভারের উত্তর পড়া যায়নি, আবার চেষ্টা করুন"))
        }
    }

    /** The server explains refusals in Bangla followed by English in brackets; show only the Bangla. */
    private fun message(response: Response<*>): String {
        if (response.code() == 403) return "এই কাজের অনুমতি নেই"
        val text = runCatching {
            when (val m = ApiJson.parseToJsonElement(response.errorBody()!!.string()).jsonObject["message"]) {
                is JsonArray -> (m.firstOrNull() as? JsonPrimitive)?.contentOrNull
                is JsonPrimitive -> m.contentOrNull
                else -> null
            }
        }.getOrNull()
        return text?.replace(Regex("""\s*\([A-Za-z][^)]*\)\s*$"""), "")?.takeIf { it.isNotBlank() }
            ?: "কাজটি হয়নি (${response.code()})"
    }
}
