package com.bebshaos.app.util

import com.bebshaos.app.domain.model.MetalPricing
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.domain.model.Product
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** ভরি-আনা-রতি-পয়েন্ট. 1 ভরি = 16 আনা = 96 রতি = 960 পয়েন্ট = 11.664 g. */
data class BhoriWeight(val bhori: Int = 0, val ana: Int = 0, val roti: Int = 0, val point: Int = 0)

/** Gold and silver by weight. The price rule matches the server (metal-price.ts) and the web app (jewellery.ts). */
object Jewellery {
    val GRAMS_PER_BHORI: BigDecimal = BigDecimal("11.664")
    private val POINTS_PER_BHORI = BigDecimal(960)
    private val HUNDRED = BigDecimal(100)

    /**
     * BAJUS deductions for old gold since 22 November 2026, on the metal value only (no making
     * charge or stones). They change by notice, so the calculator lets the shop type its own.
     */
    const val OLD_GOLD_EXCHANGE_PERCENT = 9
    const val OLD_GOLD_BUY_PERCENT = 15

    /** Everyday weights: points (960 = 1 ভরি), name, and what it equals. */
    val weightSteps: List<Triple<Int, String, String>> = listOf(
        Triple(1, "১ পয়েন্ট", ""),
        Triple(10, "১ রতি", "১০ পয়েন্ট"),
        Triple(60, "১ আনা", "৬ রতি"),
        Triple(120, "২ আনা", "১২ রতি"),
        Triple(240, "৪ আনা", "সিকি ভরি"),
        Triple(480, "৮ আনা", "আধা ভরি"),
        Triple(720, "১২ আনা", "পৌনে এক ভরি"),
        Triple(960, "১ ভরি", "১৬ আনা বা ৯৬ রতি")
    )

    /** Price of a weight given in points, without making charge. */
    fun pointsPrice(points: Int, ratePerBhori: BigDecimal): BigDecimal =
        ratePerBhori.multiply(BigDecimal(points)).divide(POINTS_PER_BHORI, 2, RoundingMode.HALF_UP)

    val metals: List<Pair<String, String>> = listOf("GOLD" to "সোনা", "SILVER" to "রুপা")
    val purities: List<Pair<String, String>> = listOf(
        "K24" to "২৪ ক্যারেট",
        "K22" to "২২ ক্যারেট",
        "K21" to "২১ ক্যারেট",
        "K18" to "১৮ ক্যারেট",
        "TRADITIONAL" to "সনাতন"
    )
    val makingChargeTypes: List<Pair<String, String>> = listOf(
        "PER_GRAM" to "প্রতি গ্রাম (৳)",
        "PER_BHORI" to "প্রতি ভরি (৳)",
        "FIXED" to "প্রতি পিস (৳)",
        "PERCENT" to "ধাতুর দামের %"
    )

    /** Reads a typed number, Bangla digits included; null when blank or not a number. */
    fun number(text: String): BigDecimal? =
        text.trim().map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("").toBigDecimalOrNull()

    fun plain(value: BigDecimal): String =
        if (value.signum() == 0) "0" else value.stripTrailingZeros().toPlainString()

    fun gramsToBhori(grams: BigDecimal): BhoriWeight {
        // Nearest point (about 0.012 g), the smallest unit shops weigh in
        var points = grams.multiply(POINTS_PER_BHORI).divide(GRAMS_PER_BHORI, 0, RoundingMode.HALF_UP).toInt()
        fun take(size: Int): Int = (points / size).also { points -= it * size }
        return BhoriWeight(take(960), take(60), take(10), points)
    }

    fun bhoriToGrams(w: BhoriWeight): BigDecimal =
        BigDecimal(w.bhori * 960L + w.ana * 60L + w.roti * 10L + w.point)
            .multiply(GRAMS_PER_BHORI)
            .divide(POINTS_PER_BHORI, 4, RoundingMode.HALF_UP)

    /** Price of one piece: weight x rate + making charge + stones, each rounded to paisa. */
    fun price(
        grams: BigDecimal,
        ratePerBhori: BigDecimal,
        makingChargeType: String?,
        makingCharge: BigDecimal,
        stonePrice: BigDecimal
    ): MetalPricing {
        val metalValue = grams.multiply(ratePerBhori).divide(GRAMS_PER_BHORI, 2, RoundingMode.HALF_UP)
        val making = when (makingChargeType) {
            "PER_GRAM" -> makingCharge.multiply(grams).setScale(2, RoundingMode.HALF_UP)
            "PER_BHORI" -> makingCharge.multiply(grams).divide(GRAMS_PER_BHORI, 2, RoundingMode.HALF_UP)
            "PERCENT" -> metalValue.multiply(makingCharge).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            else -> makingCharge.setScale(2, RoundingMode.HALF_UP)
        }
        return MetalPricing(ratePerBhori, metalValue, making, stonePrice.setScale(2, RoundingMode.HALF_UP))
    }

    fun findRate(rates: List<MetalRate>, metal: String?, purity: String?): MetalRate? =
        rates.firstOrNull { it.metal == metal && it.purity == purity }

    /** Adds today's price to a gold/silver product; other products, or a missing rate, come back unchanged. */
    fun withPrice(product: Product, rates: List<MetalRate>): Product {
        val metal = product.metal ?: return product
        val rate = findRate(rates, metal.type, metal.purity) ?: return product
        return product.copy(
            metalPricing = price(
                BigDecimal.valueOf(metal.weightGrams), rate.rate, metal.makingChargeType,
                BigDecimal.valueOf(metal.makingCharge), BigDecimal.valueOf(metal.stonePrice)
            )
        )
    }

    private fun label(list: List<Pair<String, String>>, key: String?) = list.firstOrNull { it.first == key }?.second

    /** "২২ ক্যারেট সোনা" */
    fun metalLabel(metal: String?, purity: String?): String =
        listOfNotNull(label(purities, purity), label(metals, metal)).joinToString(" ")

    /** "১ ভরি ২ আনা (13.122 গ্রাম)" */
    fun weightLabel(grams: BigDecimal): String {
        val w = gramsToBhori(grams)
        val parts = listOf(w.bhori to "ভরি", w.ana to "আনা", w.roti to "রতি", w.point to "পয়েন্ট")
            .filter { it.first > 0 }.joinToString(" ") { "${it.first} ${it.second}" }
        val gramText = "${plain(grams)} গ্রাম"
        return if (parts.isEmpty()) gramText else "$parts ($gramText)"
    }

    /** "২২ ক্যারেট সোনা · 4 আনা (2.916 গ্রাম)", or "" for other products. */
    fun line(product: Product): String = product.metal?.let {
        "${metalLabel(it.type, it.purity)} · ${weightLabel(BigDecimal.valueOf(it.weightGrams))}"
    }.orEmpty()

    /** True when none of the rates was saved today. */
    fun isStale(rates: List<MetalRate>, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): Boolean =
        rates.none { r -> runCatching { Instant.parse(r.createdAt).atZone(zone).toLocalDate() == today }.getOrDefault(false) }
}
