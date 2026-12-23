package com.bebshaos.app.ui.home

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
import java.util.Calendar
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
    val salesTrend: String = "০%",
    val todayExpense: String = "৳ 0",
    val expenseTrend: String = "০%",
    val totalProfit: String = "৳ 0",
    val profitTrend: String = "০%",
    val outstandingDues: String = "৳ 0",
    val searchQuery: String = "",
    val isTipsDismissed: Boolean = false,
    val recentSales: List<RecentSaleItem> = emptyList(),
    val todayActivities: List<ActivityItem> = emptyList()
)

class HomeViewModel(
    private val authRepository: AuthRepository,
    private val salesRepository: SalesRepository? = null,
    private val financeRepository: FinanceRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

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

    private fun getDateRangeForFilter(filter: String): Pair<String?, String?> {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        return when (filter) {
            "আজ" -> {
                val start = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }
                val end = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 23)
                    set(java.util.Calendar.MINUTE, 59)
                    set(java.util.Calendar.SECOND, 59)
                    set(java.util.Calendar.MILLISECOND, 999)
                }
                Pair(sdf.format(start.time), sdf.format(end.time))
            }
            "গতকাল" -> {
                val start = java.util.Calendar.getInstance().apply {
                    add(java.util.Calendar.DAY_OF_YEAR, -1)
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }
                val end = java.util.Calendar.getInstance().apply {
                    add(java.util.Calendar.DAY_OF_YEAR, -1)
                    set(java.util.Calendar.HOUR_OF_DAY, 23)
                    set(java.util.Calendar.MINUTE, 59)
                    set(java.util.Calendar.SECOND, 59)
                    set(java.util.Calendar.MILLISECOND, 999)
                }
                Pair(sdf.format(start.time), sdf.format(end.time))
            }
            "এই সপ্তাহ" -> {
                val start = java.util.Calendar.getInstance().apply {
                    add(java.util.Calendar.DAY_OF_YEAR, -7)
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }
                val end = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 23)
                    set(java.util.Calendar.MINUTE, 59)
                    set(java.util.Calendar.SECOND, 59)
                    set(java.util.Calendar.MILLISECOND, 999)
                }
                Pair(sdf.format(start.time), sdf.format(end.time))
            }
            "এই মাস" -> {
                val start = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.DAY_OF_MONTH, 1)
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }
                val end = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 23)
                    set(java.util.Calendar.MINUTE, 59)
                    set(java.util.Calendar.SECOND, 59)
                    set(java.util.Calendar.MILLISECOND, 999)
                }
                Pair(sdf.format(start.time), sdf.format(end.time))
            }
            else -> Pair(null, null)
        }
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
        viewModelScope.launch {
            try {
                val (startDate, endDate) = getDateRangeForFilter(_uiState.value.selectedDateFilter)
                val formatter = NumberFormat.getNumberInstance(Locale.US)

                // 1. Fetch Authoritative Dashboard KPI
                val dashboardResult = financeRepository?.getDashboardReport(
                    organizationId = orgId,
                    startDate = startDate,
                    endDate = endDate
                )
                val report = dashboardResult?.getOrNull()

                // 2. Fetch Real Sales Records
                val salesResult = salesRepository?.getSales(
                    organizationId = orgId,
                    limit = 20
                )
                val salesList = salesResult?.getOrNull() ?: emptyList()

                // 3. Fetch Real Expenses Records
                val expensesResult = financeRepository?.getExpenses(
                    organizationId = orgId,
                    dateFrom = startDate,
                    dateTo = endDate,
                    limit = 50
                )
                val expensesList = expensesResult?.getOrNull() ?: emptyList()

                // Calculate Totals with Authoritative Priority & Fallbacks
                val totalSalesAmount: java.math.BigDecimal = when {
                    report != null -> report.totalSales
                    salesList.isNotEmpty() -> salesList.fold(java.math.BigDecimal.ZERO) { acc, s -> acc.add(s.totalAmount) }
                    else -> java.math.BigDecimal.ZERO
                }

                val totalDuesAmount: java.math.BigDecimal = when {
                    report != null -> report.totalReceivables
                    salesList.isNotEmpty() -> salesList.fold(java.math.BigDecimal.ZERO) { acc, s -> acc.add(s.dueAmount) }
                    else -> java.math.BigDecimal.ZERO
                }

                val totalExpenseAmount: java.math.BigDecimal = when {
                    report != null && report.totalExpenses > java.math.BigDecimal.ZERO -> report.totalExpenses
                    expensesList.isNotEmpty() -> expensesList.fold(java.math.BigDecimal.ZERO) { acc, e -> acc.add(e.amount) }
                    else -> java.math.BigDecimal.ZERO
                }

                val totalProfitAmount: java.math.BigDecimal = when {
                    report != null && report.totalProfit > java.math.BigDecimal.ZERO -> report.totalProfit
                    else -> totalSalesAmount.subtract(totalExpenseAmount).max(java.math.BigDecimal.ZERO)
                }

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
                        todaySales = "৳ ${formatter.format(totalSalesAmount)}",
                        todayExpense = "৳ ${formatter.format(totalExpenseAmount)}",
                        totalProfit = "৳ ${formatter.format(totalProfitAmount)}",
                        outstandingDues = "৳ ${formatter.format(totalDuesAmount)}",
                        salesTrend = if (totalSalesAmount > java.math.BigDecimal.ZERO) "+100%" else "০%",
                        expenseTrend = if (totalExpenseAmount > java.math.BigDecimal.ZERO) "+100%" else "০%",
                        profitTrend = if (totalProfitAmount > java.math.BigDecimal.ZERO) "+100%" else "০%",
                        recentSales = mappedRecentSales,
                        todayActivities = combinedActivities
                    )
                }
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
        private val financeRepository: FinanceRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(authRepository, salesRepository, financeRepository) as T
        }
    }
}
