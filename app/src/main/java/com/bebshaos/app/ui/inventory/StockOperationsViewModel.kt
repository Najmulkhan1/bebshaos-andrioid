package com.bebshaos.app.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class StockOperationMode(val label: String) {
    STOCK_OUT("স্টক আউট (নষ্ট/হারানো)"),
    TRANSFER("শাখা ট্রান্সফার")
}

data class StockLine(val productId: String, val productName: String, val quantity: Double)

data class StockOperationsUiState(
    val mode: StockOperationMode = StockOperationMode.STOCK_OUT,
    val branches: List<Branch> = emptyList(),
    val products: List<Product> = emptyList(),
    val fromBranchId: String? = null,
    val toBranchId: String? = null,
    val productSearch: String = "",
    val selectedProductId: String? = null,
    val quantityText: String = "",
    val lines: List<StockLine> = emptyList(),
    val note: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val message: String? = null
) {
    val filteredProducts: List<Product>
        get() = if (productSearch.isBlank()) products.take(30)
        else products.filter {
            it.name.contains(productSearch, true) || it.sku?.contains(productSearch, true) == true ||
                it.barcode?.contains(productSearch) == true
        }.take(30)
}

class StockOperationsViewModel(
    private val operationsRepository: OperationsRepository,
    private val masterDataRepository: MasterDataRepository,
    private val salesRepository: SalesRepository,
    private val secureStorage: SecureStorage,
    private val newIdempotencyKey: () -> String = { UUID.randomUUID().toString() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(StockOperationsUiState())
    val uiState: StateFlow<StockOperationsUiState> = _uiState.asStateFlow()

    init {
        val orgId = secureStorage.getActiveOrganizationId()
        if (orgId != null) {
            viewModelScope.launch {
                salesRepository.getBranches(orgId).onSuccess { list ->
                    _uiState.update { s ->
                        s.copy(branches = list, fromBranchId = s.fromBranchId ?: (list.firstOrNull { it.isDefault } ?: list.firstOrNull())?.id)
                    }
                }.onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } }
            }
            viewModelScope.launch {
                masterDataRepository.observeProducts(orgId).collect { list -> _uiState.update { it.copy(products = list) } }
            }
        }
    }

    fun selectMode(mode: StockOperationMode) = _uiState.update { it.copy(mode = mode, lines = emptyList(), errorMessage = null) }
    fun selectFromBranch(id: String) = _uiState.update { it.copy(fromBranchId = id) }
    fun selectToBranch(id: String) = _uiState.update { it.copy(toBranchId = id) }
    fun onProductSearch(text: String) = _uiState.update { it.copy(productSearch = text) }
    fun selectProduct(id: String) = _uiState.update { it.copy(selectedProductId = id, errorMessage = null) }
    fun onQuantityChange(text: String) = _uiState.update { it.copy(quantityText = text, errorMessage = null) }
    fun onNoteChange(text: String) = _uiState.update { it.copy(note = text) }

    /** Adds the selected product with the typed quantity; the same product is merged. */
    fun addLine() {
        val s = _uiState.value
        val product = s.products.firstOrNull { it.id == s.selectedProductId }
            ?: return _uiState.update { it.copy(errorMessage = "আগে একটি পণ্য বেছে নিন") }
        val qty = s.quantityText.trim().toDoubleOrNull()
        if (qty == null || qty <= 0) return _uiState.update { it.copy(errorMessage = "সঠিক পরিমাণ লিখুন") }
        val existing = s.lines.firstOrNull { it.productId == product.id }
        val newLines = if (existing != null) {
            s.lines.map { if (it.productId == product.id) it.copy(quantity = com.bebshaos.app.util.Quantities.round(it.quantity + qty)) else it }
        } else {
            s.lines + StockLine(product.id, product.name, qty)
        }
        _uiState.update { it.copy(lines = newLines, selectedProductId = null, quantityText = "", productSearch = "") }
    }

    fun removeLine(productId: String) = _uiState.update { s -> s.copy(lines = s.lines.filterNot { it.productId == productId }) }

    fun submit() {
        val s = _uiState.value
        val from = s.fromBranchId ?: return _uiState.update { it.copy(errorMessage = "শাখা বেছে নিন") }
        if (s.lines.isEmpty()) return _uiState.update { it.copy(errorMessage = "অন্তত একটি পণ্য যোগ করুন") }
        if (s.mode == StockOperationMode.TRANSFER) {
            val to = s.toBranchId ?: return _uiState.update { it.copy(errorMessage = "কোন শাখায় পাঠাবেন বেছে নিন") }
            if (to == from) return _uiState.update { it.copy(errorMessage = "একই শাখায় ট্রান্সফার করা যায় না") }
        }
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result: Result<Unit> = when (s.mode) {
                StockOperationMode.TRANSFER -> operationsRepository.transferStock(
                    fromBranchId = from,
                    toBranchId = s.toBranchId!!,
                    items = s.lines.associate { it.productId to it.quantity },
                    note = s.note,
                    idempotencyKey = newIdempotencyKey()
                ).map { }
                StockOperationMode.STOCK_OUT -> {
                    var outcome: Result<Unit> = Result.success(Unit)
                    for (line in s.lines) {
                        outcome = operationsRepository.stockOut(from, line.productId, line.quantity, s.note, newIdempotencyKey())
                        if (outcome.isFailure) break
                        _uiState.update { st -> st.copy(lines = st.lines.filterNot { it.productId == line.productId }) }
                    }
                    outcome
                }
            }
            result.onSuccess {
                val msg = if (s.mode == StockOperationMode.TRANSFER) "স্টক ট্রান্সফার হয়েছে" else "স্টক আউট হয়েছে"
                _uiState.update { it.copy(isSubmitting = false, lines = emptyList(), note = "", message = msg) }
                masterDataRepository.refreshProducts(secureStorage.getActiveOrganizationId() ?: return@onSuccess)
            }.onFailure { e ->
                _uiState.update { it.copy(isSubmitting = false, errorMessage = e.message) }
            }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val operationsRepository: OperationsRepository,
        private val masterDataRepository: MasterDataRepository,
        private val salesRepository: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            StockOperationsViewModel(operationsRepository, masterDataRepository, salesRepository, secureStorage) as T
    }
}
