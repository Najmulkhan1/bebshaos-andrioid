package com.bebshaos.app.domain.model

import kotlinx.serialization.Serializable
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

// Amounts and litres arrive as decimal strings.
private fun String?.amount(): BigDecimal = this?.toBigDecimalOrNull() ?: BigDecimal.ZERO

// ─── IMEI / serial numbers ───────────────────────────────────────────────────

@Serializable
data class SerialProduct(val id: String, val name: String)

@Serializable
data class SerialCustomer(val name: String, val phone: String? = null)

@Serializable
data class SerialSale(val id: String, val saleNumber: String, val customer: SerialCustomer? = null)

@Serializable
data class SerialRecord(
    val id: String,
    val serialNo: String,
    val status: String,
    val product: SerialProduct,
    val soldAt: String? = null,
    val warrantyUntil: String? = null,
    val sale: SerialSale? = null
) {
    val isInStock: Boolean get() = status == "IN_STOCK"

    /** The warranty covers its last day; null when there is none. */
    fun warrantyHolds(today: LocalDate): Boolean? =
        warrantyUntil?.let { runCatching { !LocalDate.parse(it.take(10)).isBefore(today) }.getOrNull() }
}

// ─── Sizes and colors ────────────────────────────────────────────────────────

data class VariantInput(val size: String?, val color: String?, val sellingPrice: BigDecimal, val barcode: String? = null)

/** One design; with [variantGroup] the sizes/colors are added to an existing one. */
data class VariantDesign(
    val name: String,
    val categoryId: String?,
    val brand: String?,
    val unit: String,
    val purchasePrice: BigDecimal,
    val sellingPrice: BigDecimal,
    val variantGroup: String?
)

// ─── Fuel station ────────────────────────────────────────────────────────────

@Serializable
data class FuelNozzle(val id: String, val tankId: String, val name: String, val meter: String) {
    val meterNow: BigDecimal get() = meter.amount()
}

/** [stock] is for the whole fuel, across its tanks. */
@Serializable
data class FuelProduct(val id: String, val name: String, val sellingPrice: String = "0", val stock: String = "0")

@Serializable
data class FuelTank(
    val id: String,
    val name: String,
    val capacity: String,
    val productId: String,
    val product: FuelProduct,
    val nozzles: List<FuelNozzle> = emptyList()
)

@Serializable
data class FuelReading(
    val id: String,
    val nozzleId: String? = null,
    val nozzleName: String,
    val productId: String,
    val productName: String,
    val unitPrice: String,
    val opening: String,
    val closing: String? = null,
    val testLitres: String = "0"
) {
    val openingLitres: BigDecimal get() = opening.amount()
    /** What a closed shift pumped through this nozzle. */
    val litres: BigDecimal get() = closing.amount() - openingLitres - testLitres.amount()
}

@Serializable
data class FuelShiftSale(val id: String, val saleNumber: String, val status: String = "")

@Serializable
data class FuelShift(
    val id: String,
    val status: String,
    val attendant: String? = null,
    val openedAt: String,
    val closedAt: String? = null,
    val expectedCash: String? = null,
    val countedCash: String? = null,
    val note: String? = null,
    val readings: List<FuelReading> = emptyList(),
    val sale: FuelShiftSale? = null,
    /** Litres per product already billed at the counter during this shift. */
    val billed: Map<String, String> = emptyMap()
) {
    /** Cash counted less cash expected; null when it was not counted. */
    val cashGap: BigDecimal? get() = countedCash?.let { it.amount() - expectedCash.amount() }
}

@Serializable
data class FuelStation(val tanks: List<FuelTank> = emptyList(), val shift: FuelShift? = null)

@Serializable
data class FuelDip(val id: String, val productName: String, val measured: String, val book: String, val createdAt: String) {
    val difference: BigDecimal get() = measured.amount() - book.amount()
}

@Serializable
data class FuelReadingInput(val nozzleId: String, val closing: Double, val testLitres: Double)

@Serializable
data class FuelDipInput(val tankId: String, val litres: Double)

/** Litres and money of one fuel in the running shift. */
data class FuelLine(
    val productId: String,
    val name: String,
    val unitPrice: BigDecimal,
    val pumped: BigDecimal,
    val billed: BigDecimal
) {
    val amount: BigDecimal
        get() = (pumped - billed).max(BigDecimal.ZERO).multiply(unitPrice).setScale(2, RoundingMode.HALF_UP)
}

/** Sums the readings typed so far per fuel, less what was billed at the counter. Keys are nozzle ids. */
fun FuelShift.lines(closing: Map<String, BigDecimal>, test: Map<String, BigDecimal>): List<FuelLine> =
    readings.groupBy { it.productId }.map { (productId, rows) ->
        val pumped = rows.fold(BigDecimal.ZERO) { sum, r ->
            val end = closing[r.nozzleId] ?: return@fold sum
            sum + (end - r.openingLitres - (test[r.nozzleId] ?: BigDecimal.ZERO)).max(BigDecimal.ZERO)
        }
        FuelLine(productId, rows.first().productName, rows.first().unitPrice.amount(), pumped, billed[productId].amount())
    }
