package com.bebshaos.app.domain.model

import java.math.BigDecimal

// ─── Khata Models ────────────────────────────────────────────────────────────

data class KhataTransaction(
    val id: String,
    val date: String,
    val entryNumber: String,
    val description: String?,
    val sourceType: String?,
    val sourceId: String?,
    val account: String?,
    val debit: BigDecimal,
    val credit: BigDecimal,
    val runningBalance: BigDecimal
)

data class CustomerKhata(
    val customerId: String,
    val customerName: String,
    val customerCode: String?,
    val openingBalance: BigDecimal,
    val outstanding: BigDecimal,
    val total: Int,
    val transactions: List<KhataTransaction>
)

// ─── Payment Models ──────────────────────────────────────────────────────────

enum class AppPaymentMethod(val apiValue: String, val displayName: String) {
    CASH("CASH", "Cash (নগদ)"),
    BANK("BANK", "Bank Transfer"),
    BKASH("BKASH", "bKash"),
    NAGAD("NAGAD", "Nagad"),
    CARD("CARD", "Debit/Credit Card"),
    OTHER("OTHER", "Other")
}

data class PaymentRecord(
    val id: String,
    val paymentNumber: String,
    val direction: String,
    val customerId: String?,
    val customerName: String?,
    val supplierId: String?,
    val supplierName: String?,
    val amount: BigDecimal,
    val method: String,
    val status: String,
    val reference: String?,
    val note: String?,
    val createdAt: String?
)

// ─── Supplier Models ─────────────────────────────────────────────────────────

data class Supplier(
    val id: String,
    val organizationId: String,
    val name: String,
    val phone: String?,
    val email: String?,
    val contactPerson: String?,
    val address: String?,
    val openingBalance: BigDecimal,
    val notes: String?,
    val status: String
)

// ─── Purchase Models ─────────────────────────────────────────────────────────

data class PurchaseItemLine(
    val productId: String,
    val productName: String,
    val quantity: BigDecimal,
    val unitCost: BigDecimal,
    val discount: BigDecimal = BigDecimal.ZERO,
    val tax: BigDecimal = BigDecimal.ZERO,
    /** Base units per entered unit: 1 = pieces; 100 = quantity and unitCost are per box of 100. */
    val unitFactor: Int = 1,
    /** Pack name shown for the line (e.g. বক্স); null for the base unit. */
    val packName: String? = null,
    /** Batch / expiry, required by the server for products that track batches. Dates are YYYY-MM-DD. */
    val batchNo: String? = null,
    val expiryDate: String? = null,
    val manufactureDate: String? = null
) {
    val totalCost: BigDecimal
        get() = quantity.multiply(unitCost).minus(discount).add(tax)
}

data class PurchaseRecord(
    val id: String,
    val purchaseNumber: String,
    val branchId: String,
    val branchName: String?,
    val supplierId: String?,
    val supplierName: String?,
    val status: String,
    val subtotal: BigDecimal,
    val discount: BigDecimal,
    val tax: BigDecimal,
    val freight: BigDecimal,
    val total: BigDecimal,
    val note: String?,
    val createdAt: String?
)

// ─── Expense Models ──────────────────────────────────────────────────────────

data class ExpenseCategory(
    val id: String,
    val name: String,
    val code: String,
    val description: String?,
    val accountId: String?
)

data class ExpenseRecord(
    val id: String,
    val expenseNumber: String,
    val categoryName: String,
    val amount: BigDecimal,
    val paymentMethod: String,
    val status: String,
    val reference: String?,
    val note: String?,
    val expenseDate: String?
)

// ─── Ledger Account Models ───────────────────────────────────────────────────

data class LedgerAccount(
    val id: String,
    val code: String,
    val name: String,
    val type: String,
    val category: String,
    val isActive: Boolean
)

// ─── Trial Balance Models ────────────────────────────────────────────────────

data class TrialBalanceRow(
    val accountId: String,
    val accountCode: String,
    val accountName: String,
    val accountType: String,
    val totalDebit: BigDecimal,
    val totalCredit: BigDecimal,
    val debitBalance: BigDecimal,
    val creditBalance: BigDecimal
)

data class TrialBalanceReport(
    val asOfDate: String,
    val branchId: String?,
    val totalDebit: BigDecimal,
    val totalCredit: BigDecimal,
    val totalDebitBalance: BigDecimal,
    val totalCreditBalance: BigDecimal,
    val isBalanced: Boolean,
    val discrepancy: BigDecimal,
    val rows: List<TrialBalanceRow>
)

// ─── Dashboard Report Models ─────────────────────────────────────────────────

data class DashboardSummary(
    val totalSales: BigDecimal,
    val totalCollections: BigDecimal,
    val totalReceivables: BigDecimal,
    val estimatedInventoryValue: BigDecimal,
    val totalExpenses: BigDecimal = BigDecimal.ZERO,
    val totalProfit: BigDecimal = BigDecimal.ZERO
)

data class JournalEntryLine(
    val id: String?,
    val accountId: String,
    val accountName: String?,
    val accountCode: String?,
    val debit: java.math.BigDecimal,
    val credit: java.math.BigDecimal,
    val description: String?
)

data class JournalEntry(
    val id: String,
    val organizationId: String,
    val entryNumber: String,
    val date: String?,
    val description: String?,
    val status: String,
    val lines: List<JournalEntryLine>
)

data class SubscriptionUsage(
    val branchCount: Int,
    val maxBranches: Int?,
    val staffCount: Int,
    val maxStaff: Int?,
    val productCount: Int,
    val maxProducts: Int?
)

data class Member(
    val id: String,
    val organizationId: String,
    val userId: String,
    val name: String,
    val email: String,
    val roleName: String
)
