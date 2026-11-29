package com.bebshaos.app.ui.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.CatalogItem
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProductArchiveTab(val status: String, val label: String) {
    ACTIVE("ACTIVE", "সক্রিয়"),
    ARCHIVED("DISCONTINUED", "আর্কাইভ")
}

data class ProductArchiveUiState(
    val tab: ProductArchiveTab = ProductArchiveTab.ACTIVE,
    val search: String = "",
    val isLoading: Boolean = false,
    val products: List<CatalogItem> = emptyList(),
    val errorMessage: String? = null,
    val message: String? = null,
    val workingProductId: String? = null,
    val pendingAction: CatalogItem? = null
)

class ProductArchiveViewModel(
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductArchiveUiState())
    val uiState: StateFlow<ProductArchiveUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val state = _uiState.value
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            operationsRepository.getProductsByStatus(state.tab.status, state.search)
                .onSuccess { list -> _uiState.update { it.copy(isLoading = false, products = list) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun selectTab(tab: ProductArchiveTab) {
        _uiState.update { it.copy(tab = tab, products = emptyList()) }
        load()
    }

    fun onSearchChange(text: String) {
        _uiState.update { it.copy(search = text) }
        load()
    }

    fun requestToggle(product: CatalogItem) = _uiState.update { it.copy(pendingAction = product) }
    fun dismissToggle() = _uiState.update { it.copy(pendingAction = null) }

    /** Archives the product on the Active tab and restores it on the Archived tab. */
    fun confirmToggle() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val product = _uiState.value.pendingAction ?: return
        val archiving = _uiState.value.tab == ProductArchiveTab.ACTIVE
        _uiState.update { it.copy(workingProductId = product.id) }
        viewModelScope.launch {
            val result = if (archiving) {
                operationsRepository.archiveProduct(orgId, product.id)
            } else {
                operationsRepository.restoreProduct(orgId, product.id)
            }
            result.onSuccess {
                _uiState.update { s ->
                    s.copy(
                        workingProductId = null,
                        pendingAction = null,
                        products = s.products.filterNot { it.id == product.id },
                        message = if (archiving) "${product.name} আর্কাইভ হয়েছে" else "${product.name} আবার সক্রিয় হয়েছে"
                    )
                }
            }.onFailure { e ->
                _uiState.update { it.copy(workingProductId = null, pendingAction = null, message = e.message) }
            }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ProductArchiveViewModel(operationsRepository, secureStorage) as T
    }
}
