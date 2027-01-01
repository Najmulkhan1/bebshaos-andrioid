package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.KSerializer
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * Prisma Decimal values arrive as strings ("1500.0000") while report aggregates arrive
 * as plain numbers. This serializer accepts both, plus null, and falls back to 0.0.
 */
object LenientDoubleSerializer : KSerializer<Double> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("LenientDouble", PrimitiveKind.DOUBLE)

    override fun deserialize(decoder: Decoder): Double {
        if (decoder is JsonDecoder) {
            val element = decoder.decodeJsonElement()
            if (element is JsonNull) return 0.0
            if (element is JsonPrimitive) return element.content.toDoubleOrNull() ?: 0.0
            return 0.0
        }
        return decoder.decodeDouble()
    }

    override fun serialize(encoder: Encoder, value: Double) = encoder.encodeDouble(value)
}

typealias FlexDouble = @Serializable(with = LenientDoubleSerializer::class) Double

/** Standard backend wrapper: `{ success, data, meta }`. */
@Serializable
data class DataEnvelope<T>(
    val success: Boolean? = null,
    val message: String? = null,
    val data: T? = null,
    val meta: PageMetaDto? = null
)

@Serializable
data class ReasonRequestDto(val reason: String? = null)

// ─── Sales: detail, cancel, return ───────────────────────────────────────────

@Serializable
data class SaleDetailItemDto(
    val id: String = "",
    val productId: String = "",
    val quantity: FlexDouble = 0.0,
    val returnedQuantity: FlexDouble = 0.0,
    val unitPrice: FlexDouble = 0.0,
    val lineTotal: FlexDouble = 0.0,
    val product: SaleItemProductDto? = null,
    val serials: List<String> = emptyList()
)

@Serializable
data class SaleDetailDto(
    val id: String = "",
    val saleNumber: String = "",
    val invoiceNumber: String? = null,
    val status: String = "",
    val branchId: String = "",
    val customerId: String? = null,
    val totalAmount: FlexDouble = 0.0,
    val paidAmount: FlexDouble = 0.0,
    val note: String? = null,
    val createdAt: String? = null,
    val items: List<SaleDetailItemDto> = emptyList(),
    val customer: SaleCustomerDto? = null,
    val branch: SaleBranchDto? = null
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class SaleReturnItemRequestDto(
    val saleItemId: String,
    val quantity: Double,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val serials: List<String>? = null
)

@Serializable
data class CreateSaleReturnRequestDto(
    val items: List<SaleReturnItemRequestDto>,
    val settlement: String? = null,
    val reason: String? = null,
    val idempotencyKey: String? = null
)

@Serializable
data class SaleReturnResultDto(
    val id: String = "",
    val returnNumber: String? = null,
    val totalAmount: FlexDouble = 0.0,
    val settlement: String? = null
)

// ─── Purchases ───────────────────────────────────────────────────────────────

@Serializable
data class PurchaseDetailItemProductDto(val id: String = "", val name: String = "", val unit: String? = null)

@Serializable
data class PurchaseDetailItemDto(
    val id: String = "",
    val productId: String = "",
    val quantity: FlexDouble = 0.0,
    val unitCost: FlexDouble = 0.0,
    val lineTotal: FlexDouble = 0.0,
    val product: PurchaseDetailItemProductDto? = null
)

@Serializable
data class NamedRefDto(val id: String = "", val name: String = "")

@Serializable
data class PurchaseDetailDto(
    val id: String = "",
    val purchaseNumber: String = "",
    val status: String = "",
    val subtotal: FlexDouble = 0.0,
    val discount: FlexDouble = 0.0,
    val tax: FlexDouble = 0.0,
    val freight: FlexDouble = 0.0,
    val total: FlexDouble = 0.0,
    val paidAmount: FlexDouble = 0.0,
    val note: String? = null,
    val createdAt: String? = null,
    val supplier: NamedRefDto? = null,
    val branch: NamedRefDto? = null,
    val items: List<PurchaseDetailItemDto> = emptyList()
)

// ─── Expenses ────────────────────────────────────────────────────────────────

@Serializable
data class CreateExpenseCategoryRequestDto(
    val name: String,
    val code: String,
    val description: String? = null,
    val expenseAccountId: String,
    val isActive: Boolean = true
)

@Serializable
data class UpdateExpenseCategoryRequestDto(
    val name: String? = null,
    val description: String? = null,
    val isActive: Boolean? = null
)

@Serializable
data class ExpenseCategoryRecordDto(
    val id: String = "",
    val name: String = "",
    val code: String? = null,
    val description: String? = null,
    val isActive: Boolean = true
)

@Serializable
data class ExpenseStatusDto(
    val id: String = "",
    val expenseNumber: String = "",
    val status: String = ""
)

// ─── Suppliers ───────────────────────────────────────────────────────────────

@Serializable
data class UpdateSupplierRequestDto(
    val name: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val contactPerson: String? = null,
    val address: String? = null,
    val notes: String? = null
)

@Serializable
data class SupplierRecordDto(
    val id: String = "",
    val name: String = "",
    val supplierCode: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val contactPerson: String? = null,
    val address: String? = null,
    val notes: String? = null,
    val openingBalance: FlexDouble = 0.0,
    val status: String = "ACTIVE"
)

@Serializable
data class PartyKhataTransactionDto(
    val id: String = "",
    val date: String? = null,
    val entryNumber: String? = null,
    val description: String? = null,
    val sourceType: String? = null,
    val debit: FlexDouble = 0.0,
    val credit: FlexDouble = 0.0,
    val runningBalance: FlexDouble = 0.0
)

@Serializable
data class SupplierKhataDto(
    val outstanding: FlexDouble = 0.0,
    val total: Int = 0,
    val transactions: List<PartyKhataTransactionDto> = emptyList()
)

// ─── Customers / products (server-side lists for archive & restore) ─────────

@Serializable
data class ArchivableRecordDto(
    val id: String = "",
    val name: String = "",
    val sku: String? = null,
    val barcode: String? = null,
    val sellingPrice: FlexDouble = 0.0,
    val unit: String? = null,
    val status: String = ""
)

// ─── Inventory ───────────────────────────────────────────────────────────────

@Serializable
data class StockOutRequestDto(
    val branchId: String,
    val productId: String,
    val quantity: Double,
    val note: String? = null,
    val idempotencyKey: String? = null
)

@Serializable
data class TransferItemRequestDto(val productId: String, val quantity: Double)

@Serializable
data class StockTransferRequestDto(
    val fromBranchId: String,
    val toBranchId: String,
    val items: List<TransferItemRequestDto>,
    val note: String? = null,
    val idempotencyKey: String? = null
)

@Serializable
data class StockTransferResultDto(val transferId: String = "", val createdAt: String? = null)

// ─── Branches ────────────────────────────────────────────────────────────────

@Serializable
data class UpdateBranchRequestDto(
    val name: String? = null,
    val code: String? = null,
    val address: String? = null,
    val phone: String? = null
)

// ─── Ledger accounts & statements ────────────────────────────────────────────

@Serializable
data class AccountRecordDto(
    val id: String = "",
    val code: String = "",
    val name: String = "",
    val type: String = "",
    val category: String = "",
    val isActive: Boolean = true,
    val isSystem: Boolean = false
)

@Serializable
data class CreateAccountRequestDto(
    val code: String,
    val name: String,
    val type: String,
    val category: String
)

@Serializable
data class UpdateAccountRequestDto(
    val name: String? = null,
    val isActive: Boolean? = null
)

@Serializable
data class AccountBalanceDto(
    val totalDebit: FlexDouble = 0.0,
    val totalCredit: FlexDouble = 0.0,
    val balance: FlexDouble = 0.0
)

@Serializable
data class LedgerTransactionDto(
    val id: String = "",
    val date: String? = null,
    val entryNumber: String? = null,
    val description: String? = null,
    val lineDescription: String? = null,
    val sourceType: String? = null,
    val debit: FlexDouble = 0.0,
    val credit: FlexDouble = 0.0,
    val runningBalance: FlexDouble = 0.0,
    val status: String? = null
)

@Serializable
data class AccountLedgerDto(
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 50,
    val transactions: List<LedgerTransactionDto> = emptyList()
)

@Serializable
data class JournalEntryRefDto(
    val id: String = "",
    val entryNumber: String = "",
    val status: String = ""
)

@Serializable
data class CreateJournalEntryRequestDto(
    val branchId: String? = null,
    val description: String,
    val sourceType: String = "MANUAL",
    val idempotencyKey: String? = null,
    val lines: List<JournalEntryLineRequestDto>
)

// ─── Reports ─────────────────────────────────────────────────────────────────

@Serializable
data class ProfitLossLineDto(
    val accountId: String = "",
    val name: String = "",
    val code: String = "",
    val amount: FlexDouble = 0.0
)

@Serializable
data class ProfitLossSectionDto(
    val total: FlexDouble = 0.0,
    val breakdown: List<ProfitLossLineDto> = emptyList()
)

@Serializable
data class ProfitLossDto(
    val totalRevenue: FlexDouble? = null,
    val totalExpense: FlexDouble? = null,
    val revenue: ProfitLossSectionDto? = null,
    val expense: ProfitLossSectionDto? = null,
    val cogs: FlexDouble = 0.0,
    val operatingExpense: FlexDouble = 0.0,
    val grossProfit: FlexDouble = 0.0,
    val grossMarginPercent: FlexDouble = 0.0,
    val netProfit: FlexDouble = 0.0,
    val revenues: List<ProfitLossLineDto>? = null,
    val expenses: List<ProfitLossLineDto>? = null
)

@Serializable
data class PurchasesReportSummaryDto(
    val totalPurchases: FlexDouble = 0.0,
    val totalPaid: FlexDouble = 0.0,
    val totalDue: FlexDouble = 0.0,
    val count: Int = 0
)

@Serializable
data class PurchasesReportRowDto(
    val supplierId: String? = null,
    val supplierName: String = "",
    val total: FlexDouble = 0.0,
    val paidAmount: FlexDouble = 0.0,
    val due: FlexDouble = 0.0
)

@Serializable
data class PurchasesReportDto(
    val summary: PurchasesReportSummaryDto = PurchasesReportSummaryDto(),
    val breakdown: List<PurchasesReportRowDto> = emptyList()
)

@Serializable
data class ExpensesReportSummaryDto(val totalExpenses: FlexDouble = 0.0, val count: Int = 0)

@Serializable
data class ExpensesReportRowDto(
    val categoryId: String = "",
    val categoryName: String = "",
    val amount: FlexDouble = 0.0
)

@Serializable
data class ExpensesReportDto(
    val summary: ExpensesReportSummaryDto = ExpensesReportSummaryDto(),
    val breakdown: List<ExpensesReportRowDto> = emptyList()
)

@Serializable
data class InventoryReportCurrentDto(
    val totalQuantity: FlexDouble = 0.0,
    val estimatedValue: FlexDouble = 0.0
)

@Serializable
data class InventoryReportMovementDto(
    val type: String = "",
    val quantity: FlexDouble = 0.0,
    val count: Int = 0
)

@Serializable
data class InventoryReportDto(
    val current: InventoryReportCurrentDto = InventoryReportCurrentDto(),
    val movements: List<InventoryReportMovementDto> = emptyList()
)

@Serializable
data class OutstandingReportDto(
    val customerOutstanding: FlexDouble = 0.0,
    val supplierOutstanding: FlexDouble = 0.0
)

@Serializable
data class ProductProfitSummaryDto(
    val totalUnitsSold: FlexDouble = 0.0,
    val netRevenue: FlexDouble = 0.0,
    val actualCogs: FlexDouble = 0.0,
    val grossProfit: FlexDouble = 0.0,
    val grossMarginPct: FlexDouble = 0.0,
    val netProfit: FlexDouble = 0.0,
    val profitableCount: Int = 0,
    val lossCount: Int = 0
)

@Serializable
data class ProductProfitItemDto(
    val productId: String = "",
    val productName: String = "",
    val unitsSold: FlexDouble = 0.0,
    val netRevenue: FlexDouble = 0.0,
    val actualCogs: FlexDouble = 0.0,
    val grossProfit: FlexDouble = 0.0,
    val grossMarginPct: FlexDouble = 0.0,
    val netProfit: FlexDouble = 0.0
)

@Serializable
data class ProductProfitabilityDto(
    val summary: ProductProfitSummaryDto = ProductProfitSummaryDto(),
    val products: List<ProductProfitItemDto> = emptyList()
)

// ─── Billing ─────────────────────────────────────────────────────────────────

@Serializable
data class PlanRecordDto(
    val id: String = "",
    val code: String = "",
    val name: String = "",
    val description: String? = null,
    val priceMonthly: FlexDouble = 0.0,
    val priceSixMonths: FlexDouble = 0.0,
    val priceYearly: FlexDouble = 0.0,
    val currency: String = "BDT",
    val maxBranches: Int? = null,
    val maxStaff: Int? = null,
    val maxProducts: Int? = null,
    val isActive: Boolean = true,
    val isPublic: Boolean = true,
    val sortOrder: Int = 0
)

@Serializable
data class SubscriptionRecordDto(
    val id: String = "",
    val planCode: String? = null,
    val status: String = "",
    val billingCycle: String? = null,
    val currentPeriodEnd: String? = null,
    val cancelAtPeriodEnd: Boolean = false,
    val trialEnd: String? = null,
    val plan: PlanRecordDto? = null
)

/** `GET /subscription` may answer either the record itself or `{ subscription, usage }`. */
@Serializable
data class SubscriptionHolderDto(
    val subscription: SubscriptionRecordDto? = null,
    val id: String? = null,
    val planCode: String? = null,
    val status: String? = null,
    val billingCycle: String? = null,
    val currentPeriodEnd: String? = null,
    val cancelAtPeriodEnd: Boolean = false,
    val trialEnd: String? = null,
    val plan: PlanRecordDto? = null
)

@Serializable
data class BillingInvoiceDto(
    val id: String = "",
    val invoiceNumber: String = "",
    val planCode: String? = null,
    val planName: String? = null,
    val billingCycle: String? = null,
    val amount: FlexDouble = 0.0,
    val currency: String = "BDT",
    val status: String = "",
    val paidAt: String? = null,
    val dueDate: String? = null,
    val provider: String? = null,
    val transactionId: String? = null,
    val createdAt: String? = null
)

@Serializable
data class SubscriptionCheckoutRequestDto(
    val planCode: String,
    val billingCycle: String,
    val successUrl: String? = null,
    val cancelUrl: String? = null
)

@Serializable
data class InvoiceCheckoutRequestDto(
    val successUrl: String? = null,
    val cancelUrl: String? = null
)

@Serializable
data class CheckoutSessionDto(
    val checkoutUrl: String = "",
    val sessionId: String? = null,
    val invoiceId: String? = null,
    val invoiceNumber: String? = null,
    val amount: FlexDouble = 0.0,
    val currency: String = "BDT"
)

@Serializable
data class ManualChangePlanRequestDto(
    val planCode: String,
    val billingCycle: String,
    val provider: String,
    val transactionId: String
)

@Serializable
data class ManualInvoicePaymentRequestDto(
    val provider: String,
    val transactionId: String
)

@Serializable
data class CancelSubscriptionRequestDto(
    val immediately: Boolean = false,
    val reason: String? = null
)

// ─── Organization & team ─────────────────────────────────────────────────────

@Serializable
data class UpdateOrganizationRequestDto(val name: String)

@Serializable
data class OrganizationRecordDto(
    val id: String = "",
    val name: String = "",
    val slug: String? = null,
    val status: String? = null,
    val createdAt: String? = null
)

@Serializable
data class RoleRecordDto(
    val id: String = "",
    val name: String = "",
    val description: String? = null,
    val isSystem: Boolean = false
)

@Serializable
data class AddMemberRequestDto(
    val email: String,
    val name: String? = null,
    val roleId: String
)

// ─── Plan usage (`used` is the backend field; `current` kept as a fallback) ──

@Serializable
data class UsageMetricDto(
    val used: Int? = null,
    val current: Int? = null,
    val limit: Int? = null
) {
    val value: Int get() = used ?: current ?: 0
}

@Serializable
data class UsageSummaryDto(
    val branches: UsageMetricDto? = null,
    val staff: UsageMetricDto? = null,
    val products: UsageMetricDto? = null,
    val transactions: UsageMetricDto? = null
)
