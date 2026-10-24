package com.bebshaos.app.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Category
import com.bebshaos.app.domain.model.InventoryItem
import com.bebshaos.app.domain.model.InventoryMovement
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class InventoryTab {
    CURRENT_STOCK,
    MOVEMENT_LOG
}

enum class StockFilter {
    ALL,
    IN_STOCK,
    LOW_STOCK,
    OUT_OF_STOCK
}

data class InventoryUiState(
    val isLoading: Boolean = false,
    val items: List<InventoryItem> = emptyList(),
    val movements: List<InventoryMovement> = emptyList(),
    val allProducts: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val branches: List<Branch> = emptyList(),
    val selectedBranch: Branch? = null,
    val selectedBranchName: String = "Main Branch",
    val searchQuery: String = "",
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isAdjusting: Boolean = false,
    val selectedTab: InventoryTab = InventoryTab.CURRENT_STOCK,
    val selectedCategory: String? = null,
    val stockFilter: StockFilter = StockFilter.ALL,
    val selectedSort: String = "নাম (A-Z)",
    val isGridView: Boolean = false,
    val totalProductCount: Int = 0,
    val inStockCount: Int = 0,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0,
    val totalStockQuantity: Double = 0.0
)

class InventoryViewModel(
    private val masterDataRepository: MasterDataRepository,
    private val salesRepository: SalesRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(InventoryUiState())
    val uiState: StateFlow<InventoryUiState> = _uiState.asStateFlow()

    init {
        loadBranches()
        loadAllProducts()
        loadCategories()
        loadMovements()
    }

    fun loadBranches() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            salesRepository.getBranches(orgId).onSuccess { branches ->
                if (branches.isNotEmpty()) {
                    _uiState.update { current ->
                        val defaultBranch = current.selectedBranch ?: branches.find { it.isDefault } ?: branches.firstOrNull()
                        current.copy(
                            branches = branches,
                            selectedBranch = defaultBranch,
                            selectedBranchName = defaultBranch?.name ?: "Main Branch"
                        )
                    }
                    loadInventory()
                }
            }
        }
    }

    fun selectBranch(branch: Branch) {
        _uiState.update { it.copy(selectedBranch = branch, selectedBranchName = branch.name) }
        loadInventory()
    }

    fun loadAllProducts() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            masterDataRepository.observeProducts(orgId).collect { prods ->
                _uiState.update { it.copy(allProducts = prods) }
                // Refresh inventory view when products change
                loadInventory()
            }
        }
    }

    fun loadCategories() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            masterDataRepository.observeCategories(orgId).collect { cats ->
                _uiState.update { it.copy(categories = cats) }
            }
        }
    }

    fun loadInventory() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val currentBranch = _uiState.value.selectedBranch ?: _uiState.value.branches.firstOrNull()
            val result = masterDataRepository.getInventory(
                organizationId = orgId,
                branchId = currentBranch?.id,
                search = _uiState.value.searchQuery.ifBlank { null }
            )
            result.onSuccess { list ->
                val allProds = _uiState.value.allProducts
                val remoteByProductId = list.associateBy { it.productId }
                val defaultBranchId = currentBranch?.id ?: ""
                val defaultBranchName = currentBranch?.name ?: _uiState.value.selectedBranchName

                // Real stock representation:
                // If a product is not yet in the remote Inventory table, its physical stock is 0.0 (NO fake multipliers!)
                val effectiveItems = if (allProds.isNotEmpty()) {
                    allProds.map { p ->
                        val remote = remoteByProductId[p.id]
                        if (remote != null) {
                            remote.copy(
                                barcode = remote.barcode ?: p.barcode,
                                productName = p.name,
                                sku = p.sku ?: remote.sku,
                                branchId = if (remote.branchId.isNotBlank() && remote.branchId != "main") remote.branchId else defaultBranchId,
                                branchName = remote.branchName ?: defaultBranchName,
                                sellingPrice = if (remote.sellingPrice > 0.0) remote.sellingPrice else p.sellingPrice,
                                categoryName = remote.categoryName ?: p.categoryName
                            )
                        } else {
                            InventoryItem(
                                id = "inv-${p.id}",
                                productId = p.id,
                                productName = p.name,
                                sku = p.sku ?: "SKU-${p.id.take(6).uppercase()}",
                                barcode = p.barcode,
                                branchId = defaultBranchId,
                                branchName = defaultBranchName,
                                quantity = 0.0,
                                unit = p.unit.ifBlank { "pcs" },
                                minStock = p.minStock.coerceAtLeast(5),
                                sellingPrice = p.sellingPrice,
                                categoryName = p.categoryName
                            )
                        }
                    }
                } else {
                    list
                }

                val totalProducts = effectiveItems.size
                val totalQty = effectiveItems.sumOf { it.quantity }
                val inStock = effectiveItems.count { it.quantity > it.minStock }
                val lowStock = effectiveItems.count { it.quantity > 0 && it.quantity <= it.minStock }
                val outOfStock = effectiveItems.count { it.quantity <= 0 }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        items = effectiveItems,
                        totalProductCount = totalProducts,
                        inStockCount = inStock,
                        lowStockCount = lowStock,
                        outOfStockCount = outOfStock,
                        totalStockQuantity = totalQty
                    )
                }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
            }
        }
    }

    fun loadMovements() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            val result = masterDataRepository.getInventoryMovements(organizationId = orgId)
            result.onSuccess { mvList ->
                _uiState.update { it.copy(movements = mvList) }
            }
        }
    }

    fun selectCategory(category: String?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setStockFilter(filter: StockFilter) {
        _uiState.update { it.copy(stockFilter = filter) }
    }

    fun setSort(sort: String) {
        _uiState.update { it.copy(selectedSort = sort) }
    }

    fun toggleViewMode() {
        _uiState.update { it.copy(isGridView = !it.isGridView) }
    }

    fun onSearchChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        loadInventory()
    }

    fun adjustStock(productId: String, branchId: String?, quantity: Double, reason: String?) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdjusting = true, errorMessage = null, successMessage = null) }
            var targetBranchId = if (!branchId.isNullOrBlank() && branchId != "main") {
                branchId
            } else {
                _uiState.value.selectedBranch?.id ?: _uiState.value.branches.firstOrNull()?.id ?: ""
            }

            if (targetBranchId.isBlank()) {
                val branchRes = salesRepository.getBranches(orgId)
                val resolved = branchRes.getOrNull()?.find { it.isDefault } ?: branchRes.getOrNull()?.firstOrNull()
                if (resolved != null) {
                    targetBranchId = resolved.id
                    _uiState.update { it.copy(branches = branchRes.getOrDefault(emptyList()), selectedBranch = resolved) }
                } else {
                    _uiState.update { it.copy(isAdjusting = false, errorMessage = "শাখা পাওয়া যায়নি, দয়া করে পুনরায় চেষ্টা করুন") }
                    return@launch
                }
            }

            val result = masterDataRepository.adjustInventory(orgId, productId, targetBranchId, quantity, reason)
            result.onSuccess {
                _uiState.update { it.copy(isAdjusting = false, successMessage = "স্টক সফলভাবে আপডেট করা হয়েছে") }
                loadInventory()
                loadMovements()
            }.onFailure { error ->
                _uiState.update { it.copy(isAdjusting = false, errorMessage = error.message ?: "স্টক আপডেট করতে ব্যর্থ হয়েছে") }
            }
        }
    }

    fun stockIn(productId: String, branchId: String?, quantity: Double, note: String?) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAdjusting = true, errorMessage = null, successMessage = null) }
            var targetBranchId = if (!branchId.isNullOrBlank() && branchId != "main") {
                branchId
            } else {
                _uiState.value.selectedBranch?.id ?: _uiState.value.branches.firstOrNull()?.id ?: ""
            }

            if (targetBranchId.isBlank()) {
                val branchRes = salesRepository.getBranches(orgId)
                val resolved = branchRes.getOrNull()?.find { it.isDefault } ?: branchRes.getOrNull()?.firstOrNull()
                if (resolved != null) {
                    targetBranchId = resolved.id
                    _uiState.update { it.copy(branches = branchRes.getOrDefault(emptyList()), selectedBranch = resolved) }
                } else {
                    _uiState.update { it.copy(isAdjusting = false, errorMessage = "শাখা পাওয়া যায়নি, দয়া করে পুনরায় চেষ্টা করুন") }
                    return@launch
                }
            }

            val result = masterDataRepository.stockIn(orgId, productId, targetBranchId, quantity, note)
            result.onSuccess {
                _uiState.update { it.copy(isAdjusting = false, successMessage = "স্টক সফলভাবে যোগ করা হয়েছে") }
                loadInventory()
                loadMovements()
            }.onFailure { error ->
                _uiState.update { it.copy(isAdjusting = false, errorMessage = error.message ?: "স্টক যোগ করতে ব্যর্থ হয়েছে") }
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }

    class Factory(
        private val masterDataRepository: MasterDataRepository,
        private val salesRepository: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InventoryViewModel(masterDataRepository, salesRepository, secureStorage) as T
        }
    }
}
