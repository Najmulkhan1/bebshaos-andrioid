package com.bebshaos.app.ui.organization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.domain.model.Organization
import com.bebshaos.app.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrganizationSelectUiState(
    val organizations: List<Organization> = emptyList(),
    val activeOrganization: Organization? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isOrganizationSelected: Boolean = false,
    val newStoreName: String = "",
    val newStoreBusinessType: String = com.bebshaos.app.domain.model.BusinessTypes.RETAIL,
    val isCreatingStore: Boolean = false,
    val createStoreError: String? = null,
    val isLoggedOut: Boolean = false
)

class OrganizationSelectViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrganizationSelectUiState())
    val uiState: StateFlow<OrganizationSelectUiState> = _uiState.asStateFlow()

    init {
        loadOrganizations()
    }

    fun loadOrganizations() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.fetchOrganizations()
            result.fold(
                onSuccess = { list ->
                    val activeOrg = authRepository.activeOrganizationState.value
                    _uiState.update {
                        it.copy(
                            organizations = list,
                            activeOrganization = activeOrg,
                            isLoading = false
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Failed to load organizations"
                        )
                    }
                }
            )
        }
    }

    fun selectOrganization(organization: Organization) {
        viewModelScope.launch {
            authRepository.selectOrganization(organization)
            _uiState.update {
                it.copy(
                    activeOrganization = organization,
                    isOrganizationSelected = true
                )
            }
        }
    }

    fun onNewStoreNameChange(value: String) {
        _uiState.update { it.copy(newStoreName = value, createStoreError = null) }
    }

    /** First-time users (e.g. a new Google sign-in) have no organization yet; let them create one here. */
    fun onNewStoreBusinessTypeChange(value: String) {
        _uiState.update { it.copy(newStoreBusinessType = value) }
    }

    fun createStore() {
        val name = _uiState.value.newStoreName.trim()
        if (name.length < 2) {
            _uiState.update { it.copy(createStoreError = "দোকানের নাম কমপক্ষে ২ অক্ষরের হতে হবে") }
            return
        }
        if (_uiState.value.isCreatingStore) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingStore = true, createStoreError = null) }
            authRepository.createOrganization(name, _uiState.value.newStoreBusinessType)
                .onSuccess { org ->
                    _uiState.update {
                        it.copy(
                            isCreatingStore = false,
                            organizations = listOf(org),
                            activeOrganization = org,
                            isOrganizationSelected = true
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isCreatingStore = false,
                            createStoreError = e.localizedMessage ?: "দোকান তৈরি করা যায়নি"
                        )
                    }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _uiState.update { it.copy(isLoggedOut = true) }
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OrganizationSelectViewModel(authRepository) as T
        }
    }
}
