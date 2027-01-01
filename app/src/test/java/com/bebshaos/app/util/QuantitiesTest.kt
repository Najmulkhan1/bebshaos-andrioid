package com.bebshaos.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class QuantitiesTest {

    @Test
    fun `weight, volume and length sell in fractions, counted units do not`() {
        listOf("KG", "kg", "Kg.", " gm ", "কেজি", "লিটার", "গজ").forEach { assertTrue(it, Quantities.isMeasured(it)) }
        listOf("pcs", "box", "hali", "বস্তা", "", null).forEach { assertFalse("$it", Quantities.isMeasured(it)) }
    }

    @Test
    fun `typing keeps one dot, three decimals and Bangla digits`() {
        assertEquals("1.", Quantities.clean("1.", true))
        assertEquals("1.5", Quantities.clean("১.৫", true))
        assertEquals("0.123", Quantities.clean("0.12345", true))
        assertEquals("1.25", Quantities.clean("1.2.5", true))
        assertEquals("1", Quantities.clean("1.5", false))
        assertEquals("12", Quantities.clean("-1 2", true))
    }

    @Test
    fun `unfinished or zero is no quantity`() {
        listOf("", ".", "0", "0.").forEach { assertNull(it, Quantities.parse(it)) }
        assertEquals(0, BigDecimal("0.25").compareTo(Quantities.parse(".25")))
    }

    @Test
    fun `shows no trailing zeros or float noise`() {
        assertEquals("2", Quantities.text(2.0))
        assertEquals("100", Quantities.text(100.0))
        assertEquals("0.2", Quantities.text(0.3 - 0.1))
        assertEquals("1.5 KG", Quantities.receiptText(1.5, "KG"))
        assertEquals("2", Quantities.receiptText(2.0, "pcs"))
    }
}
