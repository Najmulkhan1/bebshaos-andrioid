package com.bebshaos.app.ui.supplier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Supplier
import com.bebshaos.app.domain.repository.FinanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class SupplierListUiState(
    val isLoading: Boolean = false,
    val suppliers: List<Supplier> = emptyList(),
    val searchQuery: String = "",
    val errorMessage: String? = null,
    val isAddSupplierDialogVisible: Boolean = false,
    val isSavingSupplier: Boolean = false,
    val newSupplierName: String = "",
    val newSupplierPhone: String = "",
    val newSupplierEmail: String = "",
    val newSupplierContactPerson: String = "",
    val newSupplierAddress: String = "",
    val newSupplierOpeningBalance: String = "0"
)

class SupplierViewModel(
    private val financeRepository: FinanceRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupplierListUiState())
    val uiState: StateFlow<SupplierListUiState> = _uiState.asStateFlow()

    init {
        loadSuppliers()
    }

    fun loadSuppliers() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            financeRepository.getSuppliers(
                organizationId = orgId,
                search = _uiState.value.searchQuery.ifBlank { null }
            ).onSuccess { list ->
                _uiState.update { it.copy(isLoading = false, suppliers = list) }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Failed to load suppliers") }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        loadSuppliers()
    }

    fun showAddSupplierDialog() {
        _uiState.update {
            it.copy(
                isAddSupplierDialogVisible = true,
                newSupplierName = "",
                newSupplierPhone = "",
                newSupplierEmail = "",
                newSupplierContactPerson = "",
                newSupplierAddress = "",
                newSupplierOpeningBalance = "0"
            )
        }
    }

    fun dismissAddSupplierDialog() {
        _uiState.update { it.copy(isAddSupplierDialogVisible = false) }
    }

    fun onSupplierFieldChanged(
        name: String? = null,
        phone: String? = null,
        email: String? = null,
        contactPerson: String? = null,
        address: String? = null,
        openingBalance: String? = null
    ) {
        _uiState.update { state ->
            state.copy(
                newSupplierName = name ?: state.newSupplierName,
                newSupplierPhone = phone ?: state.newSupplierPhone,
                newSupplierEmail = email ?: state.newSupplierEmail,
                newSupplierContactPerson = contactPerson ?: state.newSupplierContactPerson,
                newSupplierAddress = address ?: state.newSupplierAddress,
                newSupplierOpeningBalance = openingBalance ?: state.newSupplierOpeningBalance
            )
        }
    }

    fun saveSupplier() {
        val state = _uiState.value
        if (state.newSupplierName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Supplier name is required.") }
            return
        }

        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val openingBal = state.newSupplierOpeningBalance.toDoubleOrNull() ?: 0.0

        _uiState.update { it.copy(isSavingSupplier = true, errorMessage = null) }
        viewModelScope.launch {
            financeRepository.createSupplier(
                organizationId = orgId,
                name = state.newSupplierName.trim(),
                phone = state.newSupplierPhone.ifBlank { null },
                email = state.newSupplierEmail.ifBlank { null },
                contactPerson = state.newSupplierContactPerson.ifBlank { null },
                address = state.newSupplierAddress.ifBlank { null },
                openingBalance = BigDecimal.valueOf(openingBal),
                notes = null
            ).onSuccess {
                _uiState.update { it.copy(isSavingSupplier = false, isAddSupplierDialogVisible = false) }
                loadSuppliers()
            }.onFailure { err ->
                _uiState.update { it.copy(isSavingSupplier = false, errorMessage = err.message ?: "Failed to save supplier") }
            }
        }
    }

    class Factory(
        private val financeRepository: FinanceRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SupplierViewModel(financeRepository, secureStorage) as T
        }
    }
}
