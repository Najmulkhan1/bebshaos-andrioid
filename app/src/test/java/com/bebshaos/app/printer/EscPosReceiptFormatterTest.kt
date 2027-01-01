package com.bebshaos.app.printer

import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.domain.model.SaleRecordItem
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class EscPosReceiptFormatterTest {

    private val sampleSale = SaleRecord(
        id = "sale-123",
        organizationId = "org-test",
        branchId = "branch-1",
        branchName = "Main Branch",
        customerId = "cust-1",
        customerName = "Rahim Mia",
        customerPhone = "01711000000",
        saleNumber = "SAL-0001",
        invoiceNumber = "INV-20261011-001",
        status = "COMPLETED",
        completedAt = "2026-10-11T12:00:00Z",
        subtotal = BigDecimal("1000.00"),
        discountAmount = BigDecimal("50.00"),
        taxAmount = BigDecimal("75.00"),
        totalAmount = BigDecimal("1025.00"),
        paidAmount = BigDecimal("1025.00"),
        dueAmount = BigDecimal("0.00"),
        note = "Thanks for shopping",
        items = listOf(
            SaleRecordItem(
                productId = "prod-1",
                productName = "Basmati Rice 5kg",
                sku = "RICE-5KG",
                quantity = 2.0,
                unitPrice = BigDecimal("450.00"),
                lineTotal = BigDecimal("900.00"),
                unit = "BAG"
            ),
            SaleRecordItem(
                productId = "prod-2",
                productName = "Mustard Oil 1L",
                sku = "OIL-1L",
                quantity = 1.0,
                unitPrice = BigDecimal("100.00"),
                lineTotal = BigDecimal("100.00"),
                unit = "BTL"
            )
        )
    )

    @Test
    fun `formats receipt for 58mm printer with appropriate characters and cut commands`() {
        val bytes = EscPosReceiptFormatter.formatReceipt(
            sale = sampleSale,
            organizationName = "BebshaOS Retail Mart",
            paperWidth = PrinterPaperWidth.WIDTH_58MM
        )

        assertTrue(bytes.isNotEmpty())
        val text = String(bytes, Charsets.UTF_8)

        assertTrue(text.contains("BebshaOS Retail Mart"))
        assertTrue(text.contains("SAL-0001"))
        assertTrue(text.contains("Basmati"))
        assertTrue(text.contains("Mustard Oil"))
        assertTrue(text.contains("1025.00"))
        assertTrue(text.contains("Thank you for your business!"))

        // Check for cut command: GS V 65 3 -> 0x1D, 0x56, 0x41, 0x03
        val hasCutCommand = bytes.toList().windowed(4).any { window ->
            window[0] == 0x1D.toByte() && window[1] == 0x56.toByte() && window[2] == 0x41.toByte()
        }
        assertTrue("ESC/POS output must contain paper cut command", hasCutCommand)
    }

    @Test
    fun `formats receipt for 80mm printer with wide columns`() {
        val bytes = EscPosReceiptFormatter.formatReceipt(
            sale = sampleSale,
            organizationName = "BebshaOS Superstore",
            paperWidth = PrinterPaperWidth.WIDTH_80MM
        )

        assertTrue(bytes.isNotEmpty())
        val text = String(bytes, Charsets.UTF_8)

        assertTrue(text.contains("BebshaOS Superstore"))
        assertTrue(text.contains("Branch: Main Branch"))
        assertTrue(text.contains("Rahim Mia"))
        assertTrue(text.contains("Grand Total:"))
        assertTrue(text.contains("1025.00"))
    }

    @Test
    fun `prints every IMEI in full and the warranty, within the paper's width`() {
        val imeis = listOf("356938035643809", "356938035643817", "SN-" + "A".repeat(50))
        val phone = SaleRecordItem("p", "Redmi 13C", null, 3.0, BigDecimal("100.00"), BigDecimal("300.00"), "pcs", serials = imeis, warrantyMonths = 12)
        for (width in PrinterPaperWidth.entries) {
            val text = String(EscPosReceiptFormatter.formatReceipt(sampleSale.copy(items = listOf(phone)), "Shop", width), Charsets.UTF_8)
            val lines = text.lines()
            assertTrue(lines.any { it.trim() == "IMEI/SN: 356938035643809" })
            assertTrue(lines.any { it.trim() == "IMEI/SN: 356938035643817" })
            assertTrue(lines.joinToString("") { it.trim() }.contains(imeis.last()))
            assertTrue(lines.any { it.trim() == "Warranty: 12 months" })
            assertTrue(lines.filter { "IMEI" in it || "AAA" in it }.all { it.length <= width.charsPerLine })
        }
    }
}
