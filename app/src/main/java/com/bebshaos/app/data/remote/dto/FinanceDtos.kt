package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.Serializable

// ─── Customer Khata DTOs ─────────────────────────────────────────────────────

@Serializable
data class KhataCustomerInfoDto(
    val id: String,
    val name: String,
    val customerCode: String? = null
)

@Serializable
data class KhataTransactionDto(
    val id: String,
    val date: String,
    val entryNumber: String,
    val description: String? = null,
    val sourceType: String? = null,
    val sourceId: String? = null,
    val account: String? = null,
    val debit: String,
    val credit: String,
    val runningBalance: String
)

@Serializable
data class CustomerKhataDataDto(
    val customer: KhataCustomerInfoDto = KhataCustomerInfoDto("", ""),
    val openingBalance: String = "0.00",
    val outstanding: String = "0.00",
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 20,
    val transactions: List<KhataTransactionDto> = emptyList()
)

@Serializable
data class CustomerKhataResponseDto(
    val success: Boolean? = null,
    val data: CustomerKhataDataDto? = null,
    val customer: KhataCustomerInfoDto? = null,
    val openingBalance: String? = null,
    val outstanding: String? = null,
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 20,
    val transactions: List<KhataTransactionDto> = emptyList()
) {
    val resolvedCustomer: KhataCustomerInfoDto
        get() = data?.customer ?: customer ?: KhataCustomerInfoDto("", "")

    val resolvedOpeningBalance: String
        get() = data?.openingBalance ?: openingBalance ?: "0.00"

    val resolvedOutstanding: String
        get() = data?.outstanding ?: outstanding ?: "0.00"

    val resolvedTotal: Int
        get() = data?.total ?: total

    val resolvedTransactions: List<KhataTransactionDto>
        get() = data?.transactions ?: transactions
}

// ─── Payments & Customer Collection DTOs ─────────────────────────────────────

@Serializable
data class PaymentAllocationRequestDto(
    val saleId: String? = null,
    val purchaseId: String? = null,
    val amount: String
)

@Serializable
data class CreatePaymentRequestDto(
    val branchId: String,
    val direction: String, // "RECEIVED" or "PAID"
    val customerId: String? = null,
    val supplierId: String? = null,
    val amount: String,
    val method: String, // "CASH", "BANK", "BKASH", "NAGAD", "CARD", "OTHER"
    val reference: String? = null,
    val note: String? = null,
    val allocations: List<PaymentAllocationRequestDto> = emptyList(),
    val idempotencyKey: String
)

@Serializable
data class PaymentBranchInfoDto(
    val id: String,
    val name: String
)

@Serializable
data class PaymentPartyInfoDto(
    val id: String,
    val name: String,
    val phone: String? = null
)

@Serializable
data class PaymentAllocationResponseDto(
    val id: String? = null,
    val paymentId: String? = null,
    val saleId: String? = null,
    val purchaseId: String? = null,
    val amount: String
)

@Serializable
data class PaymentDataDto(
    val id: String = "",
    val paymentNumber: String = "",
    val organizationId: String = "",
    val branchId: String = "",
    val direction: String = "",
    val customerId: String? = null,
    val supplierId: String? = null,
    val amount: Double = 0.0,
    val method: String = "CASH",
    val status: String = "COMPLETED",
    val reference: String? = null,
    val note: String? = null,
    val idempotencyKey: String? = null,
    val createdAt: String? = null,
    val branch: PaymentBranchInfoDto? = null,
    val customer: PaymentPartyInfoDto? = null,
    val supplier: PaymentPartyInfoDto? = null,
    val allocations: List<PaymentAllocationResponseDto> = emptyList()
)

@Serializable
data class PaymentDto(
    val success: Boolean? = null,
    val data: PaymentDataDto? = null,
    val id: String = "",
    val paymentNumber: String = "",
    val organizationId: String = "",
    val branchId: String = "",
    val direction: String = "",
    val customerId: String? = null,
    val supplierId: String? = null,
    val amount: Double = 0.0,
    val method: String = "CASH",
    val status: String = "COMPLETED",
    val reference: String? = null,
    val note: String? = null,
    val idempotencyKey: String? = null,
    val createdAt: String? = null,
    val branch: PaymentBranchInfoDto? = null,
    val customer: PaymentPartyInfoDto? = null,
    val supplier: PaymentPartyInfoDto? = null,
    val allocations: List<PaymentAllocationResponseDto> = emptyList()
) {
    val resolvedId: String
        get() = data?.id?.ifBlank { null } ?: id

    val resolvedPaymentNumber: String
        get() = data?.paymentNumber?.ifBlank { null } ?: paymentNumber

    val resolvedDirection: String
        get() = data?.direction?.ifBlank { null } ?: direction

    val resolvedCustomerId: String?
        get() = data?.customerId ?: customerId

    val resolvedCustomerName: String?
        get() = data?.customer?.name ?: customer?.name

    val resolvedSupplierId: String?
        get() = data?.supplierId ?: supplierId

    val resolvedSupplierName: String?
        get() = data?.supplier?.name ?: supplier?.name

    val resolvedAmount: Double
        get() = data?.amount ?: amount

    val resolvedMethod: String
        get() = data?.method?.ifBlank { null } ?: method

    val resolvedStatus: String
        get() = data?.status?.ifBlank { null } ?: status

    val resolvedReference: String?
        get() = data?.reference ?: reference

    val resolvedNote: String?
        get() = data?.note ?: note

    val resolvedCreatedAt: String?
        get() = data?.createdAt ?: createdAt
}

@Serializable
data class PaymentsPageDto(
    val data: List<PaymentDto> = emptyList(),
    val meta: PageMetaDto? = null
)

// ─── Suppliers DTOs ──────────────────────────────────────────────────────────

@Serializable
data class SupplierDto(
    val id: String,
    val organizationId: String,
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val contactPerson: String? = null,
    val address: String? = null,
    val openingBalance: Double = 0.0,
    val notes: String? = null,
    val status: String = "ACTIVE",
    val createdAt: String? = null,
    val updatedAt: String? = null
)

@Serializable
data class CreateSupplierRequestDto(
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val contactPerson: String? = null,
    val address: String? = null,
    val openingBalance: Double = 0.0,
    val notes: String? = null
)

@Serializable
data class SuppliersPageDto(
    val success: Boolean? = true,
    val data: List<SupplierDto> = emptyList(),
    val meta: PageMetaDto? = null
)

// ─── Purchases DTOs ──────────────────────────────────────────────────────────

@Serializable
data class CreatePurchaseItemRequestDto(
    val productId: String,
    val quantity: Double,
    val unitCost: Double,
    val discount: Double? = 0.0,
    val tax: Double? = 0.0,
    val batchNo: String? = null,
    val expiryDate: String? = null,
    val manufactureDate: String? = null,
    /** Base units per entered unit; left out for plain pieces. */
    val unitFactor: Int? = null
)

@Serializable
data class CreatePurchaseRequestDto(
    val branchId: String,
    val supplierId: String? = null,
    val items: List<CreatePurchaseItemRequestDto>,
    val discount: Double? = 0.0,
    val tax: Double? = 0.0,
    val freight: Double? = 0.0,
    val loading: Double? = 0.0,
    val handling: Double? = 0.0,
    val note: String? = null,
    val idempotencyKey: String? = null
)

@Serializable
data class PurchaseProductInfoDto(
    val id: String,
    val name: String,
    val sku: String? = null,
    val unit: String? = "pcs"
)

@Serializable
data class PurchaseItemDto(
    val id: String,
    val purchaseId: String? = null,
    val productId: String,
    val quantity: Double,
    val unitCost: Double,
    // The server sends `lineTotal` for purchase items; subtotal/total are optional so the
    // purchase (and the list) still decodes.
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val tax: Double = 0.0,
    val total: Double = 0.0,
    val lineTotal: Double = 0.0,
    val batchId: String? = null,
    val product: PurchaseProductInfoDto? = null
)

@Serializable
data class PurchaseDto(
    val id: String,
    val purchaseNumber: String,
    val organizationId: String,
    val branchId: String,
    val supplierId: String? = null,
    val status: String,
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val tax: Double = 0.0,
    val total: Double = 0.0,
    val freight: Double = 0.0,
    val note: String? = null,
    val idempotencyKey: String? = null,
    val createdAt: String? = null,
    val branch: PaymentBranchInfoDto? = null,
    val supplier: PaymentPartyInfoDto? = null,
    val items: List<PurchaseItemDto> = emptyList()
)

@Serializable
data class PurchasesPageDto(
    val data: List<PurchaseDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 20,
    val totalPages: Int = 1
)

// ─── Expenses DTOs ───────────────────────────────────────────────────────────

@Serializable
data class ExpenseCategoryDto(
    val id: String = "",
    val organizationId: String? = null,
    val name: String = "",
    val code: String? = null,
    val description: String? = null,
    val accountId: String? = null,
    val isActive: Boolean = true
)

@Serializable
data class CreateExpenseRequestDto(
    val branchId: String,
    val expenseDate: String? = null,
    val categoryId: String,
    val amount: String,
    val paymentMethod: String,
    val paymentAccountId: String,
    val reference: String? = null,
    val note: String? = null,
    val idempotencyKey: String
)

@Serializable
data class ExpenseDto(
    val id: String = "",
    val expenseNumber: String = "",
    val organizationId: String = "",
    val branchId: String = "",
    val categoryId: String = "",
    val amount: String = "0.00",
    val paymentMethod: String = "CASH",
    val status: String = "COMPLETED",
    val reference: String? = null,
    val note: String? = null,
    val expenseDate: String? = null,
    val category: ExpenseCategoryDto? = null
)

@Serializable
data class ExpensesDataDto(
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 20,
    val expenses: List<ExpenseDto> = emptyList()
)

@Serializable
data class ExpensesEnvelopeDto(
    val success: Boolean? = true,
    val data: ExpensesDataDto? = null,
    val meta: PageMetaDto? = null
) {
    val items: List<ExpenseDto>
        get() = data?.expenses ?: emptyList()
}


// ─── Ledger Accounts DTOs ────────────────────────────────────────────────────

@Serializable
data class LedgerAccountDto(
    val id: String,
    val code: String,
    val name: String,
    val type: String, // ASSET, LIABILITY, EQUITY, REVENUE, EXPENSE
    val category: String, // CASH, BANK, ACCOUNTS_RECEIVABLE, ACCOUNTS_PAYABLE, etc.
    val isActive: Boolean = true
)

// ─── Trial Balance DTOs ──────────────────────────────────────────────────────

@Serializable
data class TrialBalanceRowDto(
    val accountId: String,
    val accountCode: String,
    val accountName: String,
    val accountType: String,
    val accountCategory: String,
    val isActive: Boolean = true,
    val totalDebit: String,
    val totalCredit: String,
    val debitBalance: String,
    val creditBalance: String
)

@Serializable
data class TrialBalanceResponseDto(
    val asOfDate: String = "",
    val branchId: String? = null,
    val totalDebit: String = "0.00",
    val totalCredit: String = "0.00",
    val totalDebitBalance: String = "0.00",
    val totalCreditBalance: String = "0.00",
    val isBalanced: Boolean = true,
    val discrepancy: String = "0.00",
    val rows: List<TrialBalanceRowDto> = emptyList()
)

@Serializable
data class TrialBalanceEnvelope(
    val success: Boolean = true,
    val data: TrialBalanceResponseDto? = null
)

// ─── Reports & Dashboard DTOs ────────────────────────────────────────────────

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
object FlexibleDoubleSerializer : kotlinx.serialization.KSerializer<Double?> {
    override val descriptor: kotlinx.serialization.descriptors.SerialDescriptor =
        kotlinx.serialization.descriptors.PrimitiveSerialDescriptor("FlexibleDouble", kotlinx.serialization.descriptors.PrimitiveKind.DOUBLE)

    override fun serialize(encoder: kotlinx.serialization.encoding.Encoder, value: Double?) {
        if (value != null) encoder.encodeDouble(value) else encoder.encodeNull()
    }

    override fun deserialize(decoder: kotlinx.serialization.encoding.Decoder): Double? {
        val input = decoder as? kotlinx.serialization.json.JsonDecoder
            ?: return runCatching { decoder.decodeDouble() }.getOrNull()
        return try {
            when (val element = input.decodeJsonElement()) {
                is kotlinx.serialization.json.JsonPrimitive -> {
                    element.content.toDoubleOrNull()
                }
                is kotlinx.serialization.json.JsonNull -> null
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }
}

@Serializable
data class DashboardReportResponseDto(
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalSales: Double? = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalCollections: Double? = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalReceivables: Double? = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val estimatedInventoryValue: Double? = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalExpenses: Double? = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val totalProfit: Double? = 0.0
)

@Serializable
data class DashboardReportEnvelope(
    val success: Boolean = true,
    val data: DashboardReportResponseDto
)

@Serializable
data class JournalAccountRefDto(val code: String? = null, val name: String? = null)

@Serializable
data class JournalEntryLineDto(
    val id: String? = null,
    val accountId: String,
    val accountName: String? = null,
    val accountCode: String? = null,
    /** The server nests the account's name and code in here. */
    val account: JournalAccountRefDto? = null,
    val debit: Double = 0.0,
    val credit: Double = 0.0,
    val description: String? = null
) {
    val shownName: String? get() = accountName ?: account?.name
    val shownCode: String? get() = accountCode ?: account?.code
}

@Serializable
data class JournalEntryDto(
    val id: String,
    val organizationId: String,
    val branchId: String? = null,
    val entryNumber: String,
    val date: String? = null,
    val entryDate: String? = null,
    val createdAt: String? = null,
    val description: String? = null,
    val status: String = "POSTED",
    val lines: List<JournalEntryLineDto> = emptyList()
) {
    val shownDate: String? get() = date ?: entryDate ?: createdAt

    /**
     * The money of the entry: what each account gained. A part-paid sale moves its cash through the
     * customer's account, so accounts are netted first; the cost of the goods (5xxx) is not its price.
     */
    val amount: Double
        get() = lines.filterNot { it.shownCode?.startsWith("5") == true }
            .groupBy { it.accountId }.values.sumOf { rows -> rows.sumOf { it.debit - it.credit }.coerceAtLeast(0.0) }
            .takeIf { it > 0 } ?: lines.sumOf { it.debit }
}

@Serializable
data class JournalEntriesPageDto(
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 20,
    val entries: List<JournalEntryDto> = emptyList()
)

@Serializable
data class SubscriptionUsageMetricDto(
    val current: Int = 0,
    /** The backend sends `used`; `current` is kept for older payloads. */
    val used: Int? = null,
    val limit: Int? = null
) {
    val value: Int get() = used ?: current
}

@Serializable
data class SubscriptionUsageDto(
    val branches: SubscriptionUsageMetricDto? = null,
    val staff: SubscriptionUsageMetricDto? = null,
    val products: SubscriptionUsageMetricDto? = null,
    val transactions: SubscriptionUsageMetricDto? = null
)

@Serializable
data class SubscriptionDetailsDto(
    val id: String? = null,
    val planCode: String = "FREE",
    val status: String = "ACTIVE",
    val currentPeriodEnd: String? = null
)

@Serializable
data class MemberUserDto(
    val id: String,
    val name: String,
    val email: String
)

@Serializable
data class MemberRoleDto(
    val id: String,
    val name: String
)

@Serializable
data class MemberDto(
    val id: String,
    val organizationId: String,
    val userId: String,
    val roleId: String,
    val user: MemberUserDto? = null,
    val role: MemberRoleDto? = null,
    val createdAt: String? = null
)

@Serializable
data class MembersResponseDto(
    val success: Boolean = true,
    val data: List<MemberDto> = emptyList()
)

// ─── Business Loans & Installments DTOs ──────────────────────────────────────

@Serializable
data class LoanPaymentDto(
    val id: String = "",
    val amount: Double = 0.0,
    val paidAt: String = "",
    val method: String = "CASH",
    val note: String? = null,
    val createdAt: String = ""
)

@Serializable
data class BusinessLoanDto(
    val id: String = "",
    val lenderType: String = "BANK",
    val lenderName: String = "",
    val lenderPhone: String? = null,
    val principalAmount: Double = 0.0,
    val interestRate: Double = 0.0,
    val totalPayable: Double = 0.0,
    val totalInstallments: Int = 1,
    val monthlyInstallment: Double = 0.0,
    val takenDate: String = "",
    val firstInstallmentDate: String = "",
    val notes: String? = null,
    val totalPaid: Double = 0.0,
    val remainingAmount: Double = 0.0,
    val paidInstallmentsCount: Int = 0,
    val remainingInstallments: Int = 0,
    val nextDueDate: String? = null,
    val status: String = "ACTIVE",
    val createdAt: String = "",
    val payments: List<LoanPaymentDto> = emptyList()
)

@Serializable
data class LoansListEnvelopeDto(
    val success: Boolean = true,
    val data: List<BusinessLoanDto> = emptyList()
)

@Serializable
data class SingleLoanEnvelopeDto(
    val success: Boolean = true,
    val data: BusinessLoanDto? = null
)

@Serializable
data class CreateLoanRequestDto(
    val lenderType: String,
    val lenderName: String,
    val lenderPhone: String? = null,
    val principalAmount: Double,
    val interestRate: Double = 0.0,
    val totalPayable: Double,
    val totalInstallments: Int,
    val monthlyInstallment: Double,
    val takenDate: String,
    val firstInstallmentDate: String,
    val notes: String? = null
)

@Serializable
data class RecordLoanPaymentRequestDto(
    val amount: Double,
    val paidAt: String,
    val method: String,
    val note: String? = null
)

// ─── Manual Journal Entry (Hisaber Khata) DTOs ───────────────────────────────

@Serializable
data class JournalEntryLineRequestDto(
    val accountId: String,
    val debit: Double,
    val credit: Double,
    val customerId: String? = null,
    val description: String? = null
)

@Serializable
data class CreateManualJournalEntryRequestDto(
    val branchId: String? = null,
    val description: String,
    val sourceType: String = "MANUAL",
    val lines: List<JournalEntryLineRequestDto>
)

// ─── Sales Summary & Itemized Entries Report DTOs ────────────────────────────

@Serializable
data class ReportSalesDetailItemDto(
    val id: String = "",
    val date: String = "",
    val reference: String = "",
    val source: String = "POS",
    val customerName: String? = null,
    val itemsSummary: String = "",
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val paymentStatus: String = "PAID"
)

@Serializable
data class ReportSalesSummaryInnerDto(
    val totalSales: Double = 0.0,
    val totalPaid: Double = 0.0,
    val totalDue: Double = 0.0,
    val totalReturns: Double = 0.0,
    val totalDiscount: Double = 0.0,
    val netSales: Double = 0.0,
    val count: Int = 0
)

@Serializable
data class ReportSalesDayDto(val date: String = "", val amount: Double = 0.0, val count: Int = 0)

@Serializable
data class ReportSalesDataDto(
    val summary: ReportSalesSummaryInnerDto = ReportSalesSummaryInnerDto(),
    val trend: List<ReportSalesDayDto> = emptyList(),
    val entries: List<ReportSalesDetailItemDto> = emptyList()
)

@Serializable
data class SalesSummaryEnvelopeDto(
    val success: Boolean = true,
    val data: ReportSalesDataDto? = null
)
