package com.bebshaos.app.util

import com.bebshaos.app.domain.model.CatalogMedicine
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

    /**
     * The product name for a catalog medicine. The strength goes in too, as receipts print only the
     * name. Long ones ("500 mg+65 mg") are left out: the brand name already tells those apart.
     */
    fun catalogProductName(medicine: CatalogMedicine): String {
        val strength = medicine.strength.orEmpty()
        return if (strength.isNotEmpty() && strength.length <= 15 && '+' !in strength) "${medicine.name} $strength" else medicine.name
    }

    /** "Paracetamol · Tablet · Beximco Pharmaceuticals Ltd." */
    fun catalogMedicineLine(medicine: CatalogMedicine): String =
        listOfNotNull(medicine.genericName, medicine.dosageFormDetail, medicine.company)
            .filter { it.isNotBlank() }
            .joinToString(" · ")

    fun baseUnitLabel(unit: String?): String = when (unit?.lowercase()) {
        null, "", "pcs", "piece", "pieces" -> "পিস"
        else -> unit
    }

    /** 123 with packs (পাতা 10, বক্স 100) -> "1 বক্স + 2 পাতা + 3 পিস". Plain number when there are no packs. */
    fun formatPackQuantity(quantity: Double, packs: List<ProductPack>, unit: String?): String {
        val base = baseUnitLabel(unit)
        val plain = BigDecimal.valueOf(quantity).stripTrailingZeros().toPlainString()
        if (packs.isEmpty() || quantity <= 0 || quantity % 1.0 != 0.0) return "$plain $base"
        var rest = quantity.toLong()
        val parts = mutableListOf<String>()
        for (pack in packs.sortedByDescending { it.factor }) {
            val n = rest / pack.factor
            if (n > 0) {
                parts += "$n ${pack.name}"
                rest -= n * pack.factor
            }
        }
        if (rest > 0 || parts.isEmpty()) parts += "$rest $base"
        return parts.joinToString(" + ")
    }
}
