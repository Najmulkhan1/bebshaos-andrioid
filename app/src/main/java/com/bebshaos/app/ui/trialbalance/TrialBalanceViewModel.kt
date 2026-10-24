package com.bebshaos.app.ui.trialbalance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.TrialBalanceReport
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrialBalanceUiState(
    val isLoading: Boolean = false,
    val report: TrialBalanceReport? = null,
    val branches: List<Branch> = emptyList(),
    val selectedBranchId: String? = null,
    val asOfDate: String? = null,
    val errorMessage: String? = null
)

class TrialBalanceViewModel(
    private val financeRepository: FinanceRepository,
    private val salesRepository: SalesRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrialBalanceUiState())
    val uiState: StateFlow<TrialBalanceUiState> = _uiState.asStateFlow()

    init {
        loadBranches()
        loadTrialBalance()
    }

    fun loadBranches() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            salesRepository.getBranches(orgId).onSuccess { list ->
                _uiState.update { it.copy(branches = list) }
            }
        }
    }

    fun loadTrialBalance() {
        val orgId = secureStorage.getActiveOrganizationId() ?: run {
            _uiState.update { it.copy(errorMessage = "No active organization selected.") }
            return
        }

        val state = _uiState.value
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            financeRepository.getTrialBalance(
                organizationId = orgId,
                asOfDate = state.asOfDate,
                branchId = state.selectedBranchId
            ).onSuccess { report ->
                _uiState.update { it.copy(isLoading = false, report = report) }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Failed to load Trial Balance") }
            }
        }
    }

    fun onBranchSelected(branchId: String?) {
        _uiState.update { it.copy(selectedBranchId = branchId) }
        loadTrialBalance()
    }

    fun onAsOfDateChanged(date: String?) {
        _uiState.update { it.copy(asOfDate = date) }
        loadTrialBalance()
    }

    class Factory(
        private val financeRepository: FinanceRepository,
        private val salesRepository: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TrialBalanceViewModel(financeRepository, salesRepository, secureStorage) as T
        }
    }
}
