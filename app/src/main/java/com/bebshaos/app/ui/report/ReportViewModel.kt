package com.bebshaos.app.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.FinanceApiService
import com.bebshaos.app.data.remote.dto.ReportSalesDataDto
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.ExpensesReport
import com.bebshaos.app.domain.model.OutstandingReport
import com.bebshaos.app.domain.model.ProductProfitabilityReport
import com.bebshaos.app.domain.model.ProfitLossReport
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.repository.ReportRange
import com.bebshaos.app.domain.repository.SalesRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

enum class DashboardPeriod(val label: String) {
    TODAY("আজ"), LAST_7_DAYS("৭ দিন"), LAST_30_DAYS("৩০ দিন"), THIS_MONTH("এই মাস");

    fun startFrom(today: LocalDate): LocalDate = when (this) {
        TODAY -> today
        LAST_7_DAYS -> today.minusDays(6)
        LAST_30_DAYS -> today.minusDays(29)
        THIS_MONTH -> today.withDayOfMonth(1)
    }
}

enum class DashboardTab(val label: String) { SALES("বিক্রি"), PRODUCTS("পণ্য"), DUES("বাকি"), EXPENSES("খরচ") }

data class DaySales(val day: LocalDate, val amount: Double)

/** Every figure is what the server's books say. Null means it did not arrive, and is shown as such. */
data class ReportUiState(
    val isLoading: Boolean = false,
    val branches: List<Branch> = emptyList(),
    /** Null = all branches. */
    val branch: Branch? = null,
    val period: DashboardPeriod = DashboardPeriod.LAST_7_DAYS,
    val start: LocalDate = LocalDate.now(),
    val end: LocalDate = LocalDate.now(),
    val tab: DashboardTab = DashboardTab.SALES,
    val sales: ReportSalesDataDto? = null,
    val days: List<DaySales> = emptyList(),
    val profit: ProfitLossReport? = null,
    val products: ProductProfitabilityReport? = null,
    val expenses: ExpensesReport? = null,
    val outstanding: OutstandingReport? = null,
    val errorMessage: String? = null
)

class ReportViewModel(
    private val operationsRepository: OperationsRepository,
    private val salesRepository: SalesRepository,
    private val financeApiService: FinanceApiService,
    private val secureStorage: SecureStorage,
    private val today: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        secureStorage.getActiveOrganizationId()?.let { orgId ->
            viewModelScope.launch {
                salesRepository.getBranches(orgId).onSuccess { list -> _uiState.update { it.copy(branches = list) } }
            }
        }
        load()
    }

    fun selectPeriod(period: DashboardPeriod) {
        _uiState.update { it.copy(period = period) }
        load()
    }

    fun selectBranch(branch: Branch?) {
        _uiState.update { it.copy(branch = branch) }
        load()
    }

    fun selectTab(tab: DashboardTab) = _uiState.update { it.copy(tab = tab) }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: run {
            _uiState.update { it.copy(errorMessage = "আগে প্রতিষ্ঠান নির্বাচন করুন") }
            return
        }
        val end = today()
        val start = _uiState.value.period.startFrom(end)
        val range = ReportRange(start.toString(), end.toString(), _uiState.value.branch?.id)
        // Old figures must not stay on screen under a new period's name.
        _uiState.update {
            it.copy(
                isLoading = true, errorMessage = null, start = start, end = end, sales = null, days = emptyList(),
                profit = null, products = null, expenses = null, outstanding = null
            )
        }
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            fun failed(error: Throwable) = _uiState.update { it.copy(errorMessage = it.errorMessage ?: error.message ?: "রিপোর্ট লোড হয়নি") }
            joinAll(
                launch {
                    try {
                        val response = financeApiService.getSalesSummaryReport(orgId, range.startInstant, range.endInstant, range.branchId)
                        val data = response.body()?.data ?: error("বিক্রির রিপোর্ট লোড হয়নি (${response.code()})")
                        _uiState.update { it.copy(sales = data, days = everyDay(start, end, data)) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        failed(e)
                    }
                },
                launch { operationsRepository.getProfitLoss(orgId, range).onSuccess { r -> _uiState.update { it.copy(profit = r) } }.onFailure(::failed) },
                launch { operationsRepository.getProductProfitability(orgId, range).onSuccess { r -> _uiState.update { it.copy(products = r) } }.onFailure(::failed) },
                launch { operationsRepository.getExpensesReport(orgId, range).onSuccess { r -> _uiState.update { it.copy(expenses = r) } }.onFailure(::failed) },
                launch { operationsRepository.getOutstandingReport(orgId, range.branchId).onSuccess { r -> _uiState.update { it.copy(outstanding = r) } }.onFailure(::failed) }
            )
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    /** The server lists only days with sales; the chart needs the empty ones too. */
    private fun everyDay(start: LocalDate, end: LocalDate, data: ReportSalesDataDto): List<DaySales> {
        // The server's own trend splits days at midnight UTC, so a sale at 4 in the morning lands on the
        // day before. Use the sales themselves unless the server cut the list short.
        val byDay = if (data.entries.isNotEmpty() && data.entries.size >= data.summary.count) {
            data.entries.groupBy { localDay(it.date) }.mapValues { (_, rows) -> rows.sumOf { it.totalAmount } }
        } else {
            data.trend.groupBy { it.date.take(10) }.mapValues { (_, rows) -> rows.sumOf { it.amount } }
        }
        return (0..ChronoUnit.DAYS.between(start, end)).map { offset ->
            val day = start.plusDays(offset)
            DaySales(day, byDay[day.toString()] ?: 0.0)
        }
    }

    private fun localDay(iso: String): String =
        runCatching { Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalDate().toString() }.getOrDefault(iso.take(10))

    class Factory(
        private val operationsRepository: OperationsRepository,
        private val salesRepository: SalesRepository,
        private val financeApiService: FinanceApiService,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ReportViewModel(operationsRepository, salesRepository, financeApiService, secureStorage) as T
    }
}
