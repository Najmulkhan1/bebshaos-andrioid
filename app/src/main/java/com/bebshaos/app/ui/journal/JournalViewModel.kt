package com.bebshaos.app.ui.journal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.JournalEntry
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class JournalUiState(
    val isLoading: Boolean = false,
    val entries: List<JournalEntry> = emptyList(),
    val errorMessage: String? = null,
    val reverseTarget: JournalEntry? = null,
    val isReversing: Boolean = false,
    val message: String? = null
)

class JournalViewModel(
    private val financeRepository: FinanceRepository,
    private val secureStorage: SecureStorage,
    private val operationsRepository: OperationsRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(JournalUiState())
    val uiState: StateFlow<JournalUiState> = _uiState.asStateFlow()

    val canReverse: Boolean get() = operationsRepository != null

    init {
        loadEntries()
    }

    fun loadEntries() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = financeRepository.getJournalEntries(orgId)
            result.onSuccess { list ->
                _uiState.update { it.copy(isLoading = false, entries = list) }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
            }
        }
    }

    /** Only posted entries can be reversed; a reversed entry cannot be reversed again. */
    fun isReversible(entry: JournalEntry): Boolean = canReverse && entry.status.equals("POSTED", true)

    fun requestReverse(entry: JournalEntry) {
        if (!isReversible(entry)) return
        _uiState.update { it.copy(reverseTarget = entry) }
    }

    fun dismissReverse() = _uiState.update { it.copy(reverseTarget = null) }

    fun confirmReverse(reason: String) {
        val repo = operationsRepository ?: return
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val entry = _uiState.value.reverseTarget ?: return
        _uiState.update { it.copy(isReversing = true) }
        viewModelScope.launch {
            repo.reverseJournalEntry(orgId, entry.id, reason)
                .onSuccess {
                    _uiState.update { it.copy(isReversing = false, reverseTarget = null, message = "${entry.entryNumber} রিভার্স হয়েছে") }
                    loadEntries()
                }
                .onFailure { e -> _uiState.update { it.copy(isReversing = false, reverseTarget = null, message = e.message) } }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val financeRepository: FinanceRepository,
        private val secureStorage: SecureStorage,
        private val operationsRepository: OperationsRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return JournalViewModel(financeRepository, secureStorage, operationsRepository) as T
        }
    }
}
