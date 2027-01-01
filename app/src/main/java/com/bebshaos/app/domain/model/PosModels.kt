package com.bebshaos.app.domain.model

import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.serialization.Serializable

data class CartItem(
    val product: Product,
    val quantity: Int,
    val unitPrice: BigDecimal,
    val discount: BigDecimal = BigDecimal.ZERO,
    val taxRate: BigDecimal = BigDecimal.ZERO,
    /** What was typed for each piece, in order; may be shorter or longer than [quantity]. */
    val serials: List<String> = emptyList()
) {
    /** The numbers to send, cleaned the way the server stores them. */
    val filledSerials: List<String>
        get() = if (product.trackSerial) serials.take(quantity).map { it.trim().uppercase() }.filter { it.isNotEmpty() } else emptyList()

    val lineSubtotal: BigDecimal
        get() = unitPrice.multiply(BigDecimal(quantity)).setScale(2, RoundingMode.HALF_UP)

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
    val subtotal: BigDecimal
        get() = items.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.lineSubtotal) }
            .setScale(2, RoundingMode.HALF_UP)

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
        get() = subtotal.subtract(totalDiscount).add(totalTax)
            .max(BigDecimal.ZERO)
            .setScale(2, RoundingMode.HALF_UP)

    val effectivePaidAmount: BigDecimal
        get() = when (paymentOption) {
            PaymentOption.CREDIT -> customPaidAmount ?: BigDecimal.ZERO
            else -> customPaidAmount ?: grandTotal
        }.setScale(2, RoundingMode.HALF_UP)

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
    val metal: SaleMetal? = null,
    /** IMEI / serial numbers sold on this line. */
    val serials: List<String> = emptyList(),
    val warrantyMonths: Int? = null
)
