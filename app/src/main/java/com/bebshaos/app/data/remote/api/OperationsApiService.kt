package com.bebshaos.app.data.remote.api

import com.bebshaos.app.data.remote.dto.AccountBalanceDto
import com.bebshaos.app.data.remote.dto.AccountLedgerDto
import com.bebshaos.app.data.remote.dto.AccountRecordDto
import com.bebshaos.app.data.remote.dto.AddMemberRequestDto
import com.bebshaos.app.data.remote.dto.ArchivableRecordDto
import com.bebshaos.app.data.remote.dto.BillingInvoiceDto
import com.bebshaos.app.data.remote.dto.BranchDto
import com.bebshaos.app.data.remote.dto.CancelSubscriptionRequestDto
import com.bebshaos.app.data.remote.dto.CheckoutSessionDto
import com.bebshaos.app.data.remote.dto.CreateAccountRequestDto
import com.bebshaos.app.data.remote.dto.CreateExpenseCategoryRequestDto
import com.bebshaos.app.data.remote.dto.CreateJournalEntryRequestDto
import com.bebshaos.app.data.remote.dto.CreateSaleReturnRequestDto
import com.bebshaos.app.data.remote.dto.DataEnvelope
import com.bebshaos.app.data.remote.dto.ExpenseCategoryRecordDto
import com.bebshaos.app.data.remote.dto.ExpenseStatusDto
import com.bebshaos.app.data.remote.dto.ExpensesReportDto
import com.bebshaos.app.data.remote.dto.InventoryReportDto
import com.bebshaos.app.data.remote.dto.InvoiceCheckoutRequestDto
import com.bebshaos.app.data.remote.dto.JournalEntryRefDto
import com.bebshaos.app.data.remote.dto.ManualChangePlanRequestDto
import com.bebshaos.app.data.remote.dto.ManualInvoicePaymentRequestDto
import com.bebshaos.app.data.remote.dto.OrganizationRecordDto
import com.bebshaos.app.data.remote.dto.OutstandingReportDto
import com.bebshaos.app.data.remote.dto.PlanRecordDto
import com.bebshaos.app.data.remote.dto.ProductProfitabilityDto
import com.bebshaos.app.data.remote.dto.ProfitLossDto
import com.bebshaos.app.data.remote.dto.PurchaseDetailDto
import com.bebshaos.app.data.remote.dto.PurchasesReportDto
import com.bebshaos.app.data.remote.dto.ReasonRequestDto
import com.bebshaos.app.data.remote.dto.RoleRecordDto
import com.bebshaos.app.data.remote.dto.SaleDetailDto
import com.bebshaos.app.data.remote.dto.SaleReturnResultDto
import com.bebshaos.app.data.remote.dto.StockOutRequestDto
import com.bebshaos.app.data.remote.dto.StockTransferRequestDto
import com.bebshaos.app.data.remote.dto.StockTransferResultDto
import com.bebshaos.app.data.remote.dto.SubscriptionCheckoutRequestDto
import com.bebshaos.app.data.remote.dto.SubscriptionHolderDto
import com.bebshaos.app.data.remote.dto.SupplierKhataDto
import com.bebshaos.app.data.remote.dto.SupplierRecordDto
import com.bebshaos.app.data.remote.dto.UpdateAccountRequestDto
import com.bebshaos.app.data.remote.dto.UpdateBranchRequestDto
import com.bebshaos.app.data.remote.dto.UpdateExpenseCategoryRequestDto
import com.bebshaos.app.data.remote.dto.UpdateOrganizationRequestDto
import com.bebshaos.app.data.remote.dto.UpdateSupplierRequestDto
import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Endpoints the website uses that the app did not call before (website parity).
 * Every response uses the backend's `{ success, data, meta }` wrapper.
 */
interface OperationsApiService {

    // ─── Sales ───────────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/sales/{saleId}")
    suspend fun getSaleDetail(
        @Path("orgId") organizationId: String,
        @Path("saleId") saleId: String
    ): Response<DataEnvelope<SaleDetailDto>>

    @GET("organizations/{orgId}/sales")
    suspend fun getSalesForCustomer(
        @Path("orgId") organizationId: String,
        @Query("customerId") customerId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<DataEnvelope<List<SaleDetailDto>>>

    @POST("organizations/{orgId}/sales/{saleId}/cancel")
    suspend fun cancelSale(
        @Path("orgId") organizationId: String,
        @Path("saleId") saleId: String,
        @Body request: ReasonRequestDto
    ): Response<DataEnvelope<SaleDetailDto>>

    @POST("organizations/{orgId}/sales/{saleId}/returns")
    suspend fun createSaleReturn(
        @Path("orgId") organizationId: String,
        @Path("saleId") saleId: String,
        @Body request: CreateSaleReturnRequestDto
    ): Response<DataEnvelope<SaleReturnResultDto>>

    // ─── Purchases ───────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/purchases/{purchaseId}")
    suspend fun getPurchaseDetail(
        @Path("orgId") organizationId: String,
        @Path("purchaseId") purchaseId: String
    ): Response<DataEnvelope<PurchaseDetailDto>>

    @GET("organizations/{orgId}/purchases")
    suspend fun getPurchasesForSupplier(
        @Path("orgId") organizationId: String,
        @Query("supplierId") supplierId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<DataEnvelope<List<PurchaseDetailDto>>>

    @POST("organizations/{orgId}/purchases/{purchaseId}/cancel")
    suspend fun cancelPurchase(
        @Path("orgId") organizationId: String,
        @Path("purchaseId") purchaseId: String,
        @Body request: ReasonRequestDto
    ): Response<DataEnvelope<PurchaseDetailDto>>

    // ─── Expenses ────────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/expenses/categories")
    suspend fun getExpenseCategories(
        @Path("orgId") organizationId: String
    ): Response<DataEnvelope<List<ExpenseCategoryRecordDto>>>

    @POST("organizations/{orgId}/expenses/categories")
    suspend fun createExpenseCategory(
        @Path("orgId") organizationId: String,
        @Body request: CreateExpenseCategoryRequestDto
    ): Response<DataEnvelope<ExpenseCategoryRecordDto>>

    @PATCH("organizations/{orgId}/expenses/categories/{categoryId}")
    suspend fun updateExpenseCategory(
        @Path("orgId") organizationId: String,
        @Path("categoryId") categoryId: String,
        @Body request: UpdateExpenseCategoryRequestDto
    ): Response<DataEnvelope<ExpenseCategoryRecordDto>>

    @POST("organizations/{orgId}/expenses/{expenseId}/cancel")
    suspend fun cancelExpense(
        @Path("orgId") organizationId: String,
        @Path("expenseId") expenseId: String,
        @Body request: ReasonRequestDto
    ): Response<DataEnvelope<ExpenseStatusDto>>

    // ─── Suppliers ───────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/suppliers")
    suspend fun getSuppliersByStatus(
        @Path("orgId") organizationId: String,
        @Query("status") status: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<DataEnvelope<List<SupplierRecordDto>>>

    @GET("organizations/{orgId}/suppliers/{supplierId}")
    suspend fun getSupplier(
        @Path("orgId") organizationId: String,
        @Path("supplierId") supplierId: String
    ): Response<DataEnvelope<SupplierRecordDto>>

    @PATCH("organizations/{orgId}/suppliers/{supplierId}")
    suspend fun updateSupplier(
        @Path("orgId") organizationId: String,
        @Path("supplierId") supplierId: String,
        @Body request: UpdateSupplierRequestDto
    ): Response<DataEnvelope<SupplierRecordDto>>

    @DELETE("organizations/{orgId}/suppliers/{supplierId}")
    suspend fun archiveSupplier(
        @Path("orgId") organizationId: String,
        @Path("supplierId") supplierId: String
    ): Response<DataEnvelope<SupplierRecordDto>>

    @POST("organizations/{orgId}/suppliers/{supplierId}/restore")
    suspend fun restoreSupplier(
        @Path("orgId") organizationId: String,
        @Path("supplierId") supplierId: String,
        @Body body: Map<String, String> = emptyMap()
    ): Response<DataEnvelope<SupplierRecordDto>>

    @GET("organizations/{orgId}/suppliers/{supplierId}/khata")
    suspend fun getSupplierKhata(
        @Path("orgId") organizationId: String,
        @Path("supplierId") supplierId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<DataEnvelope<SupplierKhataDto>>

    // ─── Customers ───────────────────────────────────────────────────────────
    @DELETE("organizations/{orgId}/customers/{customerId}")
    suspend fun archiveCustomer(
        @Path("orgId") organizationId: String,
        @Path("customerId") customerId: String
    ): Response<DataEnvelope<ArchivableRecordDto>>

    // ─── Products ────────────────────────────────────────────────────────────
    @GET("products")
    suspend fun getProductsByStatus(
        @Query("status") status: String,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<DataEnvelope<List<ArchivableRecordDto>>>

    @DELETE("products/{id}/archive")
    suspend fun archiveProduct(@Path("id") productId: String): Response<DataEnvelope<ArchivableRecordDto>>

    @POST("products/{id}/restore")
    suspend fun restoreProduct(
        @Path("id") productId: String,
        @Body body: Map<String, String> = emptyMap()
    ): Response<DataEnvelope<ArchivableRecordDto>>

    // ─── Inventory ───────────────────────────────────────────────────────────
    @POST("inventory/stock-out")
    suspend fun stockOut(@Body request: StockOutRequestDto): Response<DataEnvelope<JsonElement>>

    @GET("inventory/batches")
    suspend fun getBatches(
        @Query("status") status: String? = null,
        @Query("withinDays") withinDays: Int? = null,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 100
    ): Response<com.bebshaos.app.data.remote.dto.BatchPageEnvelope>

    @POST("inventory/batches/{batchId}/write-off")
    suspend fun writeOffBatch(
        @Path("batchId") batchId: String,
        @Body request: com.bebshaos.app.data.remote.dto.BatchWriteOffRequestDto
    ): Response<DataEnvelope<JsonElement>>

    @POST("inventory/transfer")
    suspend fun transferStock(@Body request: StockTransferRequestDto): Response<DataEnvelope<StockTransferResultDto>>

    // ─── Branches ────────────────────────────────────────────────────────────
    @PATCH("organizations/{orgId}/branches/{branchId}")
    suspend fun updateBranch(
        @Path("orgId") organizationId: String,
        @Path("branchId") branchId: String,
        @Body request: UpdateBranchRequestDto
    ): Response<DataEnvelope<BranchDto>>

    @DELETE("organizations/{orgId}/branches/{branchId}")
    suspend fun archiveBranch(
        @Path("orgId") organizationId: String,
        @Path("branchId") branchId: String
    ): Response<DataEnvelope<BranchDto>>

    // ─── Ledger ──────────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/ledger/accounts")
    suspend fun listAccounts(@Path("orgId") organizationId: String): Response<DataEnvelope<List<AccountRecordDto>>>

    @POST("organizations/{orgId}/ledger/accounts")
    suspend fun createAccount(
        @Path("orgId") organizationId: String,
        @Body request: CreateAccountRequestDto
    ): Response<DataEnvelope<AccountRecordDto>>

    @PATCH("organizations/{orgId}/ledger/accounts/{accountId}")
    suspend fun updateAccount(
        @Path("orgId") organizationId: String,
        @Path("accountId") accountId: String,
        @Body request: UpdateAccountRequestDto
    ): Response<DataEnvelope<AccountRecordDto>>

    @GET("organizations/{orgId}/ledger/accounts/{accountId}/balance")
    suspend fun getAccountBalance(
        @Path("orgId") organizationId: String,
        @Path("accountId") accountId: String
    ): Response<DataEnvelope<AccountBalanceDto>>

    @GET("organizations/{orgId}/ledger/accounts/{accountId}/ledger")
    suspend fun getAccountLedger(
        @Path("orgId") organizationId: String,
        @Path("accountId") accountId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null,
        @Query("branchId") branchId: String? = null
    ): Response<DataEnvelope<AccountLedgerDto>>

    @POST("organizations/{orgId}/journal-entries")
    suspend fun createJournalEntry(
        @Path("orgId") organizationId: String,
        @Body request: CreateJournalEntryRequestDto
    ): Response<DataEnvelope<JournalEntryRefDto>>

    @POST("organizations/{orgId}/journal-entries/{entryId}/reverse")
    suspend fun reverseJournalEntry(
        @Path("orgId") organizationId: String,
        @Path("entryId") entryId: String,
        @Body request: ReasonRequestDto
    ): Response<DataEnvelope<JournalEntryRefDto>>

    // ─── Reports ─────────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/reports/profit-loss")
    suspend fun getProfitLoss(
        @Path("orgId") organizationId: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
        @Query("branchId") branchId: String? = null
    ): Response<DataEnvelope<ProfitLossDto>>

    @GET("organizations/{orgId}/reports/purchases")
    suspend fun getPurchasesReport(
        @Path("orgId") organizationId: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
        @Query("branchId") branchId: String? = null
    ): Response<DataEnvelope<PurchasesReportDto>>

    @GET("organizations/{orgId}/reports/expenses")
    suspend fun getExpensesReport(
        @Path("orgId") organizationId: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
        @Query("branchId") branchId: String? = null
    ): Response<DataEnvelope<ExpensesReportDto>>

    @GET("organizations/{orgId}/reports/inventory")
    suspend fun getInventoryReport(
        @Path("orgId") organizationId: String,
        @Query("branchId") branchId: String? = null
    ): Response<DataEnvelope<InventoryReportDto>>

    @GET("organizations/{orgId}/reports/outstanding")
    suspend fun getOutstandingReport(
        @Path("orgId") organizationId: String,
        @Query("branchId") branchId: String? = null
    ): Response<DataEnvelope<OutstandingReportDto>>

    @GET("organizations/{orgId}/reports/product-profitability")
    suspend fun getProductProfitability(
        @Path("orgId") organizationId: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
        @Query("branchId") branchId: String? = null
    ): Response<DataEnvelope<ProductProfitabilityDto>>

    // ─── Billing ─────────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/subscription/usage")
    suspend fun getUsage(@Path("orgId") organizationId: String): Response<DataEnvelope<com.bebshaos.app.data.remote.dto.UsageSummaryDto>>

    @GET("plans")
    suspend fun getPlans(): Response<DataEnvelope<List<PlanRecordDto>>>

    @GET("organizations/{orgId}/subscription")
    suspend fun getSubscription(@Path("orgId") organizationId: String): Response<DataEnvelope<SubscriptionHolderDto>>

    @GET("organizations/{orgId}/subscription/invoices")
    suspend fun getBillingInvoices(@Path("orgId") organizationId: String): Response<DataEnvelope<List<BillingInvoiceDto>>>

    @POST("organizations/{orgId}/subscription/checkout")
    suspend fun createSubscriptionCheckout(
        @Path("orgId") organizationId: String,
        @Body request: SubscriptionCheckoutRequestDto
    ): Response<DataEnvelope<CheckoutSessionDto>>

    @POST("organizations/{orgId}/subscription/invoices/{invoiceId}/checkout")
    suspend fun createInvoiceCheckout(
        @Path("orgId") organizationId: String,
        @Path("invoiceId") invoiceId: String,
        @Body request: InvoiceCheckoutRequestDto
    ): Response<DataEnvelope<CheckoutSessionDto>>

    @POST("organizations/{orgId}/subscription/change-plan")
    suspend fun submitManualPlanPayment(
        @Path("orgId") organizationId: String,
        @Body request: ManualChangePlanRequestDto
    ): Response<DataEnvelope<JsonElement>>

    @POST("organizations/{orgId}/subscription/invoices/{invoiceId}/pay")
    suspend fun submitManualInvoicePayment(
        @Path("orgId") organizationId: String,
        @Path("invoiceId") invoiceId: String,
        @Body request: ManualInvoicePaymentRequestDto
    ): Response<DataEnvelope<JsonElement>>

    @POST("organizations/{orgId}/subscription/cancel")
    suspend fun cancelSubscription(
        @Path("orgId") organizationId: String,
        @Body request: CancelSubscriptionRequestDto
    ): Response<DataEnvelope<JsonElement>>

    @POST("organizations/{orgId}/subscription/reactivate")
    suspend fun reactivateSubscription(
        @Path("orgId") organizationId: String,
        @Body body: Map<String, String> = emptyMap()
    ): Response<DataEnvelope<JsonElement>>

    // ─── Organization & team ─────────────────────────────────────────────────
    @GET("organizations/{orgId}")
    suspend fun getOrganization(@Path("orgId") organizationId: String): Response<DataEnvelope<OrganizationRecordDto>>

    @PATCH("organizations/{orgId}")
    suspend fun updateOrganization(
        @Path("orgId") organizationId: String,
        @Body request: UpdateOrganizationRequestDto
    ): Response<DataEnvelope<OrganizationRecordDto>>

    @GET("organizations/{orgId}/roles")
    suspend fun getRoles(@Path("orgId") organizationId: String): Response<DataEnvelope<List<RoleRecordDto>>>

    @POST("organizations/{orgId}/members")
    suspend fun addMember(
        @Path("orgId") organizationId: String,
        @Body request: AddMemberRequestDto
    ): Response<DataEnvelope<JsonElement>>
}
