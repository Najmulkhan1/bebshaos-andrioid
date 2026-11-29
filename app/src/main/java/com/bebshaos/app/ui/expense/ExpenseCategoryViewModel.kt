package com.bebshaos.app.ui.expense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.AccountItem
import com.bebshaos.app.domain.model.ExpenseCategoryItem
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExpenseCategoryForm(
    val name: String = "",
    val code: String = "",
    val description: String = "",
    val expenseAccountId: String? = null
)

data class ExpenseCategoryUiState(
    val isLoading: Boolean = false,
    val categories: List<ExpenseCategoryItem> = emptyList(),
    val expenseAccounts: List<AccountItem> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null,
    val form: ExpenseCategoryForm? = null,
    val isSaving: Boolean = false
)

class ExpenseCategoryViewModel(
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpenseCategoryUiState())
    val uiState: StateFlow<ExpenseCategoryUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val accounts = async { operationsRepository.listAccounts(orgId) }
            operationsRepository.getExpenseCategories(orgId)
                .onSuccess { list ->
                    val expenseAccounts = accounts.await().getOrDefault(emptyList())
                        .filter { it.type.equals("EXPENSE", true) && it.isActive }
                    _uiState.update { it.copy(isLoading = false, categories = list, expenseAccounts = expenseAccounts) }
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    /** A short upper-case code from the name, e.g. "অফিস ভাড়া" → "CAT-3" fallback for non-Latin names. */
    internal fun suggestCode(name: String, existing: Int): String {
        val latin = name.uppercase().filter { it in 'A'..'Z' }
        return if (latin.length >= 3) latin.take(4) else "EXP-${existing + 1}"
    }

    fun showCreateForm() = _uiState.update { s ->
        s.copy(form = ExpenseCategoryForm(expenseAccountId = s.expenseAccounts.firstOrNull()?.id))
    }

    fun onFormChange(form: ExpenseCategoryForm) = _uiState.update { s ->
        val previous = s.form
        val autoCode = previous == null || previous.code.isBlank() ||
            previous.code == suggestCode(previous.name, s.categories.size)
        s.copy(form = if (autoCode && form.name != previous?.name) form.copy(code = suggestCode(form.name, s.categories.size)) else form)
    }

    fun dismissForm() = _uiState.update { it.copy(form = null) }

    fun saveCategory() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val form = _uiState.value.form ?: return
        val accountId = form.expenseAccountId
            ?: return _uiState.update { it.copy(message = "খরচের হিসাব (Expense account) বেছে নিন") }
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            operationsRepository.createExpenseCategory(orgId, form.name, form.code, form.description, accountId)
                .onSuccess { created ->
                    _uiState.update { s ->
                        s.copy(isSaving = false, form = null, categories = s.categories + created, message = "ক্যাটাগরি তৈরি হয়েছে")
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, message = e.message) } }
        }
    }

    fun toggleActive(category: ExpenseCategoryItem) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            operationsRepository.setExpenseCategoryActive(orgId, category.id, !category.isActive)
                .onSuccess {
                    _uiState.update { s ->
                        s.copy(categories = s.categories.map { if (it.id == category.id) it.copy(isActive = !category.isActive) else it })
                    }
                }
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
            ExpenseCategoryViewModel(operationsRepository, secureStorage) as T
    }
}
