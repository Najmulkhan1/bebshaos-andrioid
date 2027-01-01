package com.bebshaos.app.util

import java.math.BigDecimal
import java.math.RoundingMode

/** Loose goods: which units sell in fractions, and how a quantity is typed and shown. Same rules as the web app (src/lib/units.ts). */
object Quantities {

    // Weight, volume and length. Anything else (pcs, box, hali, sack) is counted, so it only sells whole.
    private val MEASURED_UNITS = setOf(
        "kg", "kgs", "kilo", "kilogram", "কেজি",
        "g", "gm", "gms", "gram", "grams", "গ্রাম",
        "l", "lt", "ltr", "litre", "liter", "litres", "liters", "লিটার",
        "ml", "মিলি",
        "m", "mtr", "metre", "meter", "metres", "meters", "মিটার",
        "cm",
        "gaj", "goj", "yard", "yards", "yd", "গজ",
        "ft", "foot", "feet", "ফুট", "ফিট",
        "inch", "inches", "ইঞ্চি",
        "ton", "টন", "mon", "maund", "মণ"
    )

    /** True for units that can be sold in fractions, e.g. 1.5 kg. */
    fun isMeasured(unit: String?): Boolean =
        unit.orEmpty().trim().lowercase().removeSuffix(".") in MEASURED_UNITS

    /** Keeps digits (Bangla ones become English) and, for measured units, one dot with up to 3 decimals. */
    fun clean(raw: String, measured: Boolean): String {
        val typed = raw.map { if (it in '০'..'৯') '0' + (it - '০') else it }
            .filter { it in '0'..'9' || it == '.' }
            .joinToString("")
        val whole = typed.substringBefore('.').take(7)
        if (!measured || '.' !in typed) return whole
        return whole + "." + typed.substringAfter('.').replace(".", "").take(3)
    }

    /** The typed quantity, or null while it is empty, unfinished or zero. */
    fun parse(text: String): BigDecimal? = text.toBigDecimalOrNull()?.takeIf { it.signum() > 0 }

    /** 2, 1.5, 0.25: no trailing zeros. */
    fun text(quantity: BigDecimal): String = quantity.stripTrailingZeros().toPlainString()

    fun text(quantity: Double): String = text(decimal(quantity))

    /** Drops float noise (0.3 - 0.1). The server stores quantities with 4 decimals. */
    fun round(quantity: Double): Double = decimal(quantity).toDouble()

    private fun decimal(quantity: Double) = BigDecimal.valueOf(quantity).setScale(4, RoundingMode.HALF_UP)

    /** "1.5 KG" for loose goods, just "2" for counted ones. */
    fun receiptText(quantity: Double, unit: String): String =
        if (isMeasured(unit)) "${text(quantity)} $unit" else text(quantity)
}
