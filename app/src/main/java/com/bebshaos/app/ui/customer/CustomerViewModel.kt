package com.bebshaos.app.ui.customer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.repository.MasterDataRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomerUiState(
    val searchQuery: String = "",
    val isRefreshing: Boolean = false,
    val isAddCustomerDialogVisible: Boolean = false,
    val isSavingCustomer: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val newCustomerName: String = "",
    val newCustomerPhone: String = "",
    val newCustomerEmail: String = "",
    val newCustomerNotes: String = "",
    val newCustomerCreditLimit: String = "0",
    val newCustomerOpeningBalance: String = "0"
)

class CustomerViewModel(
    private val masterDataRepository: MasterDataRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerUiState())
    val uiState: StateFlow<CustomerUiState> = _uiState.asStateFlow()

    private val activeOrgId: String
        get() = secureStorage.getActiveOrganizationId().orEmpty()

    @OptIn(ExperimentalCoroutinesApi::class)
    val customers: StateFlow<List<Customer>> = _uiState
        .flatMapLatest { state ->
            val orgId = activeOrgId
            if (orgId.isBlank()) flowOf(emptyList())
            else masterDataRepository.observeCustomers(orgId, searchQuery = state.searchQuery)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        refresh()
    }

    fun onSearchQueryChanged(newQuery: String) {
        _uiState.update { it.copy(searchQuery = newQuery) }
    }

    fun refresh(isBackground: Boolean = false) {
        val orgId = activeOrgId
        if (orgId.isBlank()) return

        viewModelScope.launch {
            if (!isBackground) {
                _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            }
            val result = masterDataRepository.refreshCustomers(orgId)
            result.onFailure { error ->
                if (!isBackground) {
                    _uiState.update { it.copy(errorMessage = error.localizedMessage ?: "Failed to refresh customers") }
                }
            }
            if (!isBackground) {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun showAddCustomerDialog() {
        _uiState.update {
            it.copy(
                isAddCustomerDialogVisible = true,
                errorMessage = null,
                successMessage = null,
                newCustomerName = "",
                newCustomerPhone = "",
                newCustomerEmail = "",
                newCustomerNotes = "",
                newCustomerCreditLimit = "0",
                newCustomerOpeningBalance = "0"
            )
        }
    }

    fun dismissAddCustomerDialog() {
        _uiState.update { it.copy(isAddCustomerDialogVisible = false) }
    }

    fun onCustomerFieldChanged(
        name: String? = null,
        phone: String? = null,
        email: String? = null,
        notes: String? = null,
        creditLimit: String? = null,
        openingBalance: String? = null
    ) {
        _uiState.update { state ->
            state.copy(
                newCustomerName = name ?: state.newCustomerName,
                newCustomerPhone = phone ?: state.newCustomerPhone,
                newCustomerEmail = email ?: state.newCustomerEmail,
                newCustomerNotes = notes ?: state.newCustomerNotes,
                newCustomerCreditLimit = creditLimit ?: state.newCustomerCreditLimit,
                newCustomerOpeningBalance = openingBalance ?: state.newCustomerOpeningBalance
            )
        }
    }

    fun saveCustomer() {
        val state = _uiState.value
        if (state.newCustomerName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Customer name is required.") }
            return
        }

        val orgId = activeOrgId
        if (orgId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "No active organization.") }
            return
        }

        val creditLimit = state.newCustomerCreditLimit.toDoubleOrNull() ?: 0.0
        val openingBalance = state.newCustomerOpeningBalance.toDoubleOrNull() ?: 0.0

        _uiState.update { it.copy(isSavingCustomer = true, errorMessage = null) }
        viewModelScope.launch {
            val result = masterDataRepository.createCustomer(
                organizationId = orgId,
                name = state.newCustomerName.trim(),
                phone = state.newCustomerPhone.trim().ifBlank { null },
                email = state.newCustomerEmail.trim().ifBlank { null },
                notes = state.newCustomerNotes.trim().ifBlank { null },
                creditLimit = creditLimit,
                openingBalance = openingBalance
            )

            result.onSuccess { customer ->
                _uiState.update {
                    it.copy(
                        isSavingCustomer = false,
                        isAddCustomerDialogVisible = false,
                        successMessage = "Customer \"${customer.name}\" created successfully!"
                    )
                }
                refresh(isBackground = true)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSavingCustomer = false,
                        errorMessage = error.localizedMessage ?: "Failed to create customer"
                    )
                }
            }
        }
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    class Factory(
        private val masterDataRepository: MasterDataRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CustomerViewModel(masterDataRepository, secureStorage) as T
        }
    }
}
