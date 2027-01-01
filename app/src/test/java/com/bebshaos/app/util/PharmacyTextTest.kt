package com.bebshaos.app.util

import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.ProductPack
import org.junit.Assert.assertEquals
import org.junit.Test

class PharmacyTextTest {

    private val packs = listOf(ProductPack("বক্স", 100), ProductPack("পাতা", 10))

    private fun product(
        genericName: String? = null,
        strength: String? = null,
        dosageForm: String? = null,
        rack: String? = null,
        shelfRow: String? = null
    ) = Product(
        id = "p1", organizationId = "o1", categoryId = null, categoryName = null, name = "Napa",
        sku = null, barcode = null, brand = null, unit = "pcs", purchasePrice = 0.0, sellingPrice = 2.5,
        taxRate = 0.0, minStock = 0, status = "ACTIVE",
        genericName = genericName, strength = strength, dosageForm = dosageForm, rack = rack, shelfRow = shelfRow
    )

    @Test
    fun `splits a quantity into the largest packs first`() {
        assertEquals("1 বক্স + 2 পাতা + 3 পিস", PharmacyText.formatPackQuantity(123.0, packs, "pcs"))
        assertEquals("2 বক্স", PharmacyText.formatPackQuantity(200.0, packs, "pcs"))
        assertEquals("7 পিস", PharmacyText.formatPackQuantity(7.0, packs, "pcs"))
    }

    @Test
    fun `plain number without packs or with fractions`() {
        assertEquals("123 পিস", PharmacyText.formatPackQuantity(123.0, emptyList(), "pcs"))
        assertEquals("2.5 kg", PharmacyText.formatPackQuantity(2.5, packs, "kg"))
        assertEquals("1 বক্স + 2.5 kg", PharmacyText.formatPackQuantity(102.5, packs, "kg"))
        assertEquals("0 পিস", PharmacyText.formatPackQuantity(0.0, packs, null))
    }

    @Test
    fun `medicine line joins generic, strength and dosage form`() {
        assertEquals("Paracetamol 500mg · ট্যাবলেট", PharmacyText.medicineLine(product("Paracetamol", "500mg", "TABLET")))
        assertEquals("Paracetamol", PharmacyText.medicineLine(product("Paracetamol")))
        assertEquals("সিরাপ", PharmacyText.medicineLine(product(dosageForm = "syrup")))
        assertEquals("", PharmacyText.medicineLine(product()))
    }

    @Test
    fun `shelf label shows rack and row when set`() {
        assertEquals("র‍্যাক A · সারি 3", PharmacyText.shelfLabel(product(rack = "A", shelfRow = "3")))
        assertEquals("সারি 3", PharmacyText.shelfLabel(product(shelfRow = "3")))
        assertEquals("", PharmacyText.shelfLabel(product(rack = " ")))
    }
}
