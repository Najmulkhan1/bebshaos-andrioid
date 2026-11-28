package com.bebshaos.app.ui.team

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Member
import com.bebshaos.app.domain.model.RoleItem
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddMemberForm(val email: String = "", val name: String = "", val roleId: String? = null)

data class TeamUiState(
    val isLoading: Boolean = false,
    val members: List<Member> = emptyList(),
    val roles: List<RoleItem> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null,
    val addForm: AddMemberForm? = null,
    val addError: String? = null,
    val isAdding: Boolean = false
)

class TeamViewModel(
    private val financeRepository: FinanceRepository,
    private val secureStorage: SecureStorage,
    private val operationsRepository: OperationsRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(TeamUiState())
    val uiState: StateFlow<TeamUiState> = _uiState.asStateFlow()

    val canAddMembers: Boolean get() = operationsRepository != null

    init {
        loadMembers()
    }

    fun loadMembers() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = financeRepository.getMembers(orgId)
            result.onSuccess { list ->
                _uiState.update { it.copy(isLoading = false, members = list) }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
            }
            operationsRepository?.getRoles(orgId)?.onSuccess { roles -> _uiState.update { it.copy(roles = roles) } }
        }
    }

    /** The owner role is not offered for invitations; the website hides it too. */
    fun assignableRoles(): List<RoleItem> = _uiState.value.roles.filterNot { it.name.equals("Owner", true) }

    fun showAddMember() = _uiState.update {
        it.copy(addForm = AddMemberForm(roleId = assignableRoles().firstOrNull()?.id), addError = null)
    }

    fun onAddFormChange(form: AddMemberForm) = _uiState.update { it.copy(addForm = form, addError = null) }
    fun dismissAddMember() = _uiState.update { it.copy(addForm = null) }

    fun submitAddMember() {
        val repo = operationsRepository ?: return
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val form = _uiState.value.addForm ?: return
        val roleId = form.roleId ?: return _uiState.update { it.copy(addError = "একটি রোল বেছে নিন") }
        _uiState.update { it.copy(isAdding = true, addError = null) }
        viewModelScope.launch {
            repo.addMember(orgId, form.email, form.name, roleId)
                .onSuccess {
                    _uiState.update { it.copy(isAdding = false, addForm = null, message = "${form.email.trim()} টিমে যোগ হয়েছে") }
                    loadMembers()
                }
                .onFailure { e -> _uiState.update { it.copy(isAdding = false, addError = e.message) } }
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
            return TeamViewModel(financeRepository, secureStorage, operationsRepository) as T
        }
    }
}
