package com.bebshaos.app.ui.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Category
import com.bebshaos.app.domain.model.Product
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

data class ProductUiState(
    val searchQuery: String = "",
    val isRefreshing: Boolean = false,
    val isLoadingCategories: Boolean = false,
    val isAddProductDialogVisible: Boolean = false,
    val editingProductId: String? = null,
    val isSavingProduct: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val categories: List<Category> = emptyList(),
    /** Real on-hand quantity per product (summed over branches); missing = no stock record = 0. */
    val stockByProductId: Map<String, Double> = emptyMap(),
    // Form fields
    val newProductName: String = "",
    val newProductSku: String = "",
    val newProductBarcode: String = "",
    val newProductBrand: String = "",
    val newProductUnit: String = "pcs",
    val newProductPurchasePrice: String = "",
    val newProductSellingPrice: String = "",
    val newProductTaxRate: String = "0",
    val newProductMinStock: String = "0",
    val newProductStatus: String = "ACTIVE",
    val selectedCategoryId: String? = null
)

class ProductViewModel(
    private val masterDataRepository: MasterDataRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductUiState())
    val uiState: StateFlow<ProductUiState> = _uiState.asStateFlow()

    private val activeOrgId: String
        get() = secureStorage.getActiveOrganizationId().orEmpty()

    @OptIn(ExperimentalCoroutinesApi::class)
    val products: StateFlow<List<Product>> = _uiState
        .flatMapLatest { state ->
            val orgId = activeOrgId
            if (orgId.isBlank()) flowOf(emptyList())
            else masterDataRepository.observeProducts(orgId, searchQuery = state.searchQuery)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        refresh()
        loadCategories()
    }

    fun onSearchQueryChanged(newQuery: String) {
        _uiState.update { it.copy(searchQuery = newQuery) }
    }

    fun loadCategories() {
        val orgId = activeOrgId
        if (orgId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCategories = true) }
            masterDataRepository.observeCategories(orgId).collect { categories ->
                _uiState.update { it.copy(categories = categories, isLoadingCategories = false) }
            }
        }
    }

    fun refresh(isBackground: Boolean = false) {
        val orgId = activeOrgId
        if (orgId.isBlank()) return

        viewModelScope.launch {
            if (!isBackground) {
                _uiState.update { it.copy(isRefreshing = true, errorMessage = null) }
            }
            val result = masterDataRepository.refreshProducts(orgId)
            result.onFailure { error ->
                if (!isBackground) {
                    _uiState.update { it.copy(errorMessage = error.localizedMessage ?: "Failed to refresh products") }
                }
            }
            masterDataRepository.getInventory(organizationId = orgId).onSuccess { items ->
                val stock = items.groupBy { it.productId }.mapValues { (_, rows) -> rows.sumOf { it.quantity } }
                _uiState.update { it.copy(stockByProductId = stock) }
            }
            if (!isBackground) {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun showAddProductDialog(initialBarcode: String? = null) {
        val barcodeVal = initialBarcode?.trim().orEmpty()
        val defaultSku = if (barcodeVal.isNotEmpty()) "SKU-${barcodeVal.takeLast(6).uppercase()}" else ""
        _uiState.update {
            it.copy(
                isAddProductDialogVisible = true,
                editingProductId = null,
                errorMessage = null,
                successMessage = null,
                newProductName = "",
                newProductSku = defaultSku,
                newProductBarcode = barcodeVal,
                newProductBrand = "",
                newProductUnit = "pcs",
                newProductPurchasePrice = "",
                newProductSellingPrice = "",
                newProductTaxRate = "0",
                newProductMinStock = "0",
                newProductStatus = "ACTIVE",
                selectedCategoryId = null
            )
        }
    }

    fun showEditProductDialog(product: Product) {
        fun formatNumber(value: Double): String {
            return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
        }
        _uiState.update {
            it.copy(
                isAddProductDialogVisible = true,
                editingProductId = product.id,
                errorMessage = null,
                successMessage = null,
                newProductName = product.name,
                newProductSku = product.sku.orEmpty(),
                newProductBarcode = product.barcode.orEmpty(),
                newProductBrand = product.brand.orEmpty(),
                newProductUnit = product.unit.ifBlank { "pcs" },
                newProductPurchasePrice = if (product.purchasePrice == 0.0) "" else formatNumber(product.purchasePrice),
                newProductSellingPrice = if (product.sellingPrice == 0.0) "" else formatNumber(product.sellingPrice),
                newProductTaxRate = formatNumber(product.taxRate),
                newProductMinStock = product.minStock.toString(),
                newProductStatus = product.status.ifBlank { "ACTIVE" },
                selectedCategoryId = product.categoryId
            )
        }
    }

    fun dismissAddProductDialog() {
        _uiState.update { it.copy(isAddProductDialogVisible = false, editingProductId = null) }
    }

    fun onProductFieldChanged(
        name: String? = null,
        sku: String? = null,
        barcode: String? = null,
        brand: String? = null,
        unit: String? = null,
        purchasePrice: String? = null,
        sellingPrice: String? = null,
        taxRate: String? = null,
        minStock: String? = null,
        status: String? = null,
        categoryId: String? = null
    ) {
        _uiState.update { state ->
            state.copy(
                newProductName = name ?: state.newProductName,
                newProductSku = sku ?: state.newProductSku,
                newProductBarcode = barcode ?: state.newProductBarcode,
                newProductBrand = brand ?: state.newProductBrand,
                newProductUnit = unit ?: state.newProductUnit,
                newProductPurchasePrice = purchasePrice ?: state.newProductPurchasePrice,
                newProductSellingPrice = sellingPrice ?: state.newProductSellingPrice,
                newProductTaxRate = taxRate ?: state.newProductTaxRate,
                newProductMinStock = minStock ?: state.newProductMinStock,
                newProductStatus = status ?: state.newProductStatus,
                selectedCategoryId = if (categoryId == "__CLEAR__") null else (categoryId ?: state.selectedCategoryId)
            )
        }
    }

    fun saveProduct() {
        val state = _uiState.value
        if (state.isSavingProduct) return
        if (state.newProductName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Product name is required.") }
            return
        }

        val orgId = activeOrgId
        if (orgId.isBlank()) {
            _uiState.update { it.copy(errorMessage = "No active organization.") }
            return
        }

        val purchasePrice = state.newProductPurchasePrice.toDoubleOrNull() ?: 0.0
        val sellingPrice = state.newProductSellingPrice.toDoubleOrNull() ?: 0.0
        val taxRate = state.newProductTaxRate.toDoubleOrNull() ?: 0.0
        val minStock = state.newProductMinStock.toIntOrNull() ?: 0

        val editingId = state.editingProductId
        _uiState.update { it.copy(isSavingProduct = true, errorMessage = null) }
        viewModelScope.launch {
            val result = if (editingId != null) {
                masterDataRepository.updateProduct(
                    organizationId = orgId,
                    productId = editingId,
                    name = state.newProductName.trim(),
                    categoryId = state.selectedCategoryId?.ifBlank { null },
                    sku = state.newProductSku.trim().ifBlank { null },
                    barcode = state.newProductBarcode.trim().ifBlank { null },
                    brand = state.newProductBrand.trim().ifBlank { null },
                    unit = state.newProductUnit.trim().ifBlank { "pcs" },
                    purchasePrice = purchasePrice,
                    sellingPrice = sellingPrice,
                    taxRate = taxRate,
                    minStock = minStock,
                    status = state.newProductStatus
                )
            } else {
                masterDataRepository.createProduct(
                    organizationId = orgId,
                    name = state.newProductName.trim(),
                    categoryId = state.selectedCategoryId?.ifBlank { null },
                    sku = state.newProductSku.trim().ifBlank { null },
                    barcode = state.newProductBarcode.trim().ifBlank { null },
                    brand = state.newProductBrand.trim().ifBlank { null },
                    unit = state.newProductUnit.trim().ifBlank { "pcs" },
                    purchasePrice = purchasePrice,
                    sellingPrice = sellingPrice,
                    taxRate = taxRate,
                    minStock = minStock,
                    status = state.newProductStatus
                )
            }

            result.onSuccess { product ->
                _uiState.update {
                    it.copy(
                        isSavingProduct = false,
                        isAddProductDialogVisible = false,
                        editingProductId = null,
                        successMessage = if (editingId != null) {
                            "Product \"${product.name}\" updated successfully!"
                        } else {
                            "Product \"${product.name}\" created successfully!"
                        }
                    )
                }
                refresh(isBackground = true)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSavingProduct = false,
                        errorMessage = error.localizedMessage ?: if (editingId != null) {
                            "Failed to update product"
                        } else {
                            "Failed to create product"
                        }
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
            return ProductViewModel(masterDataRepository, secureStorage) as T
        }
    }
}
