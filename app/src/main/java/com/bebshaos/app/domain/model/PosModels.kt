package com.bebshaos.app.domain.model

import com.bebshaos.app.util.Quantities
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.serialization.Serializable

data class CartItem(
    val product: Product,
    /** In the product's unit; a fraction for loose goods (1.5 kg). */
    val quantity: BigDecimal,
    val unitPrice: BigDecimal,
    val discount: BigDecimal = BigDecimal.ZERO,
    val taxRate: BigDecimal = BigDecimal.ZERO
) {
    constructor(
        product: Product,
        quantity: Int,
        unitPrice: BigDecimal,
        discount: BigDecimal = BigDecimal.ZERO,
        taxRate: BigDecimal = BigDecimal.ZERO
    ) : this(product, BigDecimal(quantity), unitPrice, discount, taxRate)

    /** Not rounded: the server adds lines up exactly, so rounding each one here could drift a paisa. */
    internal val exactSubtotal: BigDecimal
        get() = unitPrice.multiply(quantity)

    val lineSubtotal: BigDecimal
        get() = exactSubtotal.setScale(2, RoundingMode.HALF_UP)

    val lineTax: BigDecimal
        get() = lineSubtotal.multiply(taxRate).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)

    val lineTotal: BigDecimal
        get() = lineSubtotal.subtract(discount).add(lineTax).setScale(2, RoundingMode.HALF_UP)
}

enum class PaymentOption {
    CASH,
    CARD,
    MOBILE_BANKING, // bKash / Nagad
    CREDIT          // Bakite (Requires Customer)
}

data class PosCart(
    val items: List<CartItem> = emptyList(),
    val selectedCustomer: Customer? = null,
    val overallDiscount: BigDecimal = BigDecimal.ZERO,
    val overallTax: BigDecimal = BigDecimal.ZERO,
    val paymentOption: PaymentOption = PaymentOption.CASH,
    val customPaidAmount: BigDecimal? = null,
    val note: String? = null
) {
    /** 1.5 kg of rice is one item, not 1.5. */
    val itemCount: Int
        get() = items.sumOf { if (Quantities.isMeasured(it.product.unit)) 1 else it.quantity.toInt() }

    private val exactSubtotal: BigDecimal
        get() = items.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.exactSubtotal) }

    val subtotal: BigDecimal
        get() = exactSubtotal.setScale(2, RoundingMode.HALF_UP)

    val itemsDiscount: BigDecimal
        get() = items.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.discount) }
            .setScale(2, RoundingMode.HALF_UP)

    val totalDiscount: BigDecimal
        get() = itemsDiscount.add(overallDiscount).setScale(2, RoundingMode.HALF_UP)

    val itemsTax: BigDecimal
        get() = items.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.lineTax) }
            .setScale(2, RoundingMode.HALF_UP)

    val totalTax: BigDecimal
        get() = itemsTax.add(overallTax).setScale(2, RoundingMode.HALF_UP)

    val grandTotal: BigDecimal
        get() = exactSubtotal.subtract(totalDiscount).add(totalTax)
            .max(BigDecimal.ZERO)
            .setScale(2, RoundingMode.HALF_UP)

    val effectivePaidAmount: BigDecimal
        get() = when (paymentOption) {
            PaymentOption.CREDIT -> customPaidAmount ?: BigDecimal.ZERO
            else -> customPaidAmount ?: grandTotal
        }.setScale(2, RoundingMode.HALF_UP)

    /**
     * What to tell the server was paid; null means all of it. 1.333 kg can total 113.9715, and the
     * 113.97 shown here would then be refused as a part payment without a customer.
     */
    val paidAmountToSend: BigDecimal?
        get() = effectivePaidAmount.takeIf { it.compareTo(grandTotal) != 0 }

    val dueAmount: BigDecimal
        get() = grandTotal.subtract(effectivePaidAmount)
            .max(BigDecimal.ZERO)
            .setScale(2, RoundingMode.HALF_UP)
}

@Serializable
data class Branch(
    val id: String,
    val organizationId: String,
    val name: String,
    val code: String?,
    val isDefault: Boolean
)

data class SaleRecord(
    val id: String,
    val organizationId: String,
    val branchId: String,
    val branchName: String?,
    val customerId: String?,
    val customerName: String?,
    val customerPhone: String?,
    val saleNumber: String,
    val invoiceNumber: String?,
    val status: String,
    val completedAt: String?,
    val subtotal: BigDecimal,
    val discountAmount: BigDecimal,
    val taxAmount: BigDecimal,
    val totalAmount: BigDecimal,
    val paidAmount: BigDecimal,
    val dueAmount: BigDecimal,
    val note: String?,
    val items: List<SaleRecordItem>
)

data class SaleRecordItem(
    val productId: String,
    val productName: String,
    val sku: String?,
    val quantity: Double,
    val unitPrice: BigDecimal,
    val lineTotal: BigDecimal,
    val unit: String,
    val metal: SaleMetal? = null
)
