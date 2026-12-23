package com.bebshaos.app.domain.model

import kotlinx.serialization.Serializable
import java.math.BigDecimal

/** The shop's current rate for one metal and purity. Amounts arrive as decimal strings. */
@Serializable
data class MetalRate(
    val metal: String,
    val purity: String,
    val ratePerBhori: String,
    val createdAt: String = ""
) {
    val rate: BigDecimal get() = ratePerBhori.toBigDecimalOrNull() ?: BigDecimal.ZERO
}

/** What makes a product priced by weight. */
data class ProductMetal(
    val type: String,
    val purity: String,
    val weightGrams: Double,
    val makingChargeType: String? = null,
    val makingCharge: Double = 0.0,
    val stonePrice: Double = 0.0
)

/** Sent when a product is saved: [metal] null turns it back into a normally priced product. */
data class ProductMetalChange(val metal: ProductMetal?)

data class MetalPricing(
    val ratePerBhori: BigDecimal,
    val metalValue: BigDecimal,
    val makingCharge: BigDecimal,
    val stonePrice: BigDecimal
) {
    val total: BigDecimal get() = metalValue.add(makingCharge).add(stonePrice)
}

/** Weight, purity and charges of a sold item, as they were at the sale. */
data class SaleMetal(
    val type: String,
    val purity: String,
    val weightGrams: BigDecimal,
    val ratePerBhori: BigDecimal? = null,
    val makingCharge: BigDecimal? = null,
    val stonePrice: BigDecimal? = null
)

fun Product.saleMetal(): SaleMetal? = metal?.let {
    SaleMetal(
        it.type, it.purity, BigDecimal.valueOf(it.weightGrams),
        metalPricing?.ratePerBhori, metalPricing?.makingCharge, metalPricing?.stonePrice
    )
}
