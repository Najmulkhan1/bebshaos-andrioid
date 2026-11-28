package com.bebshaos.app.ui.capital

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.AccountItem
import com.bebshaos.app.domain.model.JournalEntry
import com.bebshaos.app.domain.model.JournalLineInput
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.repository.ReportRange
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID

enum class FundMethod(val label: String) { CASH("নগদ"), BANK("ব্যাংক") }

enum class FundSource(val label: String, val descriptionPrefix: String) {
    OWNER("মালিকের নিজস্ব টাকা", "মূলধন / ফান্ড জমা"),
    PARTNER("অংশীদারের বিনিয়োগ", "মূলধন / ফান্ড জমা"),
    LOAN("ব্যাংক / ব্যক্তিগত লোন", "লোন তহবিল জমা")
}

/** Same account choice rules as the website's capital page. */
object CapitalAccounts {
    fun debitAccount(accounts: List<AccountItem>, method: FundMethod): AccountItem? {
        val cash = accounts.firstOrNull { it.code == "1000" || it.category.equals("CASH", true) }
        val bank = accounts.firstOrNull { it.code == "1010" || it.category.equals("BANK", true) }
        return if (method == FundMethod.BANK) bank ?: cash else cash ?: bank
    }

    fun creditAccount(accounts: List<AccountItem>, source: FundSource): AccountItem? {
        val equity = accounts.firstOrNull { it.code == "3000" || it.category.equals("OWNER_EQUITY", true) }
            ?: accounts.firstOrNull { it.type.equals("EQUITY", true) }
        val liability = accounts.firstOrNull { it.type.equals("LIABILITY", true) }
        return if (source == FundSource.LOAN) liability ?: equity else equity
    }

    fun description(source: FundSource, note: String): String {
        val n = note.trim()
        return if (source == FundSource.LOAN) {
            "${source.descriptionPrefix} — ${n.ifBlank { source.label }}"
        } else {
            "${source.descriptionPrefix} — ${source.label}${if (n.isNotBlank()) " ($n)" else ""}"
        }
    }

    fun isCapitalEntry(entry: JournalEntry): Boolean =
        entry.description?.let { d -> FundSource.entries.any { d.startsWith(it.descriptionPrefix) } } == true
}

data class CapitalUiState(
    val isLoading: Boolean = false,
    val cashAndBank: BigDecimal = BigDecimal.ZERO,
    val inventoryValue: BigDecimal = BigDecimal.ZERO,
    val customerDue: BigDecimal = BigDecimal.ZERO,
    val supplierDue: BigDecimal = BigDecimal.ZERO,
    val netProfit: BigDecimal = BigDecimal.ZERO,
    val accounts: List<AccountItem> = emptyList(),
    val capitalEntries: List<JournalEntry> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null,
    val isFundDialogVisible: Boolean = false,
    val fundAmount: String = "",
    val fundMethod: FundMethod = FundMethod.CASH,
    val fundSource: FundSource = FundSource.OWNER,
    val fundNote: String = "",
    val fundError: String? = null,
    val isSaving: Boolean = false
) {
    val totalAssets: BigDecimal get() = cashAndBank + inventoryValue + customerDue
}

class CapitalViewModel(
    private val operationsRepository: OperationsRepository,
    private val financeRepository: FinanceRepository,
    private val secureStorage: SecureStorage,
    private val newIdempotencyKey: () -> String = { UUID.randomUUID().toString() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(CapitalUiState())
    val uiState: StateFlow<CapitalUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val inventory = async { operationsRepository.getInventoryReport(orgId) }
            val outstanding = async { operationsRepository.getOutstandingReport(orgId) }
            val profit = async { operationsRepository.getProfitLoss(orgId, ReportRange()) }
            val journals = async { financeRepository.getJournalEntries(orgId, 1, 50) }
            val accountsResult = operationsRepository.listAccounts(orgId)
            val accounts = accountsResult.getOrDefault(emptyList())
            val cashAccounts = accounts.filter {
                it.isActive && (it.category.equals("CASH", true) || it.category.equals("BANK", true))
            }
            val balances = cashAccounts.map { a -> async { operationsRepository.getAccountBalance(orgId, a.id) } }.awaitAll()
            val cashAndBank = balances.mapNotNull { it.getOrNull()?.balance }.fold(BigDecimal.ZERO, BigDecimal::add)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    accounts = accounts,
                    cashAndBank = cashAndBank,
                    inventoryValue = inventory.await().getOrNull()?.estimatedValue ?: BigDecimal.ZERO,
                    customerDue = outstanding.await().getOrNull()?.customerOutstanding ?: BigDecimal.ZERO,
                    supplierDue = outstanding.await().getOrNull()?.supplierOutstanding ?: BigDecimal.ZERO,
                    netProfit = profit.await().getOrNull()?.netProfit ?: BigDecimal.ZERO,
                    capitalEntries = journals.await().getOrDefault(emptyList()).filter(CapitalAccounts::isCapitalEntry),
                    errorMessage = accountsResult.exceptionOrNull()?.message
                )
            }
        }
    }

    fun showFundDialog() = _uiState.update { it.copy(isFundDialogVisible = true, fundAmount = "", fundNote = "", fundError = null) }
    fun dismissFundDialog() = _uiState.update { it.copy(isFundDialogVisible = false) }
    fun onFundAmountChange(v: String) = _uiState.update { it.copy(fundAmount = v, fundError = null) }
    fun onFundMethodChange(v: FundMethod) = _uiState.update { it.copy(fundMethod = v) }
    fun onFundSourceChange(v: FundSource) = _uiState.update { it.copy(fundSource = v) }
    fun onFundNoteChange(v: String) = _uiState.update { it.copy(fundNote = v) }

    fun saveFund() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val s = _uiState.value
        val amount = s.fundAmount.trim().toBigDecimalOrNull()
        if (amount == null || amount.signum() <= 0) return _uiState.update { it.copy(fundError = "সঠিক টাকার পরিমাণ লিখুন") }
        val debit = CapitalAccounts.debitAccount(s.accounts, s.fundMethod)
        val credit = CapitalAccounts.creditAccount(s.accounts, s.fundSource)
        if (debit == null || credit == null) {
            return _uiState.update { it.copy(fundError = "নগদ/ব্যাংক অথবা মূলধন/দায় হিসাব পাওয়া যায়নি। আগে হিসাবের তালিকায় যোগ করুন।") }
        }
        val desc = CapitalAccounts.description(s.fundSource, s.fundNote)
        _uiState.update { it.copy(isSaving = true, fundError = null) }
        viewModelScope.launch {
            operationsRepository.postJournalEntry(
                organizationId = orgId,
                branchId = null,
                description = desc,
                lines = listOf(
                    JournalLineInput(debit.id, amount, BigDecimal.ZERO, desc),
                    JournalLineInput(credit.id, BigDecimal.ZERO, amount, desc)
                ),
                idempotencyKey = newIdempotencyKey()
            ).onSuccess { entryNumber ->
                _uiState.update { it.copy(isSaving = false, isFundDialogVisible = false, message = "তহবিল জমা হয়েছে ($entryNumber)") }
                load()
            }.onFailure { e -> _uiState.update { it.copy(isSaving = false, fundError = e.message) } }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val operationsRepository: OperationsRepository,
        private val financeRepository: FinanceRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CapitalViewModel(operationsRepository, financeRepository, secureStorage) as T
    }
}
