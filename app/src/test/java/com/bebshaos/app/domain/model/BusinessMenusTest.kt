package com.bebshaos.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessMenusTest {

    @Test
    fun `only a vehicle owner loses POS, products and stock`() {
        val types = BusinessTypes.options.map { it.first }.toSet() + "TRANSPORT"
        assertEquals(setOf("TRANSPORT"), types.filterNot(BusinessMenus::showsProducts).toSet())
    }

    @Test
    fun `restaurants, fuel stations and vehicle owners get no barcode labels`() {
        val types = BusinessTypes.options.map { it.first }.toSet() + "TRANSPORT"
        assertEquals(
            setOf("RESTAURANT", "FUEL_STATION", "TRANSPORT"),
            types.filterNot(BusinessMenus::showsBarcodes).toSet()
        )
    }

    @Test
    fun `an unknown business type keeps every menu`() {
        assertTrue(BusinessMenus.showsProducts(null))
        assertTrue(BusinessMenus.showsBarcodes(null))
    }
}
