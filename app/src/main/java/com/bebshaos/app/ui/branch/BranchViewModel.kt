package com.bebshaos.app.ui.branch

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BranchUiState(
    val isLoading: Boolean = false,
    val branches: List<Branch> = emptyList(),
    val isAddBranchDialogVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val branchNameInput: String = "",
    val branchCodeInput: String = "",
    val addressInput: String = "",
    val phoneInput: String = "",
    val emailInput: String = "",
    val isDefaultInput: Boolean = false,
    val nameError: String? = null,
    val codeError: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val editingBranch: Branch? = null,
    val editNameInput: String = "",
    val editCodeInput: String = "",
    val archiveTarget: Branch? = null,
    val isActionWorking: Boolean = false
)

class BranchViewModel(
    private val salesRepository: SalesRepository,
    private val secureStorage: SecureStorage,
    private val operationsRepository: OperationsRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(BranchUiState())
    val uiState: StateFlow<BranchUiState> = _uiState.asStateFlow()

    init {
        loadBranches()
    }

    fun loadBranches() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = salesRepository.getBranches(orgId)
            result.onSuccess { list ->
                _uiState.update { it.copy(isLoading = false, branches = list) }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
            }
        }
    }

    fun showAddBranchDialog() {
        _uiState.update {
            it.copy(
                isAddBranchDialogVisible = true,
                branchNameInput = "",
                branchCodeInput = "",
                addressInput = "",
                phoneInput = "",
                emailInput = "",
                isDefaultInput = false,
                nameError = null,
                codeError = null,
                errorMessage = null
            )
        }
    }

    fun dismissAddBranchDialog() {
        _uiState.update { it.copy(isAddBranchDialogVisible = false) }
    }

    fun onBranchNameChange(name: String) {
        _uiState.update { it.copy(branchNameInput = name, nameError = null) }
    }

    fun onBranchCodeChange(code: String) {
        _uiState.update { it.copy(branchCodeInput = code, codeError = null) }
    }

    fun onAddressChange(address: String) {
        _uiState.update { it.copy(addressInput = address) }
    }

    fun onPhoneChange(phone: String) {
        _uiState.update { it.copy(phoneInput = phone) }
    }

    fun onEmailChange(email: String) {
        _uiState.update { it.copy(emailInput = email) }
    }

    fun onDefaultChange(isDefault: Boolean) {
        _uiState.update { it.copy(isDefaultInput = isDefault) }
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    fun createBranch() {
        val state = _uiState.value
        if (state.isSubmitting) return // Duplicate submission guard

        var hasError = false
        var nameErr: String? = null
        var codeErr: String? = null

        if (state.branchNameInput.isBlank()) {
            nameErr = "শাখার নাম লিখুন"
            hasError = true
        }
        if (state.branchCodeInput.isBlank()) {
            codeErr = "শাখার কোড লিখুন"
            hasError = true
        }

        if (hasError) {
            _uiState.update { it.copy(nameError = nameErr, codeError = codeErr) }
            return
        }

        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = salesRepository.createBranch(
                organizationId = orgId,
                name = state.branchNameInput.trim(),
                code = state.branchCodeInput.trim().uppercase(),
                address = state.addressInput.trim().ifBlank { null },
                phone = state.phoneInput.trim().ifBlank { null },
                email = state.emailInput.trim().ifBlank { null },
                isDefault = state.isDefaultInput
            )
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        isAddBranchDialogVisible = false,
                        successMessage = "নতুন শাখা সফলভাবে যুক্ত হয়েছে।"
                    )
                }
                loadBranches()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = error.message ?: "শাখা তৈরি করতে ব্যর্থ হয়েছে।"
                    )
                }
            }
        }
    }

    // ─── Edit & archive (website parity) ─────────────────────────────────────

    val canManageBranches: Boolean get() = operationsRepository != null

    fun startEditBranch(branch: Branch) = _uiState.update {
        it.copy(editingBranch = branch, editNameInput = branch.name, editCodeInput = branch.code.orEmpty())
    }

    fun onEditNameChange(value: String) = _uiState.update { it.copy(editNameInput = value) }
    fun onEditCodeChange(value: String) = _uiState.update { it.copy(editCodeInput = value.uppercase()) }
    fun dismissEditBranch() = _uiState.update { it.copy(editingBranch = null) }

    fun saveBranchEdit() {
        val repo = operationsRepository ?: return
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val state = _uiState.value
        val branch = state.editingBranch ?: return
        if (state.editNameInput.isBlank()) {
            _uiState.update { it.copy(errorMessage = "শাখার নাম লাগবে") }
            return
        }
        _uiState.update { it.copy(isActionWorking = true) }
        viewModelScope.launch {
            repo.updateBranch(orgId, branch.id, state.editNameInput, state.editCodeInput, null, null)
                .onSuccess {
                    _uiState.update { it.copy(isActionWorking = false, editingBranch = null, successMessage = "শাখা আপডেট হয়েছে") }
                    loadBranches()
                }
                .onFailure { e -> _uiState.update { it.copy(isActionWorking = false, errorMessage = e.message) } }
        }
    }

    fun requestArchiveBranch(branch: Branch) {
        if (branch.isDefault) {
            _uiState.update { it.copy(errorMessage = "প্রধান শাখা বন্ধ করা যায় না। আগে অন্য শাখাকে প্রধান করুন।") }
            return
        }
        _uiState.update { it.copy(archiveTarget = branch) }
    }

    fun dismissArchiveBranch() = _uiState.update { it.copy(archiveTarget = null) }

    fun confirmArchiveBranch() {
        val repo = operationsRepository ?: return
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val branch = _uiState.value.archiveTarget ?: return
        _uiState.update { it.copy(isActionWorking = true) }
        viewModelScope.launch {
            repo.archiveBranch(orgId, branch.id)
                .onSuccess {
                    _uiState.update { it.copy(isActionWorking = false, archiveTarget = null, successMessage = "${branch.name} বন্ধ করা হয়েছে") }
                    loadBranches()
                }
                .onFailure { e -> _uiState.update { it.copy(isActionWorking = false, archiveTarget = null, errorMessage = e.message) } }
        }
    }

    class Factory(
        private val salesRepository: SalesRepository,
        private val secureStorage: SecureStorage,
        private val operationsRepository: OperationsRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BranchViewModel(salesRepository, secureStorage, operationsRepository) as T
        }
    }
}
