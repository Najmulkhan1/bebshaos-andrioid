package com.bebshaos.app.ui.supplier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.PurchaseDetail
import com.bebshaos.app.domain.model.SupplierKhata
import com.bebshaos.app.domain.model.SupplierProfile
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SupplierEditForm(
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val contactPerson: String = "",
    val address: String = "",
    val notes: String = ""
)

data class SupplierDetailUiState(
    val isLoading: Boolean = false,
    val supplier: SupplierProfile? = null,
    val khata: SupplierKhata? = null,
    val purchases: List<PurchaseDetail> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null,
    val isWorking: Boolean = false,
    val editForm: SupplierEditForm? = null,
    val isArchiveDialogVisible: Boolean = false
)

class SupplierDetailViewModel(
    private val supplierId: String,
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupplierDetailUiState())
    val uiState: StateFlow<SupplierDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val khata = async { operationsRepository.getSupplierKhata(orgId, supplierId) }
            val purchases = async { operationsRepository.getSupplierPurchases(orgId, supplierId) }
            operationsRepository.getSupplier(orgId, supplierId)
                .onSuccess { supplier ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            supplier = supplier,
                            khata = khata.await().getOrNull(),
                            purchases = purchases.await().getOrDefault(emptyList())
                        )
                    }
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun startEditing() {
        val s = _uiState.value.supplier ?: return
        _uiState.update {
            it.copy(
                editForm = SupplierEditForm(
                    name = s.name,
                    phone = s.phone.orEmpty(),
                    email = s.email.orEmpty(),
                    contactPerson = s.contactPerson.orEmpty(),
                    address = s.address.orEmpty(),
                    notes = s.notes.orEmpty()
                )
            )
        }
    }

    fun onEditFormChange(form: SupplierEditForm) = _uiState.update { it.copy(editForm = form) }
    fun cancelEditing() = _uiState.update { it.copy(editForm = null) }

    fun saveEdits() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val form = _uiState.value.editForm ?: return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            operationsRepository.updateSupplier(
                orgId, supplierId, form.name, form.phone, form.email, form.contactPerson, form.address, form.notes
            ).onSuccess { updated ->
                _uiState.update { it.copy(isWorking = false, editForm = null, supplier = updated, message = "সাপ্লায়ারের তথ্য সংরক্ষণ হয়েছে") }
            }.onFailure { e ->
                _uiState.update { it.copy(isWorking = false, message = e.message) }
            }
        }
    }

    fun showArchiveDialog() = _uiState.update { it.copy(isArchiveDialogVisible = true) }
    fun dismissArchiveDialog() = _uiState.update { it.copy(isArchiveDialogVisible = false) }

    /** Archives an active supplier, or restores an archived one. */
    fun toggleArchive() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val supplier = _uiState.value.supplier ?: return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val result = if (supplier.isArchived) {
                operationsRepository.restoreSupplier(orgId, supplierId)
            } else {
                operationsRepository.archiveSupplier(orgId, supplierId)
            }
            result.onSuccess {
                val msg = if (supplier.isArchived) "সাপ্লায়ার আবার সক্রিয় হয়েছে" else "সাপ্লায়ার আর্কাইভ হয়েছে"
                _uiState.update { it.copy(isWorking = false, isArchiveDialogVisible = false, message = msg) }
                load()
            }.onFailure { e ->
                _uiState.update { it.copy(isWorking = false, isArchiveDialogVisible = false, message = e.message) }
            }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val supplierId: String,
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SupplierDetailViewModel(supplierId, operationsRepository, secureStorage) as T
    }
}
