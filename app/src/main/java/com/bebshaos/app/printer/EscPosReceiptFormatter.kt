package com.bebshaos.app.printer

import com.bebshaos.app.domain.model.SaleMetal
import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.util.Jewellery
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset

object EscPosReceiptFormatter {

    // ESC/POS Commands
    private val ESC_INIT = byteArrayOf(0x1B, 0x40)
    private val ESC_ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00)
    private val ESC_ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
    private val ESC_ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 0x02)
    private val ESC_BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
    private val ESC_BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)
    private val ESC_FEED_AND_CUT = byteArrayOf(0x1D, 0x56, 0x41, 0x03)
    private val LINE_FEED = byteArrayOf(0x0A)

    fun formatReceipt(
        sale: SaleRecord,
        organizationName: String,
        paperWidth: PrinterPaperWidth
    ): ByteArray {
        val out = ByteArrayOutputStream()
        val cpl = paperWidth.charsPerLine
        val charset = Charset.forName("UTF-8")

        fun write(bytes: ByteArray) = out.write(bytes)
        fun writeText(text: String) = out.write(text.toByteArray(charset))
        fun writeLine(text: String = "") {
            writeText(text)
            write(LINE_FEED)
        }

        // Initialize printer
        write(ESC_INIT)

        // Header - Center aligned
        write(ESC_ALIGN_CENTER)
        write(ESC_BOLD_ON)
        writeLine(organizationName.take(cpl))
        write(ESC_BOLD_OFF)

        sale.branchName?.let {
            writeLine("Branch: $it".take(cpl))
        }

        writeLine("=".repeat(cpl))

        // Receipt details
        write(ESC_ALIGN_LEFT)
        writeLine(formatTwoColumn("Receipt:", sale.saleNumber, cpl))
        sale.completedAt?.let {
            writeLine(formatTwoColumn("Date:", com.bebshaos.app.util.DisplayDates.receiptDateTime(it) ?: it, cpl))
        }
        val customerText = sale.customerName ?: "Walk-in Customer"
        writeLine(formatTwoColumn("Customer:", customerText, cpl))
        if (!sale.customerPhone.isNullOrBlank()) {
            writeLine(formatTwoColumn("Phone:", sale.customerPhone, cpl))
        }

        writeLine("-".repeat(cpl))

        // Items Header
        write(ESC_BOLD_ON)
        writeLine(formatItemHeader(cpl))
        write(ESC_BOLD_OFF)
        writeLine("-".repeat(cpl))

        // Items List
        for (item in sale.items) {
            val name = item.productName
            val qtyPrice = "${item.quantity.toInt()} x ৳${item.unitPrice}"
            val total = "৳${item.lineTotal}"

            if (name.length > cpl - 12) {
                writeLine(name)
                writeLine(formatTwoColumn("  $qtyPrice", total, cpl))
            } else {
                writeLine(formatThreeColumn(name, qtyPrice, total, cpl))
            }
            item.metal?.let { m -> metalLines(m).forEach { writeLine("  $it".take(cpl)) } }
            // One per line and never cut short: the number is what a warranty claim is checked against
            item.serials.forEach { serial -> "IMEI/SN: $serial".chunked(cpl - 2).forEach { writeLine("  $it") } }
            if (item.serials.isNotEmpty()) item.warrantyMonths?.let { writeLine("  Warranty: $it months") }
        }

        writeLine("-".repeat(cpl))

        // Calculation Totals
        writeLine(formatTwoColumn("Subtotal:", "৳${sale.subtotal}", cpl))
        if (sale.discountAmount > java.math.BigDecimal.ZERO) {
            writeLine(formatTwoColumn("Discount:", "-৳${sale.discountAmount}", cpl))
        }
        if (sale.taxAmount > java.math.BigDecimal.ZERO) {
            writeLine(formatTwoColumn("Tax:", "+৳${sale.taxAmount}", cpl))
        }

        write(ESC_BOLD_ON)
        writeLine(formatTwoColumn("Grand Total:", "৳${sale.totalAmount}", cpl))
        write(ESC_BOLD_OFF)

        writeLine(formatTwoColumn("Paid Amount:", "৳${sale.paidAmount}", cpl))
        if (sale.dueAmount > java.math.BigDecimal.ZERO) {
            write(ESC_BOLD_ON)
            writeLine(formatTwoColumn("Due Balance:", "৳${sale.dueAmount}", cpl))
            write(ESC_BOLD_OFF)
        }

        // Note
        if (!sale.note.isNullOrBlank()) {
            writeLine("-".repeat(cpl))
            writeLine("Note: ${sale.note}".take(cpl))
        }

        // Footer
        writeLine("=".repeat(cpl))
        write(ESC_ALIGN_CENTER)
        writeLine("Thank you for your business!")
        writeLine("Powered by BebshaOS")
        write(LINE_FEED)
        write(LINE_FEED)
        write(LINE_FEED)

        // Paper Cut
        write(ESC_FEED_AND_CUT)

        return out.toByteArray()
    }

    /** Gold/silver details in English like the rest of the slip: weight and purity, rate, charges. */
    private fun metalLines(m: SaleMetal): List<String> {
        val purity = if (m.purity == "TRADITIONAL") "Trad." else m.purity.removePrefix("K") + "K"
        val metal = m.type.lowercase().replaceFirstChar { it.uppercase() }
        val w = Jewellery.gramsToBhori(m.weightGrams)
        return listOfNotNull(
            "$purity $metal ${Jewellery.plain(m.weightGrams)}g",
            "${w.bhori} bhori ${w.ana} ana ${w.roti} roti ${w.point} pt",
            m.ratePerBhori?.let { "Rate/bhori ৳${Jewellery.plain(it)}" },
            m.makingCharge?.takeIf { it.signum() > 0 }?.let { "Making ৳$it" },
            m.stonePrice?.takeIf { it.signum() > 0 }?.let { "Stones ৳$it" }
        )
    }

    fun formatTwoColumn(left: String, right: String, totalWidth: Int): String {
        val availableLeft = totalWidth - right.length - 1
        val safeLeft = if (availableLeft > 0) left.take(availableLeft) else left
        val spacesCount = (totalWidth - safeLeft.length - right.length).coerceAtLeast(1)
        return safeLeft + " ".repeat(spacesCount) + right
    }

    private fun formatThreeColumn(col1: String, col2: String, col3: String, totalWidth: Int): String {
        // Col3 (Total): 8 chars aligned right
        // Col2 (Qty x Price): 12 chars
        // Col1 (Name): remainder
        val col3Width = 9
        val col2Width = 11
        val col1Width = (totalWidth - col3Width - col2Width).coerceAtLeast(8)

        val c1 = col1.take(col1Width).padEnd(col1Width)
        val c2 = col2.take(col2Width).padStart(col2Width)
        val c3 = col3.take(col3Width).padStart(col3Width)
        return c1 + c2 + c3
    }

    private fun formatItemHeader(totalWidth: Int): String {
        return if (totalWidth >= 48) {
            formatThreeColumn("Item Description", "Qty x Price", "Total", totalWidth)
        } else {
            formatTwoColumn("Item (Qty x Price)", "Total", totalWidth)
        }
    }
}
