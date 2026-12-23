package com.bebshaos.app.ui.ledger

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.AccountBalance
import com.bebshaos.app.domain.model.AccountItem
import com.bebshaos.app.domain.model.AccountStatementLine
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Account types and the categories the backend accepts for each (ledger/accounts page). */
enum class AccountTypeOption(val apiValue: String, val label: String, val categories: List<String>) {
    ASSET("ASSET", "সম্পদ", listOf("CASH", "BANK", "ACCOUNTS_RECEIVABLE", "INVENTORY")),
    LIABILITY("LIABILITY", "দায়", listOf("ACCOUNTS_PAYABLE")),
    EQUITY("EQUITY", "মূলধন", listOf("OWNER_EQUITY")),
    REVENUE("REVENUE", "আয়", listOf("SALES_REVENUE")),
    EXPENSE("EXPENSE", "খরচ", listOf("GENERAL_EXPENSE", "COST_OF_GOODS_SOLD"));

    companion object {
        fun labelFor(type: String): String = entries.firstOrNull { it.apiValue.equals(type, true) }?.label ?: type
    }
}

fun accountCategoryLabel(category: String): String = when (category.uppercase()) {
    "CASH" -> "নগদ"
    "BANK" -> "ব্যাংক"
    "ACCOUNTS_RECEIVABLE" -> "গ্রাহকের কাছে পাওনা"
    "INVENTORY" -> "স্টক"
    "ACCOUNTS_PAYABLE" -> "সাপ্লায়ারের পাওনা"
    "OWNER_EQUITY" -> "মালিকের মূলধন"
    "SALES_REVENUE" -> "বিক্রয় আয়"
    "GENERAL_EXPENSE" -> "সাধারণ খরচ"
    "COST_OF_GOODS_SOLD" -> "বিক্রিত পণ্যের খরচ"
    else -> category
}

// ─── Account statement (dashboard/ledger) ────────────────────────────────────

data class LedgerStatementUiState(
    val accounts: List<AccountItem> = emptyList(),
    val selectedAccountId: String? = null,
    val balance: AccountBalance? = null,
    val lines: List<AccountStatementLine> = emptyList(),
    val totalLines: Int = 0,
    val page: Int = 1,
    val dateFrom: String = "",
    val dateTo: String = "",
    val isLoadingAccounts: Boolean = false,
    val isLoadingStatement: Boolean = false,
    val errorMessage: String? = null
) {
    val selectedAccount: AccountItem? get() = accounts.firstOrNull { it.id == selectedAccountId }
    val hasMore: Boolean get() = lines.size < totalLines
}

class LedgerStatementViewModel(
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(LedgerStatementUiState())
    val uiState: StateFlow<LedgerStatementUiState> = _uiState.asStateFlow()

    init {
        loadAccounts()
    }

    fun loadAccounts() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoadingAccounts = true, errorMessage = null) }
        viewModelScope.launch {
            operationsRepository.listAccounts(orgId)
                .onSuccess { list ->
                    _uiState.update { it.copy(isLoadingAccounts = false, accounts = list) }
                    val cash = list.firstOrNull { it.category.equals("CASH", true) } ?: list.firstOrNull()
                    if (_uiState.value.selectedAccountId == null && cash != null) selectAccount(cash.id)
                }
                .onFailure { e -> _uiState.update { it.copy(isLoadingAccounts = false, errorMessage = e.message) } }
        }
    }

    fun selectAccount(accountId: String) {
        _uiState.update { it.copy(selectedAccountId = accountId, lines = emptyList(), balance = null, page = 1) }
        loadStatement(reset = true)
    }

    fun onDateFromChange(value: String) = _uiState.update { it.copy(dateFrom = value) }
    fun onDateToChange(value: String) = _uiState.update { it.copy(dateTo = value) }

    /** Dates must be yyyy-MM-dd or blank. */
    internal fun isValidDate(value: String): Boolean = value.isBlank() || Regex("""\d{4}-\d{2}-\d{2}""").matches(value)

    fun applyDateFilter() {
        val s = _uiState.value
        if (!isValidDate(s.dateFrom) || !isValidDate(s.dateTo)) {
            _uiState.update { it.copy(errorMessage = "তারিখ yyyy-mm-dd আকারে লিখুন, যেমন 2026-11-01") }
            return
        }
        loadStatement(reset = true)
    }

    fun loadMore() {
        if (_uiState.value.hasMore && !_uiState.value.isLoadingStatement) loadStatement(reset = false)
    }

    private fun loadStatement(reset: Boolean) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val s = _uiState.value
        val accountId = s.selectedAccountId ?: return
        val page = if (reset) 1 else s.page + 1
        _uiState.update { it.copy(isLoadingStatement = true, errorMessage = null) }
        viewModelScope.launch {
            val balance = if (reset) async { operationsRepository.getAccountBalance(orgId, accountId) } else null
            operationsRepository.getAccountStatement(
                orgId, accountId, s.dateFrom.ifBlank { null }, s.dateTo.ifBlank { null }, page
            ).onSuccess { statement ->
                _uiState.update {
                    it.copy(
                        isLoadingStatement = false,
                        lines = if (reset) statement.lines else it.lines + statement.lines,
                        totalLines = statement.total,
                        page = page,
                        balance = balance?.await()?.getOrNull() ?: it.balance
                    )
                }
            }.onFailure { e -> _uiState.update { it.copy(isLoadingStatement = false, errorMessage = e.message) } }
        }
    }

    class Factory(
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            LedgerStatementViewModel(operationsRepository, secureStorage) as T
    }
}

// ─── Chart of accounts (dashboard/ledger/accounts) ───────────────────────────

data class AccountForm(
    val editingId: String? = null,
    val code: String = "",
    val name: String = "",
    val type: AccountTypeOption = AccountTypeOption.ASSET,
    val category: String = AccountTypeOption.ASSET.categories.first()
)

data class ChartOfAccountsUiState(
    val isLoading: Boolean = false,
    val accounts: List<AccountItem> = emptyList(),
    val typeFilter: AccountTypeOption? = null,
    val errorMessage: String? = null,
    val message: String? = null,
    val form: AccountForm? = null,
    val isSaving: Boolean = false
) {
    val visibleAccounts: List<AccountItem>
        get() = typeFilter?.let { f -> accounts.filter { it.type.equals(f.apiValue, true) } } ?: accounts
}

class ChartOfAccountsViewModel(
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChartOfAccountsUiState())
    val uiState: StateFlow<ChartOfAccountsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            operationsRepository.listAccounts(orgId)
                .onSuccess { list -> _uiState.update { it.copy(isLoading = false, accounts = list) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun setTypeFilter(type: AccountTypeOption?) = _uiState.update { it.copy(typeFilter = type) }

    fun showCreateForm() = _uiState.update { it.copy(form = AccountForm()) }

    fun showEditForm(account: AccountItem) = _uiState.update {
        val type = AccountTypeOption.entries.firstOrNull { t -> t.apiValue.equals(account.type, true) } ?: AccountTypeOption.ASSET
        it.copy(form = AccountForm(editingId = account.id, code = account.code, name = account.name, type = type, category = account.category))
    }

    fun onFormChange(form: AccountForm) = _uiState.update {
        val fixed = if (form.category !in form.type.categories) form.copy(category = form.type.categories.first()) else form
        it.copy(form = fixed)
    }

    fun dismissForm() = _uiState.update { it.copy(form = null) }

    fun saveForm() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val form = _uiState.value.form ?: return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = if (form.editingId == null) {
                operationsRepository.createAccount(orgId, form.code, form.name, form.type.apiValue, form.category)
            } else {
                operationsRepository.updateAccount(orgId, form.editingId, form.name, null)
            }
            result.onSuccess { saved ->
                _uiState.update { s ->
                    val list = if (form.editingId == null) s.accounts + saved else s.accounts.map { if (it.id == saved.id) saved else it }
                    s.copy(isSaving = false, form = null, accounts = list.sortedBy { it.code }, message = "হিসাব সংরক্ষণ হয়েছে")
                }
            }.onFailure { e -> _uiState.update { it.copy(isSaving = false, message = e.message) } }
        }
    }

    fun toggleActive(account: AccountItem) {
        if (account.isSystem) {
            _uiState.update { it.copy(message = "সিস্টেম হিসাব বন্ধ করা যায় না") }
            return
        }
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            operationsRepository.updateAccount(orgId, account.id, null, !account.isActive)
                .onSuccess { saved -> _uiState.update { s -> s.copy(accounts = s.accounts.map { if (it.id == saved.id) saved else it }) } }
                .onFailure { e -> _uiState.update { it.copy(message = e.message) } }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ChartOfAccountsViewModel(operationsRepository, secureStorage) as T
    }
}
