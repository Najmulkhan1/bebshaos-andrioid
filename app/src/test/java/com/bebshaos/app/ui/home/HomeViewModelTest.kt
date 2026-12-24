package com.bebshaos.app.ui.home

import com.bebshaos.app.domain.model.ProfitLossReport
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.model.AuthSession
import com.bebshaos.app.domain.model.DashboardSummary
import com.bebshaos.app.domain.model.ExpenseRecord
import com.bebshaos.app.domain.model.Organization
import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.domain.model.SaleRecordItem
import com.bebshaos.app.domain.model.UserProfile
import com.bebshaos.app.domain.repository.AuthRepository
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.SalesRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val authRepository: AuthRepository = mockk(relaxed = true)
    private val salesRepository: SalesRepository = mockk(relaxed = true)
    private val financeRepository: FinanceRepository = mockk(relaxed = true)
    private val operationsRepository: OperationsRepository = mockk(relaxed = true)

    private fun books(netProfit: String) = ProfitLossReport(
        BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal(netProfit), emptyList(), emptyList()
    )

    private val sessionStateFlow = MutableStateFlow<AuthSession?>(null)
    private val activeOrgFlow = MutableStateFlow<Organization?>(null)

    private val sampleOrg = Organization(
        id = "org-1",
        name = "BebshaOS HQ",
        slug = "bebshaos-hq",
        status = "ACTIVE",
        roleName = "OWNER"
    )

    private val sampleUser = UserProfile(
        id = "user-1",
        name = "Super Admin",
        email = "admin@bebshaos.com",
        status = "ACTIVE"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { authRepository.sessionState } returns sessionStateFlow
        every { authRepository.activeOrganizationState } returns activeOrgFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state defaults to zero and empty lists without hardcoded fake data`() = runTest {
        val viewModel = HomeViewModel(authRepository, salesRepository, financeRepository)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("৳ 0", state.todaySales)
        assertEquals("৳ 0", state.todayExpense)
        assertEquals("৳ 0", state.totalProfit)
        assertEquals("৳ 0", state.outstandingDues)
        assertTrue(state.recentSales.isEmpty())
        assertTrue(state.todayActivities.isEmpty())
    }

    @Test
    fun `loadLiveDashboard updates state with real numbers from reports and repositories`() = runTest {
        val summary = DashboardSummary(
            totalSales = BigDecimal("45000"),
            totalCollections = BigDecimal("40000"),
            totalReceivables = BigDecimal("5000"),
            estimatedInventoryValue = BigDecimal("120000"),
            totalExpenses = BigDecimal("15000"),
            totalProfit = BigDecimal("30000")
        )

        val saleRecord = SaleRecord(
            id = "sale-1",
            organizationId = "org-1",
            branchId = "branch-1",
            branchName = "Main Branch",
            customerId = "cust-1",
            customerName = "Mr. Rahim",
            customerPhone = "01700000000",
            saleNumber = "INV-001",
            invoiceNumber = "INV-001",
            status = "COMPLETED",
            completedAt = "2026-10-22T09:30:00.000Z",
            subtotal = BigDecimal("45000"),
            discountAmount = BigDecimal.ZERO,
            taxAmount = BigDecimal.ZERO,
            totalAmount = BigDecimal("45000"),
            paidAmount = BigDecimal("40000"),
            dueAmount = BigDecimal("5000"),
            note = null,
            items = listOf(
                SaleRecordItem(
                    productId = "prod-1",
                    productName = "Rice 50kg",
                    sku = "RICE-50",
                    quantity = 1.0,
                    unitPrice = BigDecimal("45000"),
                    lineTotal = BigDecimal("45000"),
                    unit = "bag"
                )
            )
        )

        val expenseRecord = ExpenseRecord(
            id = "exp-1",
            expenseNumber = "EXP-001",
            categoryName = "Utilities",
            amount = BigDecimal("15000"),
            paymentMethod = "CASH",
            status = "COMPLETED",
            reference = null,
            note = null,
            expenseDate = "2026-10-22T08:00:00.000Z"
        )

        coEvery { financeRepository.getDashboardReport("org-1", any(), any(), any()) } returns Result.success(summary)
        coEvery { salesRepository.getSales("org-1", any(), any(), any(), any(), any(), any()) } returns Result.success(listOf(saleRecord))
        coEvery { financeRepository.getExpenses("org-1", any(), any(), any(), any(), any(), any()) } returns Result.success(listOf(expenseRecord))

        coEvery { operationsRepository.getProfitLoss("org-1", any()) } returns Result.success(books("6200"))

        val viewModel = HomeViewModel(authRepository, salesRepository, financeRepository, operationsRepository)
        activeOrgFlow.value = sampleOrg
        sessionStateFlow.value = AuthSession(
            accessToken = "token",
            refreshToken = "refresh",
            sessionId = "sess-1",
            user = sampleUser,
            activeOrganizationId = "org-1"
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("৳ 45,000", state.todaySales)
        assertEquals("৳ 15,000", state.todayExpense)
        // From the books, not the dashboard figure that forgets what the goods cost
        assertEquals("৳ 6,200", state.totalProfit)
        assertEquals("৳ 5,000", state.outstandingDues)
        assertEquals(1, state.recentSales.size)
        assertEquals("Mr. Rahim", state.recentSales[0].title)
        assertEquals("1 পণ্য", state.recentSales[0].itemsCountText)
        assertEquals("৳ 45,000", state.recentSales[0].amountText)
        assertEquals(2, state.todayActivities.size)
    }

    private fun summary(sales: String) = DashboardSummary(
        BigDecimal(sales), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal("100"), BigDecimal(sales)
    )

    @Test
    fun `trend compares with the period before, and a loss is shown as a loss`() = runTest {
        val start = java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()
        coEvery { financeRepository.getDashboardReport("org-1", any(), any(), any()) } answers {
            Result.success(summary(if (java.time.Instant.parse(secondArg<String>()) >= start) "1200" else "1000"))
        }
        coEvery { operationsRepository.getProfitLoss("org-1", any()) } returns Result.success(books("-350"))
        coEvery { salesRepository.getSales(any(), any(), any(), any(), any(), any(), any()) } returns Result.success(emptyList())
        coEvery { financeRepository.getExpenses(any(), any(), any(), any(), any(), any(), any()) } returns Result.success(emptyList())

        val viewModel = HomeViewModel(authRepository, salesRepository, financeRepository, operationsRepository)
        activeOrgFlow.value = sampleOrg
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("+20%", state.salesTrend)
        assertEquals("−৳ 350", state.totalProfit)
        assertTrue(state.isLoss)
    }

    @Test
    fun `figures the server did not give are left blank, not guessed`() = runTest {
        coEvery { financeRepository.getDashboardReport(any(), any(), any(), any()) } returns Result.failure(Exception("offline"))
        coEvery { operationsRepository.getProfitLoss(any(), any()) } returns Result.failure(Exception("offline"))
        coEvery { salesRepository.getSales(any(), any(), any(), any(), any(), any(), any()) } returns Result.success(emptyList())
        coEvery { financeRepository.getExpenses(any(), any(), any(), any(), any(), any(), any()) } returns Result.failure(Exception("offline"))

        val viewModel = HomeViewModel(authRepository, salesRepository, financeRepository, operationsRepository)
        activeOrgFlow.value = sampleOrg
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("—", state.todaySales)
        assertEquals("—", state.totalProfit)
        assertEquals("", state.salesTrend)
        assertFalse(state.isLoss)
    }

    @Test
    fun `setDateFilter triggers loadLiveDashboard with date range and updates filter state`() = runTest {
        coEvery { financeRepository.getDashboardReport(any(), any(), any(), any()) } returns Result.success(
            DashboardSummary(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO)
        )
        coEvery { salesRepository.getSales(any(), any(), any(), any(), any(), any(), any()) } returns Result.success(emptyList())
        coEvery { financeRepository.getExpenses(any(), any(), any(), any(), any(), any(), any()) } returns Result.success(emptyList())

        val viewModel = HomeViewModel(authRepository, salesRepository, financeRepository)
        activeOrgFlow.value = sampleOrg
        advanceUntilIdle()

        viewModel.setDateFilter("গতকাল")
        advanceUntilIdle()

        assertEquals("গতকাল", viewModel.uiState.value.selectedDateFilter)
        coVerify(atLeast = 2) { financeRepository.getDashboardReport("org-1", any(), any(), any()) }
    }

    @Test
    fun `deleteAccount success logs the user out`() = runTest {
        coEvery { authRepository.deleteAccount("pw") } returns Result.success(Unit)
        val viewModel = HomeViewModel(authRepository, salesRepository, financeRepository)
        advanceUntilIdle()

        viewModel.deleteAccount("pw")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isLoggedOut)
        assertFalse(viewModel.uiState.value.isDeletingAccount)
        coVerify { authRepository.deleteAccount("pw") }
    }

    @Test
    fun `deleteAccount failure shows error and keeps user signed in`() = runTest {
        coEvery { authRepository.deleteAccount(any()) } returns Result.failure(Exception("Incorrect password."))
        sessionStateFlow.value = AuthSession(accessToken = "token", refreshToken = "refresh", sessionId = "sess-1", user = sampleUser)
        val viewModel = HomeViewModel(authRepository, salesRepository, financeRepository)
        advanceUntilIdle()

        viewModel.deleteAccount("wrong")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoggedOut)
        assertEquals("Incorrect password.", viewModel.uiState.value.deleteAccountError)
    }
}
