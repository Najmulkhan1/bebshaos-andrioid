package com.bebshaos.app.ui.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.PurchaseDetail
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PurchaseDetailUiState(
    val isLoading: Boolean = false,
    val purchase: PurchaseDetail? = null,
    val errorMessage: String? = null,
    val message: String? = null,
    val isWorking: Boolean = false,
    val isCancelDialogVisible: Boolean = false
)

class PurchaseDetailViewModel(
    private val purchaseId: String,
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(PurchaseDetailUiState())
    val uiState: StateFlow<PurchaseDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            operationsRepository.getPurchaseDetail(orgId, purchaseId)
                .onSuccess { p -> _uiState.update { it.copy(isLoading = false, purchase = p) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun showCancelDialog() = _uiState.update { it.copy(isCancelDialogVisible = true) }
    fun dismissCancelDialog() = _uiState.update { it.copy(isCancelDialogVisible = false) }

    fun cancelPurchase(reason: String) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            operationsRepository.cancelPurchase(orgId, purchaseId, reason)
                .onSuccess {
                    _uiState.update { it.copy(isWorking = false, isCancelDialogVisible = false, message = "ক্রয় বাতিল হয়েছে") }
                    load()
                }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, isCancelDialogVisible = false, message = e.message) } }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val purchaseId: String,
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            PurchaseDetailViewModel(purchaseId, operationsRepository, secureStorage) as T
    }
}
