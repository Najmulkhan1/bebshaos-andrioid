package com.bebshaos.app.data.repository

import com.bebshaos.app.data.remote.api.FinanceApiService
import com.bebshaos.app.data.remote.dto.CustomerKhataResponseDto
import com.bebshaos.app.data.remote.dto.DashboardReportEnvelope
import com.bebshaos.app.data.remote.dto.DashboardReportResponseDto
import com.bebshaos.app.data.remote.dto.ExpenseCategoryDto
import com.bebshaos.app.data.remote.dto.ExpenseDto
import com.bebshaos.app.data.remote.dto.ExpensesEnvelopeDto
import com.bebshaos.app.data.remote.dto.KhataCustomerInfoDto
import com.bebshaos.app.data.remote.dto.KhataTransactionDto
import com.bebshaos.app.data.remote.dto.LedgerAccountDto
import com.bebshaos.app.data.remote.dto.PaymentDto
import com.bebshaos.app.data.remote.dto.PaymentPartyInfoDto
import com.bebshaos.app.data.remote.dto.PaymentsPageDto
import com.bebshaos.app.data.remote.dto.PurchaseDto
import com.bebshaos.app.data.remote.dto.PurchasesPageDto
import com.bebshaos.app.data.remote.dto.SupplierDto
import com.bebshaos.app.data.remote.dto.SuppliersPageDto
import com.bebshaos.app.data.remote.dto.TrialBalanceEnvelope
import com.bebshaos.app.data.remote.dto.TrialBalanceResponseDto
import com.bebshaos.app.data.remote.dto.TrialBalanceRowDto
import com.bebshaos.app.domain.model.PurchaseItemLine
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.math.BigDecimal

class FinanceRepositoryTest {

    private val financeApiService: FinanceApiService = mockk()
    private lateinit var repository: FinanceRepositoryImpl

    @Before
    fun setUp() {
        repository = FinanceRepositoryImpl(financeApiService)
    }

    @Test
    fun `getCustomerKhata returns authoritative customer ledger and balances`() = runTest {
        val dto = CustomerKhataResponseDto(
            customer = KhataCustomerInfoDto("c-1", "Hasan Ali", "CUST-001"),
            openingBalance = "500.0000",
            outstanding = "1500.0000",
            total = 1,
            transactions = listOf(
                KhataTransactionDto(
                    id = "line-1",
                    date = "2026-10-11T10:00:00.000Z",
                    entryNumber = "JE-00001",
                    description = "Sale SAL-00001",
                    sourceType = "SALE",
                    sourceId = "s-1",
                    account = "Accounts Receivable",
                    debit = "1000.0000",
                    credit = "0.0000",
                    runningBalance = "1500.0000"
                )
            )
        )

        coEvery {
            financeApiService.getCustomerKhata("org-1", "c-1", any(), any(), any(), any())
        } returns Response.success(dto)

        val result = repository.getCustomerKhata("org-1", "c-1")
        assertTrue(result.isSuccess)

        val khata = result.getOrNull()!!
        assertEquals("c-1", khata.customerId)
        assertEquals("Hasan Ali", khata.customerName)
        assertEquals(BigDecimal("1500.00"), khata.outstanding)
        assertEquals(BigDecimal("500.00"), khata.openingBalance)
        assertEquals(1, khata.transactions.size)
        assertEquals(BigDecimal("1000.00"), khata.transactions[0].debit)
        assertEquals(BigDecimal("1500.00"), khata.transactions[0].runningBalance)
    }

    @Test
    fun `collectCustomerPayment successfully creates payment with idempotencyKey`() = runTest {
        val paymentDto = PaymentDto(
            id = "pay-1",
            paymentNumber = "PAY-000001",
            organizationId = "org-1",
            branchId = "b-1",
            direction = "RECEIVED",
            customerId = "c-1",
            amount = 500.0,
            method = "CASH",
            status = "COMPLETED",
            reference = "TRX-101",
            note = "Due collection",
            customer = PaymentPartyInfoDto("c-1", "Hasan Ali", "01700000000")
        )

        coEvery {
            financeApiService.createPayment("org-1", any())
        } returns Response.success(paymentDto)

        val result = repository.collectCustomerPayment(
            organizationId = "org-1",
            branchId = "b-1",
            customerId = "c-1",
            amount = BigDecimal("500.00"),
            method = "CASH",
            reference = "TRX-101",
            note = "Due collection",
            saleId = null,
            idempotencyKey = "key-abc-123"
        )

        assertTrue(result.isSuccess)
        val payment = result.getOrNull()!!
        assertEquals("pay-1", payment.id)
        assertEquals("PAY-000001", payment.paymentNumber)
        assertEquals(BigDecimal("500.00"), payment.amount)
        assertEquals("CASH", payment.method)
        assertEquals("COMPLETED", payment.status)
    }

    @Test
    fun `createPurchase sends line items and precise decimals`() = runTest {
        val purchaseDto = PurchaseDto(
            id = "pur-1",
            purchaseNumber = "PUR-000001",
            organizationId = "org-1",
            branchId = "b-1",
            supplierId = "sup-1",
            status = "COMPLETED",
            subtotal = 1000.0,
            discount = 50.0,
            tax = 0.0,
            total = 950.0,
            freight = 0.0
        )

        coEvery {
            financeApiService.createPurchase("org-1", any())
        } returns Response.success(
            kotlinx.serialization.json.Json.parseToJsonElement(
                """{"success":true,"data":${kotlinx.serialization.json.Json.encodeToString(PurchaseDto.serializer(), purchaseDto)},"meta":null}"""
            )
        )

        val items = listOf(
            PurchaseItemLine(
                productId = "prod-1",
                productName = "Product 1",
                quantity = BigDecimal("10.00"),
                unitCost = BigDecimal("100.00")
            )
        )

        val result = repository.createPurchase(
            organizationId = "org-1",
            branchId = "b-1",
            supplierId = "sup-1",
            items = items,
            discount = BigDecimal("50.00"),
            tax = BigDecimal.ZERO,
            freight = BigDecimal.ZERO,
            note = null,
            idempotencyKey = "key-purchase-123"
        )

        assertTrue(result.isSuccess)
        val purchase = result.getOrNull()!!
        assertEquals("PUR-000001", purchase.purchaseNumber)
        assertEquals(BigDecimal("950.00"), purchase.total)
    }

    @Test
    fun `getTrialBalance parses debit and credit totals and balance flag`() = runTest {
        val tbDto = TrialBalanceResponseDto(
            asOfDate = "2026-10-11T23:59:59.999Z",
            branchId = null,
            totalDebit = "50000.0000",
            totalCredit = "50000.0000",
            totalDebitBalance = "25000.0000",
            totalCreditBalance = "25000.0000",
            isBalanced = true,
            discrepancy = "0.0000",
            rows = listOf(
                TrialBalanceRowDto(
                    accountId = "acc-1",
                    accountCode = "1000",
                    accountName = "Cash in Hand",
                    accountType = "ASSET",
                    accountCategory = "CASH",
                    isActive = true,
                    totalDebit = "10000.0000",
                    totalCredit = "0.0000",
                    debitBalance = "10000.0000",
                    creditBalance = "0.0000"
                )
            )
        )

        coEvery {
            financeApiService.getTrialBalance("org-1", any(), any())
        } returns Response.success(TrialBalanceEnvelope(success = true, data = tbDto))

        val result = repository.getTrialBalance("org-1")
        assertTrue(result.isSuccess)
        val report = result.getOrNull()!!
        assertTrue(report.isBalanced)
        assertEquals(BigDecimal("25000.00"), report.totalDebitBalance)
        assertEquals(BigDecimal("25000.00"), report.totalCreditBalance)
        assertEquals(BigDecimal("0.00"), report.discrepancy)
        assertEquals(1, report.rows.size)
        assertEquals("1000", report.rows[0].accountCode)
        assertEquals(BigDecimal("10000.00"), report.rows[0].debitBalance)
    }

    @Test
    fun `getDashboardReport returns business KPIs`() = runTest {
        val envelope = DashboardReportEnvelope(
            success = true,
            data = DashboardReportResponseDto(
                totalSales = 150000.00,
                totalCollections = 120000.00,
                totalReceivables = 30000.00,
                estimatedInventoryValue = 50000.00
            )
        )

        coEvery {
            financeApiService.getDashboardReport("org-1", any(), any(), any())
        } returns Response.success(envelope)

        val result = repository.getDashboardReport("org-1")
        assertTrue(result.isSuccess)
        val summary = result.getOrNull()!!
        assertEquals(BigDecimal("150000.00"), summary.totalSales)
        assertEquals(BigDecimal("120000.00"), summary.totalCollections)
        assertEquals(BigDecimal("30000.00"), summary.totalReceivables)
        assertEquals(BigDecimal("50000.00"), summary.estimatedInventoryValue)
    }

    @Test
    fun `API errors return structured error messages`() = runTest {
        val errorJson = "{\"success\":false,\"message\":\"Customer not found\"}"
        val errorBody = errorJson.toResponseBody("application/json".toMediaType())

        coEvery {
            financeApiService.getCustomerKhata("org-1", "c-missing", any(), any(), any(), any())
        } returns Response.error(404, errorBody)

        val result = repository.getCustomerKhata("org-1", "c-missing")
        assertTrue(result.isFailure)
        assertEquals("Customer not found", result.exceptionOrNull()?.message)
    }

    @Test
    fun `getExpenses returns mapped list of expenses from envelope`() = runTest {
        val envelope = ExpensesEnvelopeDto(
            success = true,
            data = com.bebshaos.app.data.remote.dto.ExpensesDataDto(
                total = 1,
                page = 1,
                limit = 20,
                expenses = listOf(
                    ExpenseDto(
                        id = "exp-1",
                        expenseNumber = "EXP-0001",
                        organizationId = "org-1",
                        branchId = "b-1",
                        categoryId = "cat-1",
                        amount = "1500.00",
                        paymentMethod = "CASH",
                        status = "COMPLETED",
                        reference = "REF-001",
                        note = "Office snacks",
                        expenseDate = "2026-10-16T12:00:00Z",
                        category = ExpenseCategoryDto(
                            id = "cat-1",
                            organizationId = "org-1",
                            name = "Office Supplies",
                            code = "OFF-SUP",
                            description = null,
                            accountId = "acc-1",
                            isActive = true
                        )
                    )
                )
            )
        )

        coEvery {
            financeApiService.getExpenses("org-1", any(), any(), any(), any(), any(), any())
        } returns Response.success(envelope)

        val result = repository.getExpenses("org-1")
        assertTrue(result.isSuccess)
        val list = result.getOrNull()!!
        assertEquals(1, list.size)
        assertEquals("EXP-0001", list[0].expenseNumber)
        assertEquals("Office Supplies", list[0].categoryName)
        assertEquals(BigDecimal("1500.00"), list[0].amount)
        assertEquals("CASH", list[0].paymentMethod)
    }
}
