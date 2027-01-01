package com.bebshaos.app.domain.repository

import com.bebshaos.app.domain.model.AccountBalance
import com.bebshaos.app.domain.model.AccountItem
import com.bebshaos.app.domain.model.AccountStatement
import com.bebshaos.app.domain.model.BillingCycle
import com.bebshaos.app.domain.model.BillingInvoice
import com.bebshaos.app.domain.model.BillingPlan
import com.bebshaos.app.domain.model.CatalogItem
import com.bebshaos.app.domain.model.CheckoutSession
import com.bebshaos.app.domain.model.CurrentSubscription
import com.bebshaos.app.domain.model.ExpenseCategoryItem
import com.bebshaos.app.domain.model.ExpensesReport
import com.bebshaos.app.domain.model.InventoryReport
import com.bebshaos.app.domain.model.JournalLineInput
import com.bebshaos.app.domain.model.ManualPaymentProvider
import com.bebshaos.app.domain.model.OrganizationProfile
import com.bebshaos.app.domain.model.OutstandingReport
import com.bebshaos.app.domain.model.ProductProfitabilityReport
import com.bebshaos.app.domain.model.ProfitLossReport
import com.bebshaos.app.domain.model.PurchaseDetail
import com.bebshaos.app.domain.model.PurchasesReport
import com.bebshaos.app.domain.model.ReturnSettlement
import com.bebshaos.app.domain.model.RoleItem
import com.bebshaos.app.domain.model.SaleDetail
import com.bebshaos.app.domain.model.SaleReturnResult
import com.bebshaos.app.domain.model.SupplierKhata
import com.bebshaos.app.domain.model.SupplierProfile

/** Date range filter shared by the reports (ISO yyyy-MM-dd strings, both optional). */
data class ReportRange(val startDate: String? = null, val endDate: String? = null, val branchId: String? = null) {
    /**
     * The same limits as exact moments. The server reads a bare "2026-12-24" as midnight UTC,
     * which as an end date would drop everything sold that day after 6 in the morning here.
     */
    val startInstant: String? get() = startDate?.let { if (it.length > 10) it else dayStart(java.time.LocalDate.parse(it)).toString() }
    val endInstant: String? get() = endDate?.let { if (it.length > 10) it else dayStart(java.time.LocalDate.parse(it).plusDays(1)).minusMillis(1).toString() }

    private fun dayStart(day: java.time.LocalDate) = day.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()
}

/**
 * Website features the app did not have before: cancellations, returns, archive/restore,
 * ledger management, capital entries, detailed reports, billing and organization settings.
 *
 * These are online-only on purpose: the backend sync endpoint does not accept them, and they
 * post ledger entries that must be validated by the server at the moment they happen.
 */
interface OperationsRepository {
    // Sales
    suspend fun getSaleDetail(organizationId: String, saleId: String): Result<SaleDetail>
    suspend fun getCustomerSales(organizationId: String, customerId: String): Result<List<SaleDetail>>
    suspend fun cancelSale(organizationId: String, saleId: String, reason: String?): Result<Unit>
    suspend fun returnSaleItems(
        organizationId: String,
        saleId: String,
        quantities: Map<String, Double>,
        settlement: ReturnSettlement,
        reason: String?,
        idempotencyKey: String,
        /** saleItemId to the IMEI / serial numbers coming back. */
        serials: Map<String, List<String>> = emptyMap()
    ): Result<SaleReturnResult>

    // Purchases
    suspend fun getPurchaseDetail(organizationId: String, purchaseId: String): Result<PurchaseDetail>
    suspend fun getSupplierPurchases(organizationId: String, supplierId: String): Result<List<PurchaseDetail>>
    suspend fun cancelPurchase(organizationId: String, purchaseId: String, reason: String?): Result<Unit>

    // Expenses
    suspend fun getExpenseCategories(organizationId: String): Result<List<ExpenseCategoryItem>>
    suspend fun createExpenseCategory(
        organizationId: String,
        name: String,
        code: String,
        description: String?,
        expenseAccountId: String
    ): Result<ExpenseCategoryItem>
    suspend fun setExpenseCategoryActive(organizationId: String, categoryId: String, isActive: Boolean): Result<Unit>
    suspend fun cancelExpense(organizationId: String, expenseId: String, reason: String?): Result<Unit>

    // Suppliers
    suspend fun getSuppliersByStatus(organizationId: String, status: String): Result<List<SupplierProfile>>
    suspend fun getSupplier(organizationId: String, supplierId: String): Result<SupplierProfile>
    suspend fun updateSupplier(
        organizationId: String,
        supplierId: String,
        name: String,
        phone: String?,
        email: String?,
        contactPerson: String?,
        address: String?,
        notes: String?
    ): Result<SupplierProfile>
    suspend fun archiveSupplier(organizationId: String, supplierId: String): Result<Unit>
    suspend fun restoreSupplier(organizationId: String, supplierId: String): Result<Unit>
    suspend fun getSupplierKhata(organizationId: String, supplierId: String): Result<SupplierKhata>

    // Customers & products
    suspend fun archiveCustomer(organizationId: String, customerId: String): Result<Unit>
    suspend fun getProductsByStatus(status: String, search: String? = null): Result<List<CatalogItem>>
    suspend fun archiveProduct(organizationId: String, productId: String): Result<Unit>
    suspend fun restoreProduct(organizationId: String, productId: String): Result<Unit>

    // Inventory
    /** Batches of batch-tracked products, soonest expiry first, with expired/expiring totals. */
    suspend fun getBatches(
        filter: com.bebshaos.app.domain.model.BatchFilter,
        withinDays: Int = 90,
        search: String? = null
    ): Result<Pair<List<com.bebshaos.app.domain.model.ProductBatch>, com.bebshaos.app.domain.model.BatchSummary?>> =
        Result.failure(UnsupportedOperationException("getBatches"))

    /** Removes stock of one batch (expired or damaged). */
    suspend fun writeOffBatch(batchId: String, quantity: Double, note: String?, idempotencyKey: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("writeOffBatch"))

    suspend fun stockOut(
        branchId: String,
        productId: String,
        quantity: Double,
        note: String?,
        idempotencyKey: String
    ): Result<Unit>
    suspend fun transferStock(
        fromBranchId: String,
        toBranchId: String,
        items: Map<String, Double>,
        note: String?,
        idempotencyKey: String
    ): Result<String>

    // Branches
    suspend fun updateBranch(
        organizationId: String,
        branchId: String,
        name: String,
        code: String?,
        address: String?,
        phone: String?
    ): Result<Unit>
    suspend fun archiveBranch(organizationId: String, branchId: String): Result<Unit>

    // Ledger
    suspend fun listAccounts(organizationId: String): Result<List<AccountItem>>
    suspend fun createAccount(organizationId: String, code: String, name: String, type: String, category: String): Result<AccountItem>
    suspend fun updateAccount(organizationId: String, accountId: String, name: String?, isActive: Boolean?): Result<AccountItem>
    suspend fun getAccountBalance(organizationId: String, accountId: String): Result<AccountBalance>
    suspend fun getAccountStatement(
        organizationId: String,
        accountId: String,
        dateFrom: String? = null,
        dateTo: String? = null,
        page: Int = 1
    ): Result<AccountStatement>
    suspend fun postJournalEntry(
        organizationId: String,
        branchId: String?,
        description: String,
        lines: List<JournalLineInput>,
        idempotencyKey: String
    ): Result<String>
    suspend fun reverseJournalEntry(organizationId: String, entryId: String, reason: String): Result<Unit>

    // Reports
    suspend fun getProfitLoss(organizationId: String, range: ReportRange): Result<ProfitLossReport>
    suspend fun getPurchasesReport(organizationId: String, range: ReportRange): Result<PurchasesReport>
    suspend fun getExpensesReport(organizationId: String, range: ReportRange): Result<ExpensesReport>
    suspend fun getInventoryReport(organizationId: String, branchId: String? = null): Result<InventoryReport>
    suspend fun getOutstandingReport(organizationId: String, branchId: String? = null): Result<OutstandingReport>
    suspend fun getProductProfitability(organizationId: String, range: ReportRange): Result<ProductProfitabilityReport>

    // Billing
    suspend fun getUsage(organizationId: String): Result<List<com.bebshaos.app.domain.model.UsageMetric>>
    suspend fun getPlans(): Result<List<BillingPlan>>
    suspend fun getCurrentSubscription(organizationId: String): Result<CurrentSubscription?>
    suspend fun getBillingInvoices(organizationId: String): Result<List<BillingInvoice>>
    suspend fun startPlanCheckout(organizationId: String, planCode: String, cycle: BillingCycle): Result<CheckoutSession>
    suspend fun startInvoiceCheckout(organizationId: String, invoiceId: String): Result<CheckoutSession>
    suspend fun submitManualPlanPayment(
        organizationId: String,
        planCode: String,
        cycle: BillingCycle,
        provider: ManualPaymentProvider,
        transactionId: String
    ): Result<Unit>
    suspend fun submitManualInvoicePayment(
        organizationId: String,
        invoiceId: String,
        provider: ManualPaymentProvider,
        transactionId: String
    ): Result<Unit>
    suspend fun cancelSubscription(organizationId: String, reason: String?): Result<Unit>
    suspend fun reactivateSubscription(organizationId: String): Result<Unit>

    // Organization & team
    suspend fun getOrganization(organizationId: String): Result<OrganizationProfile>
    suspend fun renameOrganization(organizationId: String, name: String): Result<OrganizationProfile>
    suspend fun getRoles(organizationId: String): Result<List<RoleItem>>
    suspend fun addMember(organizationId: String, email: String, name: String?, roleId: String): Result<Unit>
}
