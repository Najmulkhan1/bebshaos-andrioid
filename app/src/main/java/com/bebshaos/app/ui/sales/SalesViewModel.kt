package com.bebshaos.app.ui.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SalesUiState(
    val isLoading: Boolean = false,
    val sales: List<SaleRecord> = emptyList(),
    val branches: List<Branch> = emptyList(),
    val selectedBranchId: String? = null,
    val selectedStatus: String? = null,
    val searchQuery: String = "",
    val errorMessage: String? = null
)

class SalesViewModel(
    private val salesRepository: SalesRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(SalesUiState())
    val uiState: StateFlow<SalesUiState> = _uiState.asStateFlow()

    init {
        loadBranches()
        loadSales()
    }

    fun loadBranches() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            salesRepository.getBranches(orgId).onSuccess { list ->
                _uiState.update { it.copy(branches = list) }
            }
        }
    }

    fun loadSales() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = salesRepository.getSales(
                organizationId = orgId,
                search = _uiState.value.searchQuery.ifBlank { null },
                branchId = _uiState.value.selectedBranchId,
                status = _uiState.value.selectedStatus
            )
            result.onSuccess { list ->
                _uiState.update { it.copy(isLoading = false, sales = list) }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
            }
        }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        loadSales()
    }

    fun onBranchFilterSelect(branchId: String?) {
        _uiState.update { it.copy(selectedBranchId = branchId) }
        loadSales()
    }

    fun onStatusFilterSelect(status: String?) {
        _uiState.update { it.copy(selectedStatus = status) }
        loadSales()
    }

    class Factory(
        private val salesRepository: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SalesViewModel(salesRepository, secureStorage) as T
        }
    }
}
