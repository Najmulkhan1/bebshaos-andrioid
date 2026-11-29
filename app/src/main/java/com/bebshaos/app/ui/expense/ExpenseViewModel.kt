package com.bebshaos.app.ui.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.AppPaymentMethod
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.ExpenseCategory
import com.bebshaos.app.domain.model.ExpenseRecord
import com.bebshaos.app.domain.model.LedgerAccount
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID

data class ExpenseUiState(
    val isLoading: Boolean = false,
    val expenses: List<ExpenseRecord> = emptyList(),
    val categories: List<ExpenseCategory> = emptyList(),
    val paymentAccounts: List<LedgerAccount> = emptyList(),
    val branches: List<Branch> = emptyList(),
    val errorMessage: String? = null,
    val isCreateExpenseDialogVisible: Boolean = false,
    val isSubmittingExpense: Boolean = false,
    val expenseSuccessMessage: String? = null,
    val selectedBranchId: String? = null,
    val selectedCategoryId: String? = null,
    val selectedPaymentAccountId: String? = null,
    val selectedPaymentMethod: AppPaymentMethod = AppPaymentMethod.CASH,
    val expenseAmount: String = "",
    val expenseReference: String = "",
    val expenseNote: String = "",
    val activeIdempotencyKey: String = UUID.randomUUID().toString(),
    val cancelTarget: ExpenseRecord? = null,
    val isCancelling: Boolean = false
)

class ExpenseViewModel(
    private val financeRepository: FinanceRepository,
    private val salesRepository: SalesRepository,
    private val secureStorage: SecureStorage,
    private val operationsRepository: com.bebshaos.app.domain.repository.OperationsRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpenseUiState())
    val uiState: StateFlow<ExpenseUiState> = _uiState.asStateFlow()

    init {
        loadExpenses()
        loadMetadata()
    }

    fun loadMetadata() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            salesRepository.getBranches(orgId).onSuccess { branches ->
                _uiState.update { state ->
                    val defaultBranch = branches.firstOrNull { it.isDefault }?.id ?: branches.firstOrNull()?.id
                    state.copy(branches = branches, selectedBranchId = defaultBranch)
                }
            }
            financeRepository.getExpenseCategories(orgId).onSuccess { cats ->
                _uiState.update { state ->
                    state.copy(categories = cats, selectedCategoryId = cats.firstOrNull()?.id)
                }
            }
            financeRepository.getLedgerAccounts(orgId).onSuccess { accounts ->
                // Filter ASSET accounts (e.g., CASH, BANK) for payment source
                val assets = accounts.filter { it.type == "ASSET" && it.isActive }
                _uiState.update { state ->
                    state.copy(paymentAccounts = assets, selectedPaymentAccountId = assets.firstOrNull()?.id)
                }
            }
        }
    }

    fun loadExpenses() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            financeRepository.getExpenses(orgId).onSuccess { list ->
                _uiState.update { it.copy(isLoading = false, expenses = list) }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Failed to load expenses") }
            }
        }
    }

    fun showCreateExpenseDialog() {
        _uiState.update {
            it.copy(
                isCreateExpenseDialogVisible = true,
                errorMessage = null,
                expenseSuccessMessage = null,
                expenseAmount = "",
                expenseReference = "",
                expenseNote = "",
                activeIdempotencyKey = UUID.randomUUID().toString()
            )
        }
    }

    fun dismissCreateExpenseDialog() {
        _uiState.update { it.copy(isCreateExpenseDialogVisible = false) }
    }

    fun onBranchSelected(branchId: String) {
        _uiState.update { it.copy(selectedBranchId = branchId) }
    }

    fun onCategorySelected(catId: String) {
        _uiState.update { it.copy(selectedCategoryId = catId) }
    }

    fun onPaymentAccountSelected(accId: String) {
        _uiState.update { it.copy(selectedPaymentAccountId = accId) }
    }

    fun onPaymentMethodChanged(method: AppPaymentMethod) {
        _uiState.update { it.copy(selectedPaymentMethod = method) }
    }

    fun onAmountChanged(amount: String) {
        _uiState.update { it.copy(expenseAmount = amount) }
    }

    fun onReferenceChanged(ref: String) {
        _uiState.update { it.copy(expenseReference = ref) }
    }

    fun onNoteChanged(note: String) {
        _uiState.update { it.copy(expenseNote = note) }
    }

    fun submitExpense() {
        val state = _uiState.value
        if (state.isSubmittingExpense) return

        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val branchId = state.selectedBranchId ?: run {
            _uiState.update { it.copy(errorMessage = "Please select a branch.") }
            return
        }
        val catId = state.selectedCategoryId ?: run {
            _uiState.update { it.copy(errorMessage = "Please select an expense category.") }
            return
        }
        val accId = state.selectedPaymentAccountId ?: run {
            _uiState.update { it.copy(errorMessage = "Please select a payment account.") }
            return
        }

        val amt = state.expenseAmount.toDoubleOrNull()
        if (amt == null || amt <= 0.0) {
            _uiState.update { it.copy(errorMessage = "Please enter an amount greater than 0.") }
            return
        }

        _uiState.update { it.copy(isSubmittingExpense = true, errorMessage = null) }

        viewModelScope.launch {
            financeRepository.createExpense(
                organizationId = orgId,
                branchId = branchId,
                categoryId = catId,
                amount = BigDecimal(state.expenseAmount),
                paymentMethod = state.selectedPaymentMethod.apiValue,
                paymentAccountId = accId,
                reference = state.expenseReference.ifBlank { null },
                note = state.expenseNote.ifBlank { null },
                expenseDate = null,
                idempotencyKey = state.activeIdempotencyKey
            ).onSuccess { rec ->
                _uiState.update {
                    it.copy(
                        isSubmittingExpense = false,
                        isCreateExpenseDialogVisible = false,
                        expenseSuccessMessage = "Expense logged: ${rec.expenseNumber} (৳${rec.amount})",
                        activeIdempotencyKey = UUID.randomUUID().toString()
                    )
                }
                loadExpenses()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmittingExpense = false,
                        errorMessage = err.message ?: "Failed to log expense"
                    )
                }
            }
        }
    }

    // ─── Cancel expense (website parity) ─────────────────────────────────────

    fun isCancellable(expense: ExpenseRecord): Boolean =
        operationsRepository != null && !expense.status.equals("CANCELLED", true)

    fun requestCancelExpense(expense: ExpenseRecord) {
        if (isCancellable(expense)) _uiState.update { it.copy(cancelTarget = expense) }
    }

    fun dismissCancelExpense() = _uiState.update { it.copy(cancelTarget = null) }

    fun confirmCancelExpense(reason: String) {
        val repo = operationsRepository ?: return
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val expense = _uiState.value.cancelTarget ?: return
        _uiState.update { it.copy(isCancelling = true) }
        viewModelScope.launch {
            repo.cancelExpense(orgId, expense.id, reason)
                .onSuccess {
                    _uiState.update {
                        it.copy(isCancelling = false, cancelTarget = null, expenseSuccessMessage = "${expense.expenseNumber} বাতিল হয়েছে")
                    }
                    loadExpenses()
                }
                .onFailure { e -> _uiState.update { it.copy(isCancelling = false, cancelTarget = null, errorMessage = e.message) } }
        }
    }

    class Factory(
        private val financeRepository: FinanceRepository,
        private val salesRepository: SalesRepository,
        private val secureStorage: SecureStorage,
        private val operationsRepository: com.bebshaos.app.domain.repository.OperationsRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ExpenseViewModel(financeRepository, salesRepository, secureStorage, operationsRepository) as T
        }
    }
}
