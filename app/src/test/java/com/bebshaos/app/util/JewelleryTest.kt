package com.bebshaos.app.util

import com.bebshaos.app.domain.model.MetalRate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

class JewelleryTest {
    private fun total(grams: String, rate: String, type: String?, making: String, stone: String = "0") =
        Jewellery.price(BigDecimal(grams), BigDecimal(rate), type, BigDecimal(making), BigDecimal(stone)).total.toPlainString()

    /** Same cases as the server's metal-price.spec.ts, so the phone and the server agree to the paisa. */
    @Test
    fun `prices match the server`() {
        assertEquals("200000.00", total("11.664", "200000", null, "0"))
        assertEquals("100000.00", total("5.832", "200000", null, "0"))
        assertEquals("205000.00", total("11.664", "200000", "FIXED", "5000"))
        assertEquals("205832.00", total("11.664", "200000", "PER_GRAM", "500"))
        assertEquals("206000.00", total("11.664", "200000", "PER_BHORI", "6000"))
        assertEquals("212000.00", total("11.664", "200000", "PERCENT", "6"))
        assertEquals("66806.92", total("3.337", "212345", "PERCENT", "7.5", "1500"))
        // Exact half paisa rounds up
        assertEquals("773713.63", total("34.506", "261537", null, "0"))
    }

    @Test
    fun `bhori weights survive a round trip through grams`() {
        for (p in 1..9600) {
            val w = BhoriWeight(p / 960, p % 960 / 60, p % 60 / 10, p % 10)
            assertEquals(w, Jewellery.gramsToBhori(Jewellery.bhoriToGrams(w)))
        }
        assertEquals("4 আনা 2 রতি (3.159 গ্রাম)", Jewellery.weightLabel(BigDecimal("3.1590")))
    }

    @Test
    fun `reads Bangla digits`() {
        assertEquals(BigDecimal("12.5"), Jewellery.number(" ১২.৫ "))
        assertNull(Jewellery.number(""))
        assertNull(Jewellery.number("abc"))
    }

    @Test
    fun `rates are stale unless one was saved today in the shop's time zone`() {
        val dhaka = ZoneId.of("Asia/Dhaka")
        // 20:00 UTC on the 22nd is already the 23rd in Dhaka
        val rates = listOf(MetalRate("GOLD", "K22", "200000", "2026-12-22T20:00:00.000Z"))
        assertFalse(Jewellery.isStale(rates, LocalDate.of(2026, 12, 23), dhaka))
        assertTrue(Jewellery.isStale(rates, LocalDate.of(2026, 12, 24), dhaka))
        assertTrue(Jewellery.isStale(emptyList()))
    }

    @Test
    fun `price table steps add up to a bhori and match the weight price`() {
        val rate = BigDecimal("200504")
        assertEquals("12531.50", Jewellery.pointsPrice(60, rate).toPlainString())
        assertEquals("2088.58", Jewellery.pointsPrice(10, rate).toPlainString())
        assertEquals("208.86", Jewellery.pointsPrice(1, rate).toPlainString())
        assertEquals("17189.99", total("1", "200504", null, "0"))
        for ((points, _, _) in Jewellery.weightSteps) {
            val grams = Jewellery.bhoriToGrams(BhoriWeight(point = points)).toPlainString()
            val diff = Jewellery.pointsPrice(points, rate) - BigDecimal(total(grams, "200504", null, "0"))
            assertTrue("$points points", diff.abs() < BigDecimal.ONE)
        }
    }
}
