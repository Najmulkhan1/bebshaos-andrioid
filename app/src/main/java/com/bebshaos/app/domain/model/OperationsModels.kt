package com.bebshaos.app.domain.model

import java.math.BigDecimal

// ─── Sales ───────────────────────────────────────────────────────────────────

data class SaleDetailLine(
    val saleItemId: String,
    val productId: String,
    val productName: String,
    val quantity: Double,
    val returnedQuantity: Double,
    val unitPrice: BigDecimal,
    val lineTotal: BigDecimal,
    /** IMEI / serial numbers sold on this line, including ones already returned. */
    val serials: List<String> = emptyList()
) {
    /** Quantity that can still be returned. */
    val returnableQuantity: Double get() = (quantity - returnedQuantity).coerceAtLeast(0.0)
}

data class SaleDetail(
    val id: String,
    val saleNumber: String,
    val status: String,
    val customerId: String?,
    val customerName: String?,
    val branchName: String?,
    val totalAmount: BigDecimal,
    val paidAmount: BigDecimal,
    val createdAt: String?,
    val lines: List<SaleDetailLine>
) {
    val dueAmount: BigDecimal get() = (totalAmount - paidAmount).max(BigDecimal.ZERO)
    val isCancellable: Boolean get() = status.equals("COMPLETED", true) || status.equals("PENDING", true)
    val isReturnable: Boolean get() = status.equals("COMPLETED", true) && lines.any { it.returnableQuantity > 0 }
}

enum class ReturnSettlement(val apiValue: String, val label: String) {
    CASH_REFUND("CASH_REFUND", "নগদ ফেরত"),
    KHATA_CREDIT("KHATA_CREDIT", "খাতায় জমা")
}

data class SaleReturnResult(val id: String, val returnNumber: String?, val totalAmount: BigDecimal)

// ─── Purchases ───────────────────────────────────────────────────────────────

data class PurchaseDetailLine(
    val productName: String,
    val quantity: Double,
    val unitCost: BigDecimal,
    val lineTotal: BigDecimal
)

data class PurchaseDetail(
    val id: String,
    val purchaseNumber: String,
    val status: String,
    val supplierName: String?,
    val branchName: String?,
    val subtotal: BigDecimal,
    val discount: BigDecimal,
    val tax: BigDecimal,
    val freight: BigDecimal,
    val total: BigDecimal,
    val paidAmount: BigDecimal,
    val note: String?,
    val createdAt: String?,
    val lines: List<PurchaseDetailLine>
) {
    val isCancellable: Boolean get() = !status.equals("CANCELLED", true) && !status.equals("RETURNED", true)
}

// ─── Expenses ────────────────────────────────────────────────────────────────

data class ExpenseCategoryItem(
    val id: String,
    val name: String,
    val code: String?,
    val description: String?,
    val isActive: Boolean
)

// ─── Suppliers / customers / products ────────────────────────────────────────

data class SupplierProfile(
    val id: String,
    val name: String,
    val supplierCode: String?,
    val phone: String?,
    val email: String?,
    val contactPerson: String?,
    val address: String?,
    val notes: String?,
    val openingBalance: BigDecimal,
    val status: String
) {
    val isArchived: Boolean get() = status.equals("ARCHIVED", true)
}

data class PartyLedgerLine(
    val id: String,
    val date: String?,
    val entryNumber: String?,
    val description: String?,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val runningBalance: BigDecimal
)

data class SupplierKhata(val outstanding: BigDecimal, val lines: List<PartyLedgerLine>)

data class CatalogItem(
    val id: String,
    val name: String,
    val sku: String?,
    val barcode: String?,
    val sellingPrice: BigDecimal,
    val unit: String?,
    val status: String
)

// ─── Ledger ──────────────────────────────────────────────────────────────────

data class AccountItem(
    val id: String,
    val code: String,
    val name: String,
    val type: String,
    val category: String,
    val isActive: Boolean,
    val isSystem: Boolean
)

data class AccountBalance(val totalDebit: BigDecimal, val totalCredit: BigDecimal, val balance: BigDecimal)

data class AccountStatementLine(
    val id: String,
    val date: String?,
    val entryNumber: String?,
    val description: String?,
    val sourceType: String?,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val runningBalance: BigDecimal,
    val status: String?
)

data class AccountStatement(val total: Int, val lines: List<AccountStatementLine>)

data class JournalLineInput(
    val accountId: String,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val description: String?
)

// ─── Reports ─────────────────────────────────────────────────────────────────

data class ReportLine(val label: String, val amount: BigDecimal, val secondary: BigDecimal? = null)

data class ProfitLossReport(
    val totalRevenue: BigDecimal,
    val totalExpense: BigDecimal,
    val cogs: BigDecimal,
    val grossProfit: BigDecimal,
    val grossMarginPercent: BigDecimal,
    val netProfit: BigDecimal,
    val revenues: List<ReportLine>,
    val expenses: List<ReportLine>
)

data class PurchasesReport(
    val totalPurchases: BigDecimal,
    val totalPaid: BigDecimal,
    val totalDue: BigDecimal,
    val count: Int,
    val bySupplier: List<ReportLine>
)

data class ExpensesReport(val totalExpenses: BigDecimal, val count: Int, val byCategory: List<ReportLine>)

data class InventoryReport(
    val totalQuantity: BigDecimal,
    val estimatedValue: BigDecimal,
    val movements: List<ReportLine>
)

data class OutstandingReport(val customerOutstanding: BigDecimal, val supplierOutstanding: BigDecimal)

data class ProductProfitRow(
    val productName: String,
    val unitsSold: Double,
    val netRevenue: BigDecimal,
    val grossProfit: BigDecimal,
    val grossMarginPct: BigDecimal,
    val netProfit: BigDecimal
)

data class ProductProfitabilityReport(
    val totalUnitsSold: Double,
    val netRevenue: BigDecimal,
    val grossProfit: BigDecimal,
    val netProfit: BigDecimal,
    val profitableCount: Int,
    val lossCount: Int,
    val products: List<ProductProfitRow>
)

// ─── Billing ─────────────────────────────────────────────────────────────────

enum class BillingCycle(val apiValue: String, val label: String) {
    MONTHLY("MONTHLY", "মাসিক"),
    SIX_MONTHS("SIX_MONTHS", "৬ মাস"),
    YEARLY("YEARLY", "বার্ষিক")
}

data class BillingPlan(
    val code: String,
    val name: String,
    val description: String?,
    val priceMonthly: BigDecimal,
    val priceSixMonths: BigDecimal,
    val priceYearly: BigDecimal,
    val currency: String,
    val maxBranches: Int?,
    val maxStaff: Int?,
    val maxProducts: Int?
) {
    fun priceFor(cycle: BillingCycle): BigDecimal = when (cycle) {
        BillingCycle.MONTHLY -> priceMonthly
        BillingCycle.SIX_MONTHS -> priceSixMonths
        BillingCycle.YEARLY -> priceYearly
    }

    val isFree: Boolean get() = priceMonthly.signum() == 0 && priceYearly.signum() == 0
}

data class CurrentSubscription(
    val planCode: String?,
    val planName: String?,
    val status: String,
    val billingCycle: String?,
    val currentPeriodEnd: String?,
    val cancelAtPeriodEnd: Boolean,
    val trialEnd: String?
)

data class BillingInvoice(
    val id: String,
    val invoiceNumber: String,
    val planName: String?,
    val billingCycle: String?,
    val amount: BigDecimal,
    val currency: String,
    val status: String,
    val paidAt: String?,
    val dueDate: String?,
    val provider: String?,
    val transactionId: String?,
    val createdAt: String?
) {
    val isPending: Boolean get() = status.equals("PENDING", true)
    val isFailed: Boolean get() = status.equals("FAILED", true)
}

data class CheckoutSession(val checkoutUrl: String, val invoiceNumber: String?, val amount: BigDecimal)

/** Manual payment providers. A manual payment only records a transaction ID; the invoice stays PENDING. */
enum class ManualPaymentProvider(val apiValue: String, val label: String) {
    BKASH("BKASH", "bKash"),
    NAGAD("NAGAD", "Nagad"),
    MANUAL("MANUAL", "অন্যান্য / ব্যাংক")
}

// ─── Organization & team ─────────────────────────────────────────────────────

data class OrganizationProfile(val id: String, val name: String, val slug: String?, val status: String?)

data class RoleItem(val id: String, val name: String, val description: String?, val isSystem: Boolean)

data class UsageMetric(val label: String, val used: Int, val limit: Int?) {
    /** 0..1 share of the limit used; 0 when unlimited. */
    val fraction: Float get() = if (limit != null && limit > 0) (used.toFloat() / limit).coerceIn(0f, 1f) else 0f
    val isAtLimit: Boolean get() = limit != null && limit > 0 && used >= limit
}
