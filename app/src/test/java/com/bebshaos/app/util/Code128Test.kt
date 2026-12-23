package com.bebshaos.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Code128Test {

    @Test
    fun `every symbol is 11 modules wide and stop is 13`() {
        assertEquals(107, Code128.PATTERNS.size)
        Code128.PATTERNS.dropLast(1).forEachIndexed { i, p ->
            assertEquals("symbol $i", 11, p.sumOf { it.digitToInt() })
        }
        assertEquals(13, Code128.PATTERNS.last().sumOf { it.digitToInt() })
    }

    @Test
    fun `checksum for ABC in code set B is 1`() {
        // (104 + 33*1 + 34*2 + 35*3) mod 103 = 1
        assertEquals(listOf(104, 33, 34, 35, 1, 106), Code128.symbolValues("ABC"))
    }

    @Test
    fun `encoded width is 11 per symbol plus stop`() {
        val text = "8901234567"
        val modules = Code128.encode(text)
        // start + data + checksum = (text.length + 2) symbols of 11, stop = 13
        assertEquals((text.length + 2) * 11 + 13, modules.sum())
        assertEquals((text.length + 2) * 6 + 7, modules.size)
    }

    @Test
    fun `only printable ascii can be encoded`() {
        assertTrue(Code128.isEncodable("SKU-001"))
        assertFalse(Code128.isEncodable(""))
        assertFalse(Code128.isEncodable("চা"))
    }
}
