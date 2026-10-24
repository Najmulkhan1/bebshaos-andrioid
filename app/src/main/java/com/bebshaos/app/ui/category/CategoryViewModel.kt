package com.bebshaos.app.ui.category

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Category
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

data class CategoryUiState(
    val searchQuery: String = "",
    val isRefreshing: Boolean = false,
    val isAddCategoryDialogVisible: Boolean = false,
    val isSavingCategory: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val newCategoryName: String = "",
    val newCategoryDescription: String = ""
)

class CategoryViewModel(
    private val masterDataRepository: MasterDataRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(CategoryUiState())
    val uiState: StateFlow<CategoryUiState> = _uiState.asStateFlow()

    private val activeOrgId: String
        get() = secureStorage.getActiveOrganizationId().orEmpty()

    @OptIn(ExperimentalCoroutinesApi::class)
    val categories: StateFlow<List<Category>> = _uiState
        .flatMapLatest { state ->
            val orgId = activeOrgId
            if (orgId.isBlank()) flowOf(emptyList())
            else masterDataRepository.observeCategories(orgId, state.searchQuery)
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
            val result = masterDataRepository.refreshCategories(orgId)
            result.onFailure { error ->
                if (!isBackground) {
                    _uiState.update { it.copy(errorMessage = error.localizedMessage ?: "Failed to refresh categories") }
                }
            }
            if (!isBackground) {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun showAddCategoryDialog() {
        _uiState.update {
            it.copy(
                isAddCategoryDialogVisible = true,
                errorMessage = null,
                successMessage = null,
                newCategoryName = "",
                newCategoryDescription = ""
            )
        }
    }

    fun dismissAddCategoryDialog() {
        _uiState.update { it.copy(isAddCategoryDialogVisible = false) }
    }

    fun onCategoryFieldChanged(
        name: String? = null,
        description: String? = null
    ) {
        _uiState.update { state ->
            state.copy(
                newCategoryName = name ?: state.newCategoryName,
                newCategoryDescription = description ?: state.newCategoryDescription
            )
        }
    }

    fun saveCategory() {
        val state = _uiState.value
        if (state.newCategoryName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Category name is required.") }
            return
        }

        val orgId = activeOrgId
        if (orgId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "No active organization.") }
            return
        }

        _uiState.update { it.copy(isSavingCategory = true, errorMessage = null) }
        viewModelScope.launch {
            val result = masterDataRepository.createCategory(
                organizationId = orgId,
                name = state.newCategoryName.trim(),
                description = state.newCategoryDescription.trim().ifBlank { null }
            )

            result.onSuccess { cat ->
                _uiState.update {
                    it.copy(
                        isSavingCategory = false,
                        isAddCategoryDialogVisible = false,
                        successMessage = "Category \"${cat.name}\" created successfully!"
                    )
                }
                refresh(isBackground = true)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSavingCategory = false,
                        errorMessage = error.localizedMessage ?: "Failed to create category"
                    )
                }
            }
        }
    }

    fun clearSuccessMessage() {
        _uiState.update { it.copy(successMessage = null) }
    }

    fun clearErrorMessage() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    class Factory(
        private val masterDataRepository: MasterDataRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CategoryViewModel(masterDataRepository, secureStorage) as T
        }
    }
}
