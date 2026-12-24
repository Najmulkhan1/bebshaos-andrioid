package com.bebshaos.app.ui.home

import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.repository.ReportRange
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.domain.model.Organization
import com.bebshaos.app.domain.model.UserProfile
import com.bebshaos.app.domain.repository.AuthRepository
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class HomeTab {
    HOME,       // হোম
    SALES,      // বিক্রি (POS)
    REPORTS,    // রিপোর্ট
    MORE        // মেনু
}

enum class HomeSubView {
    OVERVIEW,    // Screen 1: Dashboard overview
    ACTIVITIES   // Screen 3: Activities & store banner
}

enum class ActivityType {
    SALE,
    CUSTOMER,
    PRODUCT,
    EXPENSE
}

data class RecentSaleItem(
    val title: String,
    val itemsCountText: String,
    val amountText: String,
    val timeText: String,
    val isWalkIn: Boolean = true
)

data class ActivityItem(
    val title: String,
    val subtitle: String,
    val amountText: String? = null,
    val timeText: String,
    val type: ActivityType
)

data class HomeUiState(
    val user: UserProfile? = null,
    val activeOrganization: Organization? = null,
    val isLoading: Boolean = false,
    val isLoggedOut: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val deleteAccountError: String? = null,
    val errorMessage: String? = null,
    val currentTab: HomeTab = HomeTab.HOME,
    val subView: HomeSubView = HomeSubView.OVERVIEW,
    val selectedDateFilter: String = "আজ",
    val todaySales: String = "৳ 0",
    val salesTrend: String = "",
    val todayExpense: String = "৳ 0",
    val expenseTrend: String = "",
    val totalProfit: String = "৳ 0",
    val isLoss: Boolean = false,
    val profitTrend: String = "",
    val outstandingDues: String = "৳ 0",
    val searchQuery: String = "",
    val isTipsDismissed: Boolean = false,
    val recentSales: List<RecentSaleItem> = emptyList(),
    val todayActivities: List<ActivityItem> = emptyList()
)

/** Shown when the server did not give a figure, instead of a guess. */
private const val NO_FIGURE = "—"
private val IsoMillis = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).withZone(ZoneOffset.UTC)

class HomeViewModel(
    private val authRepository: AuthRepository,
    private val salesRepository: SalesRepository? = null,
    private val financeRepository: FinanceRepository? = null,
    private val operationsRepository: OperationsRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()
    private var dashboardJob: Job? = null
    init {
        observeRepositoryState()
        refreshData()
    }

    private fun observeRepositoryState() {
        viewModelScope.launch {
            authRepository.sessionState.collect { session ->
                if (session == null) {
                    _uiState.update { it.copy(isLoggedOut = true) }
                } else {
                    _uiState.update {
                        it.copy(
                            user = session.user,
                            isLoggedOut = false
                        )
                    }
                }
            }
        }

        viewModelScope.launch {
            authRepository.activeOrganizationState.collect { org ->
                _uiState.update { it.copy(activeOrganization = org) }
                if (org != null) {
                    loadLiveDashboard(org.id)
                }
            }
        }
    }

    fun selectTab(tab: HomeTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun setSubView(subView: HomeSubView) {
        _uiState.update { it.copy(subView = subView) }
    }

    fun setDateFilter(filter: String) {
        _uiState.update { it.copy(selectedDateFilter = filter) }
        _uiState.value.activeOrganization?.id?.let { loadLiveDashboard(it) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun dismissTips() {
        _uiState.update { it.copy(isTipsDismissed = true) }
    }

    /** The chosen period, and the same stretch one period earlier for the trend figures. */
    private fun periodsFor(filter: String): Pair<ReportRange, ReportRange> {
        val now = ZonedDateTime.now()
        val today = now.toLocalDate().atStartOfDay(now.zone)
        val (start, end, previousStart) = when (filter) {
            "গতকাল" -> Triple(today.minusDays(1), today.minusNanos(1_000_000), today.minusDays(2))
            "এই সপ্তাহ" -> Triple(today.minusDays(6), now, today.minusDays(13))
            "এই মাস" -> Triple(today.withDayOfMonth(1), now, today.withDayOfMonth(1).minusMonths(1))
            else -> Triple(today, now, today.minusDays(1))
        }
        // Compare like with like: this morning against yesterday morning, not against all of yesterday.
        val previousEnd = minOf(previousStart.plus(Duration.between(start, end)), start.minusNanos(1_000_000))
        return isoRange(start, end) to isoRange(previousStart, previousEnd)
    }

    private fun isoRange(start: ZonedDateTime, end: ZonedDateTime) =
        ReportRange(IsoMillis.format(start), IsoMillis.format(end))

    /** "+12%" / "-5%", or empty when there is nothing to compare with. */
    private fun trend(current: BigDecimal?, previous: BigDecimal?): String {
        if (current == null || previous == null || previous.signum() <= 0) return ""
        val percent = (current - previous).multiply(BigDecimal(100)).divide(previous, 0, RoundingMode.HALF_UP)
        return if (percent.signum() > 0) "+$percent%" else "$percent%"
    }

    private fun taka(amount: BigDecimal): String {
        val digits = NumberFormat.getNumberInstance(Locale.US).format(amount.abs())
        return if (amount.signum() < 0) "−৳ $digits" else "৳ $digits"
    }

    private fun formatTime(isoString: String?): String {
        if (isoString.isNullOrBlank()) return "সম্প্রতি"
        return try {
            val clean = if (isoString.length >= 19) isoString.substring(0, 19) else isoString
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val date = parser.parse(clean) ?: return "সম্প্রতি"
            val formatter = SimpleDateFormat("hh:mm a", Locale.getDefault()).apply {
                timeZone = TimeZone.getDefault()
            }
            formatter.format(date)
        } catch (_: Exception) {
            "সম্প্রতি"
        }
    }

    private fun loadLiveDashboard(orgId: String) {
        if (financeRepository == null && salesRepository == null) return
        // Switching the period quickly must not let an older answer land last.
        dashboardJob?.cancel()
        dashboardJob = viewModelScope.launch {
            try {
                val (period, previous) = periodsFor(_uiState.value.selectedDateFilter)
                val formatter = NumberFormat.getNumberInstance(Locale.US)

                val reportCall = async { financeRepository?.getDashboardReport(orgId, period.startDate, period.endDate)?.getOrNull() }
                val previousCall = async { financeRepository?.getDashboardReport(orgId, previous.startDate, previous.endDate)?.getOrNull() }
                // Profit comes from the books (sales minus cost of goods minus expenses); the
                // dashboard's own figure leaves out what the goods cost.
                val profitCall = async { operationsRepository?.getProfitLoss(orgId, period)?.getOrNull()?.netProfit }
                val previousProfitCall = async { operationsRepository?.getProfitLoss(orgId, previous)?.getOrNull()?.netProfit }
                val salesCall = async { salesRepository?.getSales(organizationId = orgId, limit = 20)?.getOrNull().orEmpty() }
                val expensesCall = async {
                    financeRepository?.getExpenses(
                        organizationId = orgId, dateFrom = period.startDate, dateTo = period.endDate, limit = 50
                    )?.getOrNull().orEmpty()
                }

                val report = reportCall.await()
                val before = previousCall.await()
                val profit = profitCall.await()
                val previousProfit = previousProfitCall.await()
                val salesList = salesCall.await()
                val expensesList = expensesCall.await()

                // Map Recent Sales
                val mappedRecentSales = salesList.take(5).map { sale ->
                    val itemsCount = sale.items.size
                    val customerName = sale.customerName?.ifBlank { null } ?: "Walk-in Customer"
                    val amount = "৳ ${formatter.format(sale.totalAmount)}"
                    val time = formatTime(sale.completedAt)
                    RecentSaleItem(
                        title = customerName,
                        itemsCountText = "$itemsCount পণ্য",
                        amountText = amount,
                        timeText = time,
                        isWalkIn = sale.customerId == null || sale.customerName.isNullOrBlank()
                    )
                }

                // Map Real Activities from Sales & Expenses
                val saleActivities = salesList.take(4).map { sale ->
                    ActivityItem(
                        title = "নতুন বিক্রি",
                        subtitle = sale.customerName?.ifBlank { null } ?: "Walk-in Customer",
                        amountText = "৳ ${formatter.format(sale.totalAmount)}",
                        timeText = formatTime(sale.completedAt),
                        type = ActivityType.SALE
                    )
                }

                val expenseActivities = expensesList.take(4).map { expense ->
                    ActivityItem(
                        title = "খরচ যোগ",
                        subtitle = expense.categoryName.ifBlank { "সাধারণ খরচ" },
                        amountText = "৳ ${formatter.format(expense.amount)}",
                        timeText = formatTime(expense.expenseDate),
                        type = ActivityType.EXPENSE
                    )
                }

                val combinedActivities = (saleActivities + expenseActivities).take(8)

                _uiState.update {
                    it.copy(
                        todaySales = report?.let { r -> taka(r.totalSales) } ?: NO_FIGURE,
                        todayExpense = report?.let { r -> taka(r.totalExpenses) } ?: NO_FIGURE,
                        totalProfit = profit?.let(::taka) ?: NO_FIGURE,
                        isLoss = profit != null && profit.signum() < 0,
                        outstandingDues = report?.let { r -> taka(r.totalReceivables) } ?: NO_FIGURE,
                        salesTrend = trend(report?.totalSales, before?.totalSales),
                        expenseTrend = trend(report?.totalExpenses, before?.totalExpenses),
                        profitTrend = trend(profit, previousProfit),
                        recentSales = mappedRecentSales,
                        todayActivities = combinedActivities
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep current state gracefully
            }
        }
    }

    fun refreshData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.fetchCurrentUser()
            authRepository.fetchOrganizations()
            val activeOrg = authRepository.activeOrganizationState.value
            activeOrg?.id?.let { loadLiveDashboard(it) }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.logout()
            _uiState.update { it.copy(isLoading = false, isLoggedOut = true) }
        }
    }

    fun logoutAll() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.logoutAll()
            _uiState.update { it.copy(isLoading = false, isLoggedOut = true) }
        }
    }

    fun deleteAccount(password: String?) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingAccount = true, deleteAccountError = null) }
            authRepository.deleteAccount(password)
                .onSuccess {
                    _uiState.update { it.copy(isDeletingAccount = false, isLoggedOut = true) }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isDeletingAccount = false,
                            deleteAccountError = e.message ?: "অ্যাকাউন্ট মুছতে সমস্যা হয়েছে"
                        )
                    }
                }
        }
    }

    fun clearDeleteAccountError() {
        _uiState.update { it.copy(deleteAccountError = null) }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val salesRepository: SalesRepository? = null,
        private val financeRepository: FinanceRepository? = null,
    private val operationsRepository: OperationsRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(authRepository, salesRepository, financeRepository, operationsRepository) as T
        }
    }
}
