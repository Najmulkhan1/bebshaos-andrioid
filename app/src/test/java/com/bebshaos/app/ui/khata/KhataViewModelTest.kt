package com.bebshaos.app.ui.khata

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.AppPaymentMethod
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.CustomerKhata
import com.bebshaos.app.domain.model.KhataTransaction
import com.bebshaos.app.domain.model.PaymentRecord
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.SalesRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class KhataViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val financeRepository: FinanceRepository = mockk(relaxed = true)
    private val salesRepository: SalesRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    private val sampleBranch = Branch(
        id = "branch-1",
        organizationId = "org-1",
        name = "Main Branch",
        code = "MB",
        isDefault = true
    )

    private val sampleKhata = CustomerKhata(
        customerId = "c-1",
        customerName = "Hasan Ali",
        customerCode = "CUST-001",
        openingBalance = BigDecimal("500.00"),
        outstanding = BigDecimal("1500.00"),
        total = 1,
        transactions = listOf(
            KhataTransaction(
                id = "tx-1",
                date = "2026-10-11T10:00:00Z",
                entryNumber = "JE-1",
                description = "Sale",
                sourceType = "SALE",
                sourceId = "s-1",
                account = "Accounts Receivable",
                debit = BigDecimal("1000.00"),
                credit = BigDecimal.ZERO,
                runningBalance = BigDecimal("1500.00")
            )
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        coEvery { salesRepository.getBranches("org-1") } returns Result.success(listOf(sampleBranch))
        coEvery { salesRepository.getSales(organizationId = "org-1", customerId = "c-1", limit = any()) } returns Result.success(
            listOf(
                com.bebshaos.app.domain.model.SaleRecord(
                    id = "sale-1",
                    organizationId = "org-1",
                    branchId = "branch-1",
                    branchName = "Main Branch",
                    customerId = "c-1",
                    customerName = "Hasan Ali",
                    customerPhone = null,
                    saleNumber = "SALE-000001",
                    invoiceNumber = null,
                    status = "COMPLETED",
                    completedAt = null,
                    subtotal = BigDecimal("1000.00"),
                    discountAmount = BigDecimal.ZERO,
                    taxAmount = BigDecimal.ZERO,
                    totalAmount = BigDecimal("1000.00"),
                    paidAmount = BigDecimal("500.00"),
                    dueAmount = BigDecimal("500.00"),
                    note = null,
                    items = emptyList()
                )
            )
        )
        coEvery { financeRepository.getCustomerKhata("org-1", "c-1") } returns Result.success(sampleKhata)
        coEvery { financeRepository.getCustomerPayments("org-1", "c-1") } returns Result.success(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initialization loads customer khata and branches`() = runTest {
        val viewModel = KhataViewModel(
            customerId = "c-1",
            customerName = "Hasan Ali",
            financeRepository = financeRepository,
            salesRepository = salesRepository,
            secureStorage = secureStorage
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.khata)
        assertEquals(BigDecimal("1500.00"), state.khata?.outstanding)
        assertEquals("branch-1", state.selectedBranchId)
    }

    @Test
    fun `submitPayment validates positive amount`() = runTest {
        val viewModel = KhataViewModel(
            customerId = "c-1",
            customerName = "Hasan Ali",
            financeRepository = financeRepository,
            salesRepository = salesRepository,
            secureStorage = secureStorage
        )
        advanceUntilIdle()

        viewModel.showPaymentDialog()
        assertEquals("1500", viewModel.uiState.value.paymentAmount)
        viewModel.onPaymentAmountChanged("0")
        viewModel.submitPayment()

        advanceUntilIdle()
        assertEquals("Please enter a valid amount greater than 0.", viewModel.uiState.value.errorMessage)
        coVerify(exactly = 0) { financeRepository.collectCustomerPayment(any(), any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `submitPayment rejects amount greater than outstanding due`() = runTest {
        val viewModel = KhataViewModel(
            customerId = "c-1",
            customerName = "Hasan Ali",
            financeRepository = financeRepository,
            salesRepository = salesRepository,
            secureStorage = secureStorage
        )
        advanceUntilIdle()

        viewModel.showPaymentDialog()
        // Outstanding is 1500.00
        viewModel.onPaymentAmountChanged("2000.00")
        viewModel.submitPayment()

        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.errorMessage!!.contains("বেশি জমা দেওয়া যাবে না"))
        coVerify(exactly = 0) { financeRepository.collectCustomerPayment(any(), any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `submitPayment succeeds and generates unique idempotency key`() = runTest {
        val viewModel = KhataViewModel(
            customerId = "c-1",
            customerName = "Hasan Ali",
            financeRepository = financeRepository,
            salesRepository = salesRepository,
            secureStorage = secureStorage
        )
        advanceUntilIdle()

        val paymentRecord = PaymentRecord(
            id = "pay-1",
            paymentNumber = "PAY-000001",
            direction = "RECEIVED",
            customerId = "c-1",
            customerName = "Hasan Ali",
            supplierId = null,
            supplierName = null,
            amount = BigDecimal("500.00"),
            method = "CASH",
            status = "COMPLETED",
            reference = null,
            note = null,
            createdAt = "2026-10-11T12:00:00Z"
        )

        coEvery {
            financeRepository.collectCustomerPayment(
                organizationId = "org-1",
                branchId = "branch-1",
                customerId = "c-1",
                amount = BigDecimal("500.00"),
                method = "CASH",
                reference = null,
                note = null,
                saleId = null,
                idempotencyKey = any(),
                allocations = any()
            )
        } returns Result.success(paymentRecord)

        viewModel.showPaymentDialog()
        val initialKey = viewModel.uiState.value.activeIdempotencyKey
        viewModel.onPaymentAmountChanged("500.00")
        viewModel.submitPayment()

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isPaymentDialogVisible)
        assertNotNull(state.paymentSuccessMessage)
        assertTrue(state.paymentSuccessMessage!!.contains("PAY-000001"))
        // Check new idempotency key was rotated for next submission
        assertTrue(state.activeIdempotencyKey != initialKey)
    }

    @Test
    fun `submitPayment prevents double submission while in flight`() = runTest {
        val viewModel = KhataViewModel(
            customerId = "c-1",
            customerName = "Hasan Ali",
            financeRepository = financeRepository,
            salesRepository = salesRepository,
            secureStorage = secureStorage
        )
        advanceUntilIdle()

        coEvery {
            financeRepository.collectCustomerPayment(any(), any(), any(), any(), any(), any(), any(), any(), any(), any())
        } coAnswers {
            kotlinx.coroutines.delay(100)
            Result.success(mockk(relaxed = true))
        }

        viewModel.showPaymentDialog()
        viewModel.onPaymentAmountChanged("500.00")
        viewModel.submitPayment()

        // Second click while in progress
        viewModel.submitPayment()

        advanceUntilIdle()
        // Exactly one call should have been made
        coVerify(exactly = 1) { financeRepository.collectCustomerPayment(any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) }
    }
}
