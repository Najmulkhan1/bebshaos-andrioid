package com.bebshaos.app.printer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class EscPosLabelFormatterTest {

    private fun ByteArray.indexesOf(pattern: ByteArray): List<Int> =
        (0..size - pattern.size).filter { i -> pattern.indices.all { this[i + it] == pattern[it] } }

    @Test
    fun `each copy carries a native CODE128 command with code set B payload`() {
        val bytes = EscPosLabelFormatter.format(
            ProductLabel(name = "Tea", barcode = "SKU1", priceText = "৳ 50"),
            copies = 3,
            paperWidth = PrinterPaperWidth.WIDTH_58MM
        )

        // GS k 73 n {B S K U 1  (n = 2 + 4)
        val command = byteArrayOf(0x1D, 0x6B, 73, 6, 0x7B, 0x42) + "SKU1".toByteArray()
        assertEquals(3, bytes.indexesOf(command).size)
        assertTrue(bytes.take(2) == listOf<Byte>(0x1B, 0x40))
    }

    @Test
    fun `copies outside 1 to 100 are refused`() {
        assertThrows(IllegalArgumentException::class.java) {
            EscPosLabelFormatter.format(ProductLabel("Tea", "1"), 0, PrinterPaperWidth.WIDTH_80MM)
        }
    }
}
