package com.bebshaos.app.ui.report

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.ExpensesReport
import com.bebshaos.app.domain.model.ProfitLossReport
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.repository.ReportRange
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class FinancialReportsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repository: OperationsRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)
    private val today = LocalDate.of(2026, 11, 28)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        coEvery { repository.getProfitLoss(any(), any()) } returns Result.failure(Exception("not stubbed"))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `periods turn into iso date ranges`() {
        assertEquals(ReportRange("2026-11-01", "2026-11-28"), ReportPeriod.THIS_MONTH.toRange(today))
        assertEquals(ReportRange("2026-10-30", "2026-11-28"), ReportPeriod.LAST_30_DAYS.toRange(today))
        assertEquals(ReportRange("2026-01-01", "2026-11-28"), ReportPeriod.THIS_YEAR.toRange(today))
        assertEquals(ReportRange(), ReportPeriod.ALL_TIME.toRange(today))
    }

    @Test
    fun `opens on this month's profit and loss`() = runTest {
        val report = ProfitLossReport(
            BigDecimal("100"), BigDecimal("40"), BigDecimal.ZERO, BigDecimal("100"), BigDecimal.ZERO, BigDecimal("60"),
            emptyList(), emptyList()
        )
        coEvery { repository.getProfitLoss("org-1", ReportRange("2026-11-01", "2026-11-28")) } returns Result.success(report)

        val vm = FinancialReportsViewModel(repository, secureStorage) { today }
        advanceUntilIdle()

        assertEquals(BigDecimal("60"), vm.uiState.value.profitLoss?.netProfit)
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `switching tab loads that report with the selected period`() = runTest {
        coEvery { repository.getExpensesReport("org-1", ReportRange()) } returns
            Result.success(ExpensesReport(BigDecimal("900"), 3, emptyList()))
        val vm = FinancialReportsViewModel(repository, secureStorage) { today }
        advanceUntilIdle()
        vm.selectPeriod(ReportPeriod.ALL_TIME)
        vm.selectTab(FinancialReportTab.EXPENSES)
        advanceUntilIdle()

        assertEquals(3, vm.uiState.value.expenses?.count)
        coVerify { repository.getExpensesReport("org-1", ReportRange()) }
    }

    @Test
    fun `report error is surfaced`() = runTest {
        coEvery { repository.getProfitLoss(any(), any()) } returns Result.failure(Exception("forbidden"))
        val vm = FinancialReportsViewModel(repository, secureStorage) { today }
        advanceUntilIdle()

        assertEquals("forbidden", vm.uiState.value.errorMessage)
    }
}
