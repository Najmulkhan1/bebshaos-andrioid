package com.bebshaos.app.domain.repository

import com.bebshaos.app.domain.model.FoodOrder
import com.bebshaos.app.domain.model.FoodOrderLine
import com.bebshaos.app.domain.model.RestaurantTable
import java.math.BigDecimal

/** Restaurant orders are shared between waiters and the kitchen, so every call needs the internet. */
interface RestaurantRepository {
    suspend fun tables(branchId: String): Result<List<RestaurantTable>>
    suspend fun createTable(branchId: String, name: String, seats: Int): Result<Unit>
    suspend fun deleteTable(id: String): Result<Unit>

    /** Open orders and the ones closed today. */
    suspend fun orders(branchId: String): Result<List<FoodOrder>>
    suspend fun kitchen(branchId: String): Result<List<FoodOrder>>

    suspend fun createOrder(
        branchId: String, type: String, tableId: String?, customerName: String?, customerPhone: String?, address: String?,
        items: List<FoodOrderLine>
    ): Result<FoodOrder>

    suspend fun addItems(orderId: String, items: List<FoodOrderLine>): Result<FoodOrder>
    suspend fun moveTable(orderId: String, tableId: String): Result<FoodOrder>
    suspend fun setItemStatus(orderId: String, itemId: String, status: String): Result<FoodOrder>
    suspend fun cancelOrder(orderId: String): Result<FoodOrder>

    /** Safe to repeat: the server never bills one order twice. */
    suspend fun checkout(
        orderId: String, customerId: String?, discount: BigDecimal, vat: BigDecimal, paid: BigDecimal
    ): Result<FoodOrder>
}
