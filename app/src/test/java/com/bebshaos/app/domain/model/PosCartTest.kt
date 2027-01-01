package com.bebshaos.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class PosCartTest {

    private fun createProduct(
        id: String = "prod-1",
        name: String = "Test Item",
        price: Double = 100.0,
        sku: String? = "SKU-001"
    ) = Product(
        id = id,
        organizationId = "org-1",
        categoryId = "cat-1",
        categoryName = "General",
        name = name,
        sku = sku,
        barcode = "123456789",
        brand = "Generic",
        unit = "PCS",
        purchasePrice = 70.0,
        sellingPrice = price,
        taxRate = 0.0,
        minStock = 5,
        status = "ACTIVE"
    )

    @Test
    fun `adding items and calculating subtotal, discount, tax, and total`() {
        val p1 = createProduct(id = "p1", price = 100.0)
        val p2 = createProduct(id = "p2", price = 50.0)

        val item1 = CartItem(product = p1, quantity = 2, unitPrice = BigDecimal("100.00"))
        val item2 = CartItem(product = p2, quantity = 1, unitPrice = BigDecimal("50.00"))

        val cart = PosCart(
            items = listOf(item1, item2),
            overallDiscount = BigDecimal("25.00"),
            overallTax = BigDecimal("11.25"),
            paymentOption = PaymentOption.CASH
        )

        assertEquals(2, cart.items.size)
        // Subtotal = (2 * 100) + (1 * 50) = 250.00
        assertEquals(BigDecimal("250.00"), cart.subtotal)

        // Grand Total = 250.00 - 25.00 + 11.25 = 236.25
        assertEquals(BigDecimal("236.25"), cart.grandTotal)

        // If paid in full
        assertEquals(BigDecimal("236.25"), cart.effectivePaidAmount)
        assertEquals(BigDecimal("0.00"), cart.dueAmount)

        // If partial payment of 100.00 with credit/due
        val creditCart = cart.copy(
            paymentOption = PaymentOption.CREDIT,
            customPaidAmount = BigDecimal("100.00")
        )
        assertEquals(BigDecimal("100.00"), creditCart.effectivePaidAmount)
        assertEquals(BigDecimal("136.25"), creditCart.dueAmount)
    }

    @Test
    fun `line item discount and line total adjustments`() {
        val p = createProduct(id = "p1", price = 100.0)
        val itemWithDiscount = CartItem(
            product = p,
            quantity = 3,
            unitPrice = BigDecimal("100.00"),
            discount = BigDecimal("20.00"),
            taxRate = BigDecimal("5") // 5% of 300 = 15.00
        )

        // Line Subtotal = 3 * 100 = 300.00
        assertEquals(BigDecimal("300.00"), itemWithDiscount.lineSubtotal)
        // Line Tax = 300 * 5% = 15.00
        assertEquals(BigDecimal("15.00"), itemWithDiscount.lineTax)
        // Line Total = 300.00 - 20.00 + 15.00 = 295.00
        assertEquals(BigDecimal("295.00"), itemWithDiscount.lineTotal)

        val cart = PosCart(items = listOf(itemWithDiscount))
        assertEquals(BigDecimal("300.00"), cart.subtotal)
        assertEquals(BigDecimal("20.00"), cart.itemsDiscount)
        assertEquals(BigDecimal("15.00"), cart.itemsTax)
        assertEquals(BigDecimal("295.00"), cart.grandTotal)
    }

    @Test
    fun `prevent negative grand total`() {
        val p = createProduct(id = "p1", price = 50.0)
        val cart = PosCart(
            items = listOf(CartItem(product = p, quantity = 1, unitPrice = BigDecimal("50.00"))),
            overallDiscount = BigDecimal("100.00") // Discount exceeds subtotal
        )

        // Grand total cannot go negative, clamped to 0.00
        assertEquals(BigDecimal("0.00"), cart.grandTotal)
    }

    @Test
    fun `loose goods add up exactly and a full payment is left to the server`() {
        val rice = createProduct(price = 85.5).copy(unit = "KG")
        // 1.333 x 85.50 = 113.9715
        val cart = PosCart(items = listOf(CartItem(rice, BigDecimal("1.333"), BigDecimal("85.50"))))
        assertEquals(BigDecimal("113.97"), cart.grandTotal)
        assertEquals(BigDecimal("0.00"), cart.dueAmount)
        assertEquals(null, cart.paidAmountToSend)

        val credit = cart.copy(paymentOption = PaymentOption.CREDIT, customPaidAmount = BigDecimal("50"))
        assertEquals(BigDecimal("63.97"), credit.dueAmount)
        assertEquals(BigDecimal("50.00"), credit.paidAmountToSend)

        // Two lines of 0.005 each make one paisa, not two
        val small = PosCart(items = listOf("a", "b").map { CartItem(rice.copy(id = it), BigDecimal("0.001"), BigDecimal("5")) })
        assertEquals(BigDecimal("0.01"), small.grandTotal)
    }
}
