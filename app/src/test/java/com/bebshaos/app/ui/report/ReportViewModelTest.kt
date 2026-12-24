package com.bebshaos.app.ui.report

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.FinanceApiService
import com.bebshaos.app.data.remote.dto.ReportSalesDataDto
import com.bebshaos.app.data.remote.dto.ReportSalesDayDto
import com.bebshaos.app.data.remote.dto.ReportSalesDetailItemDto
import com.bebshaos.app.data.remote.dto.ReportSalesSummaryInnerDto
import com.bebshaos.app.data.remote.dto.SalesSummaryEnvelopeDto
import com.bebshaos.app.domain.model.ProfitLossReport
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.repository.ReportRange
import com.bebshaos.app.domain.repository.SalesRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class ReportViewModelTest {
    private val today = LocalDate.of(2026, 12, 24)
    private val operations = mockk<OperationsRepository>()
    private val sales = mockk<SalesRepository>()
    private val api = mockk<FinanceApiService>()
    private val storage = mockk<SecureStorage> { every { getActiveOrganizationId() } returns "o" }

    @Before fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        val missing = Result.failure<Nothing>(Exception("অনুমতি নেই"))
        coEvery { sales.getBranches("o") } returns Result.success(emptyList())
        coEvery { operations.getProfitLoss(any(), any()) } returns Result.success(
            ProfitLossReport(BigDecimal("1000"), BigDecimal("1150"), BigDecimal("900"), BigDecimal("100"), BigDecimal.TEN, BigDecimal("-150"), emptyList(), emptyList())
        )
        coEvery { operations.getProductProfitability(any(), any()) } returns missing
        coEvery { operations.getExpensesReport(any(), any()) } returns missing
        coEvery { operations.getOutstandingReport(any(), any()) } returns missing
        coEvery { api.getSalesSummaryReport(any(), any(), any(), any()) } returns Response.success(
            SalesSummaryEnvelopeDto(data = ReportSalesDataDto(trend = listOf(ReportSalesDayDto("2026-12-22T00:00:00.000Z", 700.0, 2), ReportSalesDayDto("2026-12-24T00:00:00.000Z", 300.0, 1))))
        )
    }

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun `shows the books' own profit, every day of the period, and what is missing`() = runTest {
        val vm = ReportViewModel(operations, sales, api, storage) { today }
        advanceUntilIdle()
        val state = vm.uiState.value
        assertEquals(BigDecimal("-150"), state.profit?.netProfit)
        assertEquals(7, state.days.size)
        assertEquals(listOf(0.0, 0.0, 0.0, 0.0, 700.0, 0.0, 300.0), state.days.map { it.amount })
        assertNull(state.expenses)
        assertEquals("অনুমতি নেই", state.errorMessage)
    }

    @Test fun `a sale before dawn counts for its own day here`() = runTest {
        val dawn = today.atTime(3, 45).atZone(ZoneId.systemDefault()).toInstant().toString()
        coEvery { api.getSalesSummaryReport(any(), any(), any(), any()) } returns Response.success(
            SalesSummaryEnvelopeDto(data = ReportSalesDataDto(ReportSalesSummaryInnerDto(count = 1), listOf(ReportSalesDayDto("2026-12-23", 500.0, 1)), listOf(ReportSalesDetailItemDto(date = dawn, totalAmount = 500.0))))
        )
        val vm = ReportViewModel(operations, sales, api, storage) { today }
        advanceUntilIdle()
        assertEquals(DaySales(today, 500.0), vm.uiState.value.days.last())
    }

    @Test fun `this month starts on the first`() = runTest {
        val vm = ReportViewModel(operations, sales, api, storage) { today }
        vm.selectPeriod(DashboardPeriod.THIS_MONTH)
        advanceUntilIdle()
        assertEquals(24, vm.uiState.value.days.size)
        coVerify { operations.getProfitLoss("o", ReportRange("2026-12-01", "2026-12-24")) }
    }

    @Test fun `a range covers its last day to the end`() {
        val range = ReportRange("2026-12-24", "2026-12-24")
        val zone = ZoneId.systemDefault()
        assertEquals(today.atStartOfDay(zone).toInstant(), Instant.parse(range.startInstant))
        assertEquals(today.plusDays(1).atStartOfDay(zone).toInstant().minusMillis(1), Instant.parse(range.endInstant))
        assertEquals("2026-12-24T01:00:00.000Z", ReportRange("2026-12-24T01:00:00.000Z").startInstant)
        assertNull(ReportRange().endInstant)
    }
}
