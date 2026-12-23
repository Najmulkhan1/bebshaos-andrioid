package com.bebshaos.app.ui.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.ExpensesReport
import com.bebshaos.app.domain.model.InventoryReport
import com.bebshaos.app.domain.model.ProductProfitabilityReport
import com.bebshaos.app.domain.model.ProfitLossReport
import com.bebshaos.app.domain.model.PurchasesReport
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.repository.ReportRange
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class FinancialReportTab(val label: String) {
    PROFIT_LOSS("লাভ-ক্ষতি"),
    PRODUCT_PROFIT("পণ্যভিত্তিক লাভ"),
    PURCHASES("ক্রয়"),
    EXPENSES("খরচ"),
    INVENTORY("স্টক")
}

enum class ReportPeriod(val label: String) {
    THIS_MONTH("এই মাস"),
    LAST_30_DAYS("৩০ দিন"),
    THIS_YEAR("এই বছর"),
    ALL_TIME("সব সময়");

    /** Date range for this period, relative to [today]. */
    fun toRange(today: LocalDate): ReportRange = when (this) {
        THIS_MONTH -> ReportRange(today.withDayOfMonth(1).toString(), today.toString())
        LAST_30_DAYS -> ReportRange(today.minusDays(29).toString(), today.toString())
        THIS_YEAR -> ReportRange(today.withDayOfYear(1).toString(), today.toString())
        ALL_TIME -> ReportRange()
    }
}

data class FinancialReportsUiState(
    val tab: FinancialReportTab = FinancialReportTab.PROFIT_LOSS,
    val period: ReportPeriod = ReportPeriod.THIS_MONTH,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val profitLoss: ProfitLossReport? = null,
    val productProfit: ProductProfitabilityReport? = null,
    val purchases: PurchasesReport? = null,
    val expenses: ExpensesReport? = null,
    val inventory: InventoryReport? = null
)

class FinancialReportsViewModel(
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage,
    private val today: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(FinancialReportsUiState())
    val uiState: StateFlow<FinancialReportsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun selectTab(tab: FinancialReportTab) {
        _uiState.update { it.copy(tab = tab) }
        load()
    }

    fun selectPeriod(period: ReportPeriod) {
        _uiState.update { it.copy(period = period) }
        load()
    }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val s = _uiState.value
        val range = s.period.toRange(today())
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val error: Throwable? = when (s.tab) {
                FinancialReportTab.PROFIT_LOSS -> operationsRepository.getProfitLoss(orgId, range)
                    .onSuccess { r -> _uiState.update { it.copy(profitLoss = r) } }.exceptionOrNull()
                FinancialReportTab.PRODUCT_PROFIT -> operationsRepository.getProductProfitability(orgId, range)
                    .onSuccess { r -> _uiState.update { it.copy(productProfit = r) } }.exceptionOrNull()
                FinancialReportTab.PURCHASES -> operationsRepository.getPurchasesReport(orgId, range)
                    .onSuccess { r -> _uiState.update { it.copy(purchases = r) } }.exceptionOrNull()
                FinancialReportTab.EXPENSES -> operationsRepository.getExpensesReport(orgId, range)
                    .onSuccess { r -> _uiState.update { it.copy(expenses = r) } }.exceptionOrNull()
                FinancialReportTab.INVENTORY -> operationsRepository.getInventoryReport(orgId)
                    .onSuccess { r -> _uiState.update { it.copy(inventory = r) } }.exceptionOrNull()
            }
            _uiState.update { it.copy(isLoading = false, errorMessage = error?.message) }
        }
    }

    class Factory(
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            FinancialReportsViewModel(operationsRepository, secureStorage) as T
    }
}
