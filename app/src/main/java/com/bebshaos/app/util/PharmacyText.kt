package com.bebshaos.app.util

import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.ProductPack
import java.math.BigDecimal

/** Pharmacy labels, kept the same as the web app (src/lib/medicine.ts and units.ts). */
object PharmacyText {

    val dosageForms: List<Pair<String, String>> = listOf(
        "TABLET" to "ট্যাবলেট",
        "CAPSULE" to "ক্যাপসুল",
        "SYRUP" to "সিরাপ",
        "SUSPENSION" to "সাসপেনশন",
        "INJECTION" to "ইনজেকশন",
        "DROPS" to "ড্রপ",
        "CREAM" to "ক্রিম",
        "OINTMENT" to "মলম",
        "GEL" to "জেল",
        "INHALER" to "ইনহেলার",
        "SUPPOSITORY" to "সাপোজিটরি",
        "POWDER" to "পাউডার",
        "SACHET" to "স্যাশে"
    )

    fun dosageFormLabel(value: String?): String? {
        if (value.isNullOrBlank()) return null
        return dosageForms.firstOrNull { it.first.equals(value, ignoreCase = true) }?.second ?: value
    }

    /** "Paracetamol 500mg · ট্যাবলেট", or "" when the product has no medicine info. */
    fun medicineLine(product: Product): String {
        val head = listOfNotNull(
            product.genericName?.takeIf { it.isNotBlank() },
            product.strength?.takeIf { it.isNotBlank() }
        ).joinToString(" ")
        return listOfNotNull(head.takeIf { it.isNotBlank() }, dosageFormLabel(product.dosageForm))
            .joinToString(" · ")
    }

    /** "র‍্যাক A · সারি 3", or "" when no shelf location is set. */
    fun shelfLabel(product: Product): String = listOfNotNull(
        product.rack?.takeIf { it.isNotBlank() }?.let { "র‍্যাক $it" },
        product.shelfRow?.takeIf { it.isNotBlank() }?.let { "সারি $it" }
    ).joinToString(" · ")

    fun baseUnitLabel(unit: String?): String = when (unit?.lowercase()) {
        null, "", "pcs", "piece", "pieces" -> "পিস"
        else -> unit
    }

    /** 123 with packs (পাতা 10, বক্স 100) -> "1 বক্স + 2 পাতা + 3 পিস". A fraction stays with the base unit: "1 বস্তা + 2.5 kg". Plain number when there are no packs. */
    fun formatPackQuantity(quantity: Double, packs: List<ProductPack>, unit: String?): String {
        val base = baseUnitLabel(unit)
        val plain = Quantities.text(quantity)
        if (packs.isEmpty() || quantity <= 0) return "$plain $base"
        var rest = BigDecimal(Quantities.text(quantity))
        val parts = mutableListOf<String>()
        for (pack in packs.sortedByDescending { it.factor }) {
            val n = rest.divideToIntegralValue(BigDecimal(pack.factor))
            if (n.signum() > 0) {
                parts += "${Quantities.text(n)} ${pack.name}"
                rest -= n * BigDecimal(pack.factor)
            }
        }
        if (rest.signum() > 0 || parts.isEmpty()) parts += "${Quantities.text(rest)} $base"
        return parts.joinToString(" + ")
    }
}
