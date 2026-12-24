package com.bebshaos.app.domain.model

import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.math.RoundingMode

object FoodOrderType {
    const val DINE_IN = "DINE_IN"
    const val TAKEAWAY = "TAKEAWAY"
    const val DELIVERY = "DELIVERY"
}

object FoodItemStatus {
    const val NEW = "NEW"
    const val PREPARING = "PREPARING"
    const val READY = "READY"
    const val SERVED = "SERVED"
    const val CANCELLED = "CANCELLED"
}

/** Amounts arrive as decimal strings. */
@Serializable
data class FoodOrderItem(
    val id: String,
    val productId: String,
    val name: String,
    val unitPrice: String,
    val quantity: Int,
    val note: String? = null,
    /** Kitchen ticket of the order this was sent on: 1, 2, 3… */
    val round: Int = 1,
    val status: String = FoodItemStatus.NEW,
    val createdAt: String = ""
) {
    val total: BigDecimal get() = (unitPrice.toBigDecimalOrNull() ?: BigDecimal.ZERO).multiply(BigDecimal(quantity))
}

@Serializable
data class FoodOrderSale(
    val id: String,
    val saleNumber: String = "",
    val totalAmount: String = "0",
    val paidAmount: String = "0"
)

@Serializable
data class FoodOrder(
    val id: String,
    val orderNumber: Int,
    val type: String,
    val status: String,
    val tableId: String? = null,
    val tableName: String? = null,
    val customerName: String? = null,
    val customerPhone: String? = null,
    val address: String? = null,
    val sale: FoodOrderSale? = null,
    val createdAt: String = "",
    val items: List<FoodOrderItem> = emptyList()
) {
    /** CHECKOUT is a bill that was interrupted; it can still be paid. */
    val isOpen: Boolean get() = status == "OPEN" || status == "CHECKOUT"
    val total: BigDecimal
        get() = items.filter { it.status != FoodItemStatus.CANCELLED }
            .fold(BigDecimal.ZERO) { sum, item -> sum.add(item.total) }
            .setScale(2, RoundingMode.HALF_UP)

    /** What staff call it: "T3", "পার্সেল • রহিম". */
    val title: String
        get() = when (type) {
            FoodOrderType.DINE_IN -> tableName ?: "টেবিল"
            else -> listOfNotNull(if (type == FoodOrderType.DELIVERY) "ডেলিভারি" else "পার্সেল", customerName).joinToString(" • ")
        }
}

@Serializable
data class RestaurantTable(
    val id: String,
    val name: String,
    val area: String? = null,
    val seats: Int = 4,
    val order: FoodOrder? = null
)

@Serializable
data class FoodOrderLine(val productId: String, val quantity: Int, val note: String? = null)

/** The bill's amounts: discount first, then VAT on what is left. */
data class FoodBill(val subtotal: BigDecimal, val discount: BigDecimal, val vat: BigDecimal) {
    val total: BigDecimal get() = subtotal.subtract(discount).add(vat)

    companion object {
        fun of(subtotal: BigDecimal, discount: BigDecimal, vatPercent: BigDecimal): FoodBill {
            val off = discount.setScale(2, RoundingMode.HALF_UP)
            val vat = subtotal.subtract(off).max(BigDecimal.ZERO).multiply(vatPercent)
                .divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
            return FoodBill(subtotal, off, vat)
        }
    }
}
