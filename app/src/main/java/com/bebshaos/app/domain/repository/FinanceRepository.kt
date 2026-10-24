package com.bebshaos.app.domain.repository

import com.bebshaos.app.domain.model.CustomerKhata
import com.bebshaos.app.domain.model.DashboardSummary
import com.bebshaos.app.domain.model.ExpenseCategory
import com.bebshaos.app.domain.model.ExpenseRecord
import com.bebshaos.app.domain.model.JournalEntry
import com.bebshaos.app.domain.model.LedgerAccount
import com.bebshaos.app.domain.model.Member
import com.bebshaos.app.domain.model.PaymentRecord
import com.bebshaos.app.domain.model.PurchaseItemLine
import com.bebshaos.app.domain.model.PurchaseRecord
import com.bebshaos.app.domain.model.SubscriptionUsage
import com.bebshaos.app.domain.model.Supplier
import com.bebshaos.app.domain.model.TrialBalanceReport
import java.math.BigDecimal

interface FinanceRepository {

    suspend fun getCustomerKhata(
        organizationId: String,
        customerId: String,
        page: Int = 1,
        limit: Int = 50,
        dateFrom: String? = null,
        dateTo: String? = null
    ): Result<CustomerKhata>

    suspend fun collectCustomerPayment(
        organizationId: String,
        branchId: String,
        customerId: String,
        amount: BigDecimal,
        method: String,
        reference: String?,
        note: String?,
        saleId: String?,
        idempotencyKey: String,
        allocations: List<Pair<String, BigDecimal>> = emptyList()
    ): Result<PaymentRecord>

    suspend fun getCustomerPayments(
        organizationId: String,
        customerId: String,
        page: Int = 1,
        limit: Int = 50
    ): Result<List<PaymentRecord>>

    suspend fun getSuppliers(
        organizationId: String,
        search: String? = null
    ): Result<List<Supplier>>

    suspend fun createSupplier(
        organizationId: String,
        name: String,
        phone: String?,
        email: String?,
        contactPerson: String?,
        address: String?,
        openingBalance: BigDecimal,
        notes: String?
    ): Result<Supplier>

    suspend fun getPurchases(
        organizationId: String,
        supplierId: String? = null,
        branchId: String? = null,
        status: String? = null,
        search: String? = null,
        page: Int = 1,
        limit: Int = 20
    ): Result<List<PurchaseRecord>>

    suspend fun createPurchase(
        organizationId: String,
        branchId: String,
        supplierId: String?,
        items: List<PurchaseItemLine>,
        discount: BigDecimal = BigDecimal.ZERO,
        tax: BigDecimal = BigDecimal.ZERO,
        freight: BigDecimal = BigDecimal.ZERO,
        note: String?,
        idempotencyKey: String
    ): Result<PurchaseRecord>

    suspend fun getExpenseCategories(
        organizationId: String
    ): Result<List<ExpenseCategory>>

    suspend fun getExpenses(
        organizationId: String,
        categoryId: String? = null,
        branchId: String? = null,
        dateFrom: String? = null,
        dateTo: String? = null,
        page: Int = 1,
        limit: Int = 20
    ): Result<List<ExpenseRecord>>

    suspend fun createExpense(
        organizationId: String,
        branchId: String,
        categoryId: String,
        amount: BigDecimal,
        paymentMethod: String,
        paymentAccountId: String,
        reference: String?,
        note: String?,
        expenseDate: String?,
        idempotencyKey: String
    ): Result<ExpenseRecord>

    suspend fun getLedgerAccounts(
        organizationId: String
    ): Result<List<LedgerAccount>>

    suspend fun getTrialBalance(
        organizationId: String,
        asOfDate: String? = null,
        branchId: String? = null
    ): Result<TrialBalanceReport>

    suspend fun getDashboardReport(
        organizationId: String,
        startDate: String? = null,
        endDate: String? = null,
        branchId: String? = null
    ): Result<DashboardSummary>

    suspend fun getJournalEntries(
        organizationId: String,
        page: Int = 1,
        limit: Int = 20
    ): Result<List<JournalEntry>>

    suspend fun getSubscriptionUsage(
        organizationId: String
    ): Result<SubscriptionUsage>

    suspend fun getMembers(
        organizationId: String
    ): Result<List<Member>>
}
