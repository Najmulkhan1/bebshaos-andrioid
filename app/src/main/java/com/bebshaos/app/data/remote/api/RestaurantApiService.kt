package com.bebshaos.app.data.remote.api

import com.bebshaos.app.domain.model.FoodOrder
import com.bebshaos.app.domain.model.FoodOrderLine
import com.bebshaos.app.domain.model.RestaurantTable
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
data class DataEnvelope<T>(val data: T)

@Serializable
data class CreateTableRequest(val branchId: String, val name: String, val seats: Int)

@Serializable
data class CreateFoodOrderRequest(
    val branchId: String,
    val type: String,
    val tableId: String? = null,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val address: String? = null,
    val items: List<FoodOrderLine>
)

@Serializable
data class AddFoodItemsRequest(val items: List<FoodOrderLine>)

@Serializable
data class MoveTableRequest(val tableId: String)

@Serializable
data class FoodItemStatusRequest(val status: String)

@Serializable
data class CheckoutFoodOrderRequest(
    val customerId: String? = null,
    val discountAmount: Double,
    val taxAmount: Double,
    val paidAmount: Double
)

interface RestaurantApiService {
    @GET("restaurant/tables")
    suspend fun tables(@Query("branchId") branchId: String): Response<DataEnvelope<List<RestaurantTable>>>

    @POST("restaurant/tables")
    suspend fun createTable(@Body request: CreateTableRequest): Response<DataEnvelope<JsonElement>>

    @DELETE("restaurant/tables/{id}")
    suspend fun deleteTable(@Path("id") id: String): Response<DataEnvelope<JsonElement>>

    @GET("restaurant/orders?scope=today")
    suspend fun orders(@Query("branchId") branchId: String): Response<DataEnvelope<List<FoodOrder>>>

    @GET("restaurant/kitchen")
    suspend fun kitchen(@Query("branchId") branchId: String): Response<DataEnvelope<List<FoodOrder>>>

    @POST("restaurant/orders")
    suspend fun createOrder(@Body request: CreateFoodOrderRequest): Response<DataEnvelope<FoodOrder>>

    @POST("restaurant/orders/{id}/items")
    suspend fun addItems(@Path("id") id: String, @Body request: AddFoodItemsRequest): Response<DataEnvelope<FoodOrder>>

    @PATCH("restaurant/orders/{id}")
    suspend fun moveTable(@Path("id") id: String, @Body request: MoveTableRequest): Response<DataEnvelope<FoodOrder>>

    @PATCH("restaurant/orders/{id}/items/{itemId}")
    suspend fun setItemStatus(
        @Path("id") id: String, @Path("itemId") itemId: String, @Body request: FoodItemStatusRequest
    ): Response<DataEnvelope<FoodOrder>>

    @POST("restaurant/orders/{id}/cancel")
    suspend fun cancelOrder(@Path("id") id: String): Response<DataEnvelope<FoodOrder>>

    @POST("restaurant/orders/{id}/checkout")
    suspend fun checkout(@Path("id") id: String, @Body request: CheckoutFoodOrderRequest): Response<DataEnvelope<FoodOrder>>
}
