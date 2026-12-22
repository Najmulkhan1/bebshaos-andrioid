package com.bebshaos.app.ui.purchase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.PurchaseItemLine
import com.bebshaos.app.domain.model.PurchaseRecord
import com.bebshaos.app.domain.model.Supplier
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID

data class PurchaseUiState(
    val isLoading: Boolean = false,
    val purchases: List<PurchaseRecord> = emptyList(),
    val suppliers: List<Supplier> = emptyList(),
    val branches: List<Branch> = emptyList(),
    val availableProducts: List<Product> = emptyList(),
    val errorMessage: String? = null,
    val isCreatePurchaseDialogVisible: Boolean = false,
    val isSubmittingPurchase: Boolean = false,
    val purchaseSuccessMessage: String? = null,
    val selectedBranchId: String? = null,
    val selectedSupplierId: String? = null,
    val draftItems: List<PurchaseItemLine> = emptyList(),
    val purchaseDiscount: String = "0",
    val purchaseTax: String = "0",
    val purchaseFreight: String = "0",
    val purchaseNote: String = "",
    val activeIdempotencyKey: String = UUID.randomUUID().toString()
) {
    val subtotal: BigDecimal
        get() = draftItems.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.totalCost) }

    val grandTotal: BigDecimal
        get() {
            val disc = purchaseDiscount.toDoubleOrNull()?.let { BigDecimal.valueOf(it) } ?: BigDecimal.ZERO
            val tax = purchaseTax.toDoubleOrNull()?.let { BigDecimal.valueOf(it) } ?: BigDecimal.ZERO
            val freight = purchaseFreight.toDoubleOrNull()?.let { BigDecimal.valueOf(it) } ?: BigDecimal.ZERO
            return subtotal.minus(disc).add(tax).add(freight)
        }
}

class PurchaseViewModel(
    private val financeRepository: FinanceRepository,
    private val masterDataRepository: MasterDataRepository,
    private val salesRepository: SalesRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(PurchaseUiState())
    val uiState: StateFlow<PurchaseUiState> = _uiState.asStateFlow()

    init {
        loadPurchases()
        loadMetadata()
    }

    fun loadMetadata() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            salesRepository.getBranches(orgId).onSuccess { branches ->
                _uiState.update { state ->
                    val defaultBranch = branches.firstOrNull { it.isDefault }?.id ?: branches.firstOrNull()?.id
                    state.copy(branches = branches, selectedBranchId = defaultBranch)
                }
            }
            financeRepository.getSuppliers(orgId).onSuccess { suppliers ->
                _uiState.update { it.copy(suppliers = suppliers) }
            }
        }
        viewModelScope.launch {
            masterDataRepository.observeProducts(orgId).collect { products ->
                _uiState.update { it.copy(availableProducts = products) }
            }
        }
    }

    fun loadPurchases() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            financeRepository.getPurchases(orgId).onSuccess { list ->
                _uiState.update { it.copy(isLoading = false, purchases = list) }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoading = false, errorMessage = err.message ?: "Failed to load purchases") }
            }
        }
    }

    fun showCreatePurchaseDialog() {
        _uiState.update {
            it.copy(
                isCreatePurchaseDialogVisible = true,
                errorMessage = null,
                purchaseSuccessMessage = null,
                draftItems = emptyList(),
                purchaseDiscount = "0",
                purchaseTax = "0",
                purchaseFreight = "0",
                purchaseNote = "",
                activeIdempotencyKey = UUID.randomUUID().toString()
            )
        }
    }

    fun dismissCreatePurchaseDialog() {
        _uiState.update { it.copy(isCreatePurchaseDialogVisible = false) }
    }

    fun onBranchSelected(branchId: String) {
        _uiState.update { it.copy(selectedBranchId = branchId) }
    }

    fun onSupplierSelected(supplierId: String?) {
        _uiState.update { it.copy(selectedSupplierId = supplierId) }
    }

    /**
     * Adds a line. With [unitFactor] > 1, [quantity] and [unitCost] are per pack (e.g. per box of 100);
     * the server stores pieces. Batch fields are needed for products that track batches.
     */
    fun addProductItem(
        product: Product,
        quantity: Double,
        unitCost: Double,
        unitFactor: Int = 1,
        batchNo: String? = null,
        expiryDate: String? = null,
        manufactureDate: String? = null
    ) {
        val pack = product.units.firstOrNull { it.factor == unitFactor }
        val line = PurchaseItemLine(
            productId = product.id,
            productName = product.name,
            quantity = BigDecimal.valueOf(quantity),
            unitCost = BigDecimal.valueOf(unitCost),
            unitFactor = if (pack != null) unitFactor else 1,
            packName = pack?.name,
            batchNo = batchNo?.trim()?.ifBlank { null },
            expiryDate = expiryDate?.trim()?.ifBlank { null },
            manufactureDate = manufactureDate?.trim()?.ifBlank { null }
        )
        _uiState.update { state ->
            val existing = state.draftItems.indexOfFirst { it.productId == product.id }
            val newItems = if (existing >= 0) {
                state.draftItems.toMutableList().apply {
                    this[existing] = line
                }
            } else {
                state.draftItems + line
            }
            state.copy(draftItems = newItems)
        }
    }

    fun removeProductItem(productId: String) {
        _uiState.update { state ->
            state.copy(draftItems = state.draftItems.filterNot { it.productId == productId })
        }
    }

    fun onDiscountChanged(disc: String) {
        _uiState.update { it.copy(purchaseDiscount = disc) }
    }

    fun onTaxChanged(tax: String) {
        _uiState.update { it.copy(purchaseTax = tax) }
    }

    fun onFreightChanged(freight: String) {
        _uiState.update { it.copy(purchaseFreight = freight) }
    }

    fun onNoteChanged(note: String) {
        _uiState.update { it.copy(purchaseNote = note) }
    }

    fun submitPurchase() {
        val state = _uiState.value
        if (state.isSubmittingPurchase) return

        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val branchId = state.selectedBranchId ?: run {
            _uiState.update { it.copy(errorMessage = "Please select a destination branch.") }
            return
        }

        if (state.draftItems.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please add at least one product item.") }
            return
        }

        _uiState.update { it.copy(isSubmittingPurchase = true, errorMessage = null) }

        viewModelScope.launch {
            financeRepository.createPurchase(
                organizationId = orgId,
                branchId = branchId,
                supplierId = state.selectedSupplierId,
                items = state.draftItems,
                discount = BigDecimal(state.purchaseDiscount.ifBlank { "0" }),
                tax = BigDecimal(state.purchaseTax.ifBlank { "0" }),
                freight = BigDecimal(state.purchaseFreight.ifBlank { "0" }),
                note = state.purchaseNote.ifBlank { null },
                idempotencyKey = state.activeIdempotencyKey
            ).onSuccess { record ->
                _uiState.update {
                    it.copy(
                        isSubmittingPurchase = false,
                        isCreatePurchaseDialogVisible = false,
                        purchaseSuccessMessage = "Purchase created successfully: ${record.purchaseNumber}",
                        activeIdempotencyKey = UUID.randomUUID().toString()
                    )
                }
                loadPurchases()
                // Refresh master data products (stock)
                masterDataRepository.refreshProducts(orgId)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSubmittingPurchase = false,
                        errorMessage = err.message ?: "Failed to submit purchase"
                    )
                }
            }
        }
    }

    class Factory(
        private val financeRepository: FinanceRepository,
        private val masterDataRepository: MasterDataRepository,
        private val salesRepository: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PurchaseViewModel(
                financeRepository,
                masterDataRepository,
                salesRepository,
                secureStorage
            ) as T
        }
    }
}
