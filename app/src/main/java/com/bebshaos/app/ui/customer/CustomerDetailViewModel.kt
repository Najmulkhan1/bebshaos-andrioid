package com.bebshaos.app.ui.customer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.SaleDetail
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class CustomerDetailUiState(
    val customerName: String = "",
    val isLoading: Boolean = false,
    val sales: List<SaleDetail> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null,
    val isWorking: Boolean = false,
    val isArchiveDialogVisible: Boolean = false,
    val isArchived: Boolean = false
) {
    val totalSales: BigDecimal get() = sales.filterNot { it.status.equals("CANCELLED", true) }
        .fold(BigDecimal.ZERO) { acc, s -> acc + s.totalAmount }
    val totalDue: BigDecimal get() = sales.filterNot { it.status.equals("CANCELLED", true) }
        .fold(BigDecimal.ZERO) { acc, s -> acc + s.dueAmount }
}

class CustomerDetailViewModel(
    private val customerId: String,
    customerName: String,
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(CustomerDetailUiState(customerName = customerName))
    val uiState: StateFlow<CustomerDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            operationsRepository.getCustomerSales(orgId, customerId)
                .onSuccess { list -> _uiState.update { it.copy(isLoading = false, sales = list) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun showArchiveDialog() = _uiState.update { it.copy(isArchiveDialogVisible = true) }
    fun dismissArchiveDialog() = _uiState.update { it.copy(isArchiveDialogVisible = false) }

    fun archive() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            operationsRepository.archiveCustomer(orgId, customerId)
                .onSuccess {
                    _uiState.update {
                        it.copy(isWorking = false, isArchiveDialogVisible = false, isArchived = true, message = "গ্রাহক আর্কাইভ হয়েছে")
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isWorking = false, isArchiveDialogVisible = false, message = e.message) }
                }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val customerId: String,
        private val customerName: String,
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CustomerDetailViewModel(customerId, customerName, operationsRepository, secureStorage) as T
    }
}
