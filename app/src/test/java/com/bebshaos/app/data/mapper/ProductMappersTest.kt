package com.bebshaos.app.data.mapper

import com.bebshaos.app.data.remote.dto.ProductDto
import com.bebshaos.app.data.remote.dto.ProductUnitDto
import com.bebshaos.app.domain.model.ProductPack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductMappersTest {

    @Test
    fun `server product keeps pharmacy fields through the local row`() {
        val dto = ProductDto(
            id = "p1", organizationId = "other-org", name = "Napa", unit = "pcs", sellingPrice = 2.5,
            trackBatch = true, genericName = "Paracetamol", strength = "500mg", dosageForm = "TABLET",
            requiresPrescription = true, rack = "A", shelfRow = "3",
            units = listOf(ProductUnitDto("বক্স", 100, "BOX-1"), ProductUnitDto("পাতা", 10))
        )

        val entity = dto.toEntity("org-1")
        val product = entity.toDomain()

        assertEquals("org-1", entity.organizationId)
        assertTrue(product.trackBatch)
        assertEquals("Paracetamol", product.genericName)
        assertEquals("500mg", product.strength)
        assertEquals("TABLET", product.dosageForm)
        assertTrue(product.requiresPrescription)
        assertEquals("A", product.rack)
        assertEquals("3", product.shelfRow)
        // Packs come back smallest first.
        assertEquals(listOf(ProductPack("পাতা", 10), ProductPack("বক্স", 100, "BOX-1")), product.units)
    }

    @Test
    fun `a response without units keeps the packs already on the device`() {
        val local = listOf(ProductPack("পাতা", 10)).toPackJson()
        val withoutUnits = ProductDto(id = "p1", name = "Napa", units = null)
        val withEmptyUnits = ProductDto(id = "p1", name = "Napa", units = emptyList())

        assertEquals(listOf(ProductPack("পাতা", 10)), withoutUnits.toEntity("org-1", existingUnitsJson = local).toDomain().units)
        // An explicit empty list means the packs were removed on the server.
        assertNull(withEmptyUnits.toEntity("org-1", existingUnitsJson = local).unitsJson)
    }

    @Test
    fun `no packs is stored as null and read back as empty`() {
        assertNull(emptyList<ProductPack>().toPackJson())
        assertEquals(emptyList<ProductPack>(), (null as String?).toPacks())
        assertEquals(emptyList<ProductPack>(), "not json".toPacks())
    }

    @Test
    fun `pack json round trips and drops invalid packs`() {
        val json = listOf(ProductPack("পাতা", 10), ProductPack("বক্স", 100, "B1")).toPackJson()
        assertEquals(listOf(ProductPack("পাতা", 10), ProductPack("বক্স", 100, "B1")), json.toPacks())
        assertEquals(emptyList<ProductPack>(), """[{"name":"x","factor":1}]""".toPacks())
    }
}
