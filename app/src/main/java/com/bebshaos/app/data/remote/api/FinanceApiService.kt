package com.bebshaos.app.data.remote.api

import com.bebshaos.app.data.remote.dto.CreateExpenseRequestDto
import com.bebshaos.app.data.remote.dto.CreatePaymentRequestDto
import com.bebshaos.app.data.remote.dto.CreatePurchaseRequestDto
import com.bebshaos.app.data.remote.dto.CreateSupplierRequestDto
import com.bebshaos.app.data.remote.dto.CustomerKhataResponseDto
import com.bebshaos.app.data.remote.dto.DashboardReportEnvelope
import com.bebshaos.app.data.remote.dto.ExpenseCategoryDto
import com.bebshaos.app.data.remote.dto.ExpenseDto
import com.bebshaos.app.data.remote.dto.ExpensesEnvelopeDto
import com.bebshaos.app.data.remote.dto.JournalEntriesPageDto
import com.bebshaos.app.data.remote.dto.LedgerAccountDto
import com.bebshaos.app.data.remote.dto.MemberDto
import com.bebshaos.app.data.remote.dto.MembersResponseDto
import com.bebshaos.app.data.remote.dto.PaymentDto
import com.bebshaos.app.data.remote.dto.PaymentsPageDto
import com.bebshaos.app.data.remote.dto.PurchaseDto
import com.bebshaos.app.data.remote.dto.PurchasesPageDto
import com.bebshaos.app.data.remote.dto.SubscriptionUsageDto
import com.bebshaos.app.data.remote.dto.SupplierDto
import com.bebshaos.app.data.remote.dto.SuppliersPageDto
import com.bebshaos.app.data.remote.dto.TrialBalanceEnvelope
import com.bebshaos.app.data.remote.dto.TrialBalanceResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface FinanceApiService {

    // ─── Customer Khata ──────────────────────────────────────────────────────
    @GET("organizations/{orgId}/customers/{customerId}/khata")
    suspend fun getCustomerKhata(
        @Path("orgId") organizationId: String,
        @Path("customerId") customerId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null
    ): Response<CustomerKhataResponseDto>

    // ─── Payments ────────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/payments")
    suspend fun getPayments(
        @Path("orgId") organizationId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("customerId") customerId: String? = null,
        @Query("supplierId") supplierId: String? = null,
        @Query("direction") direction: String? = null,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null
    ): Response<PaymentsPageDto>

    @POST("organizations/{orgId}/payments")
    suspend fun createPayment(
        @Path("orgId") organizationId: String,
        @Body request: CreatePaymentRequestDto
    ): Response<PaymentDto>

    // ─── Suppliers ───────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/suppliers")
    suspend fun getSuppliers(
        @Path("orgId") organizationId: String,
        @Query("search") search: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50
    ): Response<SuppliersPageDto>

    @POST("organizations/{orgId}/suppliers")
    suspend fun createSupplier(
        @Path("orgId") organizationId: String,
        @Body request: CreateSupplierRequestDto
    ): Response<SupplierDto>

    // ─── Purchases ───────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/purchases")
    suspend fun getPurchases(
        @Path("orgId") organizationId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("supplierId") supplierId: String? = null,
        @Query("branchId") branchId: String? = null,
        @Query("status") status: String? = null,
        @Query("search") search: String? = null
    ): Response<PurchasesPageDto>

    @POST("organizations/{orgId}/purchases")
    suspend fun createPurchase(
        @Path("orgId") organizationId: String,
        @Body request: CreatePurchaseRequestDto
    ): Response<PurchaseDto>

    // ─── Expenses ────────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/expenses/categories")
    suspend fun getExpenseCategories(
        @Path("orgId") organizationId: String
    ): Response<List<ExpenseCategoryDto>>

    @GET("organizations/{orgId}/expenses")
    suspend fun getExpenses(
        @Path("orgId") organizationId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("categoryId") categoryId: String? = null,
        @Query("branchId") branchId: String? = null,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null
    ): Response<ExpensesEnvelopeDto>

    @POST("organizations/{orgId}/expenses")
    suspend fun createExpense(
        @Path("orgId") organizationId: String,
        @Body request: CreateExpenseRequestDto
    ): Response<ExpenseDto>

    // ─── Ledger Accounts ─────────────────────────────────────────────────────
    @GET("organizations/{orgId}/ledger/accounts")
    suspend fun getLedgerAccounts(
        @Path("orgId") organizationId: String
    ): Response<List<LedgerAccountDto>>

    // ─── Trial Balance ───────────────────────────────────────────────────────
    @GET("organizations/{orgId}/ledger/trial-balance")
    suspend fun getTrialBalance(
        @Path("orgId") organizationId: String,
        @Query("asOfDate") asOfDate: String? = null,
        @Query("branchId") branchId: String? = null
    ): Response<TrialBalanceEnvelope>

    // ─── Dashboard & Reports ─────────────────────────────────────────────────
    @GET("organizations/{orgId}/reports/dashboard")
    suspend fun getDashboardReport(
        @Path("orgId") organizationId: String,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
        @Query("branchId") branchId: String? = null
    ): Response<DashboardReportEnvelope>

    // ─── Journal Entries ─────────────────────────────────────────────────────
    @GET("organizations/{orgId}/journal-entries")
    suspend fun getJournalEntries(
        @Path("orgId") organizationId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): Response<JournalEntriesPageDto>

    // ─── Subscriptions & Usage ───────────────────────────────────────────────
    @GET("organizations/{orgId}/subscription/usage")
    suspend fun getSubscriptionUsage(
        @Path("orgId") organizationId: String
    ): Response<SubscriptionUsageDto>

    // ─── Team Members ────────────────────────────────────────────────────────
    @GET("organizations/{orgId}/members")
    suspend fun getMembers(
        @Path("orgId") organizationId: String
    ): Response<MembersResponseDto>
}
