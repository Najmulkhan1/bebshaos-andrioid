package com.bebshaos.app.printer

import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

/** One product label: name, optional price line, and a CODE128 barcode printed by the printer itself. */
data class ProductLabel(
    val name: String,
    val barcode: String,
    val priceText: String? = null
)

object EscPosLabelFormatter {
    private val ESC_INIT = byteArrayOf(0x1B, 0x40)
    private val ESC_ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
    private val ESC_BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
    private val ESC_BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)
    private val LINE_FEED = byteArrayOf(0x0A)
    private val FEED_AND_CUT = byteArrayOf(0x1D, 0x56, 0x41, 0x03)

    /**
     * ESC/POS bytes for [copies] labels. The barcode uses `GS k 73` (CODE128, code set B) so the
     * printer renders it natively, with human-readable text below.
     */
    fun format(label: ProductLabel, copies: Int, paperWidth: PrinterPaperWidth): ByteArray {
        require(copies in 1..100) { "১ থেকে ১০০টি লেবেল প্রিন্ট করা যায়" }
        val data = label.barcode.toByteArray(Charsets.US_ASCII)
        require(data.isNotEmpty() && data.size <= 60) { "বারকোড ১ থেকে ৬০ অক্ষরের হতে হবে" }
        val out = ByteArrayOutputStream()
        val charset = Charset.forName("UTF-8")
        val name = label.name.take(paperWidth.charsPerLine)

        out.write(ESC_INIT)
        repeat(copies) {
            out.write(ESC_ALIGN_CENTER)
            out.write(ESC_BOLD_ON)
            out.write(name.toByteArray(charset)); out.write(LINE_FEED)
            out.write(ESC_BOLD_OFF)
            label.priceText?.let { out.write(it.toByteArray(charset)); out.write(LINE_FEED) }
            out.write(byteArrayOf(0x1D, 0x68, 60))                 // GS h: bar height
            out.write(byteArrayOf(0x1D, 0x77, 2))                  // GS w: module width
            out.write(byteArrayOf(0x1D, 0x48, 2))                  // GS H: HRI below
            val payload = byteArrayOf(0x7B, 0x42) + data           // "{B" selects code set B
            out.write(byteArrayOf(0x1D, 0x6B, 73, payload.size.toByte()))
            out.write(payload)
            out.write(LINE_FEED); out.write(LINE_FEED)
        }
        out.write(FEED_AND_CUT)
        return out.toByteArray()
    }
}
