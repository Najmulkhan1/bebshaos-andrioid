package com.bebshaos.app.ui.pos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.CartItem
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.domain.model.PaymentOption
import com.bebshaos.app.domain.model.PosCart
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.MetalRateRepository
import com.bebshaos.app.domain.repository.SalesRepository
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
import java.math.BigDecimal
import java.util.UUID

data class PosUiState(
    val cart: PosCart = PosCart(),
    val branches: List<Branch> = emptyList(),
    val selectedBranch: Branch? = null,
    val isSubmitting: Boolean = false,
    val submissionError: String? = null,
    val completedSale: SaleRecord? = null,
    val activeIdempotencyKey: String = UUID.randomUUID().toString(),
    val stockMap: Map<String, Double> = emptyMap(),
    /** Jewellery shops see the rates they are selling at, and a warning when they aren't today's. */
    val isJewellery: Boolean = false,
    val metalRates: List<MetalRate> = emptyList(),
    /** Wholesale shops sell at the wholesale price unless switched to retail. */
    val isWholesaleShop: Boolean = false,
    val retailSale: Boolean = false
) {
    val atWholesale: Boolean get() = isWholesaleShop && !retailSale
}

class PosViewModel(
    private val masterDataRepository: MasterDataRepository,
    private val salesRepository: SalesRepository,
    private val secureStorage: SecureStorage,
    private val metalRateRepository: MetalRateRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PosUiState(
            isJewellery = secureStorage.isActiveOrganizationJewellery(),
            isWholesaleShop = secureStorage.isActiveOrganizationWholesale()
        )
    )
    val uiState: StateFlow<PosUiState> = _uiState.asStateFlow()

    private val _productSearchQuery = MutableStateFlow("")
    val productSearchQuery: StateFlow<String> = _productSearchQuery.asStateFlow()

    private val activeOrgId: String
        get() = secureStorage.getActiveOrganizationId().orEmpty()

    @OptIn(ExperimentalCoroutinesApi::class)
    val availableProducts: StateFlow<List<Product>> = _productSearchQuery
        .flatMapLatest { query ->
            val orgId = activeOrgId
            if (orgId.isBlank()) flowOf(emptyList())
            else masterDataRepository.observeProducts(orgId, searchQuery = query)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val availableCustomers: StateFlow<List<Customer>> = masterDataRepository
        .observeCustomers(activeOrgId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        loadBranches()
        loadInventoryStock()
        metalRateRepository?.let { repo ->
            viewModelScope.launch {
                repo.observeRates(activeOrgId).collect { rates -> _uiState.update { it.copy(metalRates = rates) } }
            }
        }
    }

    /**
     * Brings in products and customers added elsewhere, so a phone that just signed in can sell
     * straight away. Offline this fails quietly and the lists on the device stay in use.
     */
    fun refreshCatalog() {
        val orgId = activeOrgId
        if (orgId.isBlank()) return
        viewModelScope.launch { masterDataRepository.refreshProducts(orgId) }
        viewModelScope.launch { masterDataRepository.refreshCustomers(orgId) }
    }

    /** Offline this fails quietly and the last known rates stay in use. */
    fun refreshMetalRates() {
        val repo = metalRateRepository ?: return
        if (!_uiState.value.isJewellery || activeOrgId.isBlank()) return
        viewModelScope.launch { repo.refresh(activeOrgId) }
    }

    fun loadInventoryStock() {
        val orgId = activeOrgId
        if (orgId.isBlank()) return
        viewModelScope.launch {
            val result = masterDataRepository.getInventory(orgId)
            result.onSuccess { items ->
                val map = items.associate { it.productId to it.quantity }
                _uiState.update { it.copy(stockMap = map) }
            }
        }
    }

    fun createCustomerAndSelect(name: String, phone: String?, creditLimit: Double = 0.0) {
        val orgId = activeOrgId
        if (orgId.isBlank() || name.isBlank()) return
        viewModelScope.launch {
            val result = masterDataRepository.createCustomer(
                organizationId = orgId,
                name = name,
                phone = phone?.ifBlank { null },
                creditLimit = creditLimit
            )
            result.onSuccess { newCust ->
                selectCustomer(newCust)
            }
        }
    }

    fun onProductSearchQueryChanged(newQuery: String) {
        _productSearchQuery.value = newQuery
    }

    fun loadBranches() {
        val orgId = activeOrgId
        if (orgId.isBlank()) return

        // Set an immediate default branch so offline POS works instantly without blocking
        val fallbackBranch = Branch(
            id = "main_branch",
            organizationId = orgId,
            name = "Main Branch (Main Branch)",
            code = "MAIN",
            isDefault = true
        )
        if (_uiState.value.selectedBranch == null) {
            _uiState.update { it.copy(selectedBranch = fallbackBranch, branches = listOf(fallbackBranch)) }
        }

        viewModelScope.launch {
            val result = salesRepository.getBranches(orgId)
            result.onSuccess { branches ->
                if (branches.isNotEmpty()) {
                    _uiState.update { current ->
                        val defaultBranch = branches.find { it.isDefault } ?: branches.firstOrNull() ?: fallbackBranch
                        current.copy(
                            branches = branches,
                            selectedBranch = defaultBranch
                        )
                    }
                }
            }
        }
    }

    fun selectBranch(branch: Branch) {
        _uiState.update { it.copy(selectedBranch = branch) }
    }

    fun selectCustomer(customer: Customer?) {
        _uiState.update { current ->
            current.copy(
                cart = current.cart.copy(selectedCustomer = customer)
            )
        }
    }

    private fun Product.unitPrice(wholesale: Boolean): BigDecimal =
        metalPricing?.total ?: BigDecimal.valueOf(priceFor(wholesale))

    /** Switches between wholesale and retail. Lines whose price was typed by hand keep it. */
    fun setRetailSale(retail: Boolean) {
        _uiState.update { current ->
            if (!current.isWholesaleShop || current.retailSale == retail) return@update current
            val next = current.copy(retailSale = retail)
            val items = current.cart.items.map { item ->
                if (item.unitPrice.compareTo(item.product.unitPrice(current.atWholesale)) != 0) item
                else item.copy(unitPrice = item.product.unitPrice(next.atWholesale))
            }
            next.copy(cart = current.cart.copy(items = items))
        }
    }

    /** Adds [step] base units (1, or a pack's size such as 10 for a পাতা). */
    fun addProductToCart(product: Product, step: Int = 1) {
        if (step <= 0) return
        _uiState.update { current ->
            val existingIndex = current.cart.items.indexOfFirst { it.product.id == product.id }
            val updatedItems = if (existingIndex >= 0) {
                current.cart.items.mapIndexed { index, item ->
                    if (index == existingIndex) item.copy(quantity = item.quantity + step)
                    else item
                }
            } else {
                current.cart.items + CartItem(
                    product = product,
                    quantity = step,
                    unitPrice = product.unitPrice(current.atWholesale),
                    taxRate = BigDecimal.valueOf(product.taxRate)
                )
            }
            current.copy(cart = current.cart.copy(items = updatedItems))
        }
    }

    fun updateItemQuantity(productId: String, newQuantity: Int) {
        _uiState.update { current ->
            val updatedItems = if (newQuantity <= 0) {
                current.cart.items.filterNot { it.product.id == productId }
            } else {
                current.cart.items.map { item ->
                    if (item.product.id == productId) item.copy(quantity = newQuantity)
                    else item
                }
            }
            current.copy(cart = current.cart.copy(items = updatedItems))
        }
    }

    /** Notes the IMEI / serial number of one piece of a product in the cart. */
    fun updateItemSerial(productId: String, index: Int, text: String) {
        _uiState.update { current ->
            val updatedItems = current.cart.items.map { item ->
                if (item.product.id != productId) item
                else item.copy(serials = List(maxOf(item.serials.size, index + 1)) { i -> if (i == index) text else item.serials.getOrElse(i) { "" } })
            }
            current.copy(cart = current.cart.copy(items = updatedItems), submissionError = null)
        }
    }

    fun removeItemFromCart(productId: String) {
        updateItemQuantity(productId, 0)
    }

    fun setPaymentOption(option: PaymentOption) {
        _uiState.update { current ->
            current.copy(
                cart = current.cart.copy(
                    paymentOption = option,
                    customPaidAmount = if (option == PaymentOption.CREDIT) BigDecimal.ZERO else null
                )
            )
        }
    }

    fun setCustomPaidAmount(amount: BigDecimal?) {
        _uiState.update { current ->
            current.copy(
                cart = current.cart.copy(customPaidAmount = amount)
            )
        }
    }

    fun updateItemPrice(productId: String, newPrice: BigDecimal) {
        _uiState.update { current ->
            val updatedItems = current.cart.items.map { item ->
                if (item.product.id == productId) item.copy(unitPrice = newPrice.max(BigDecimal.ZERO))
                else item
            }
            current.copy(cart = current.cart.copy(items = updatedItems))
        }
    }

    fun setOverallTax(tax: BigDecimal) {
        _uiState.update { current ->
            current.copy(cart = current.cart.copy(overallTax = tax))
        }
    }

    fun setOverallDiscount(discount: BigDecimal) {
        _uiState.update { current ->
            current.copy(cart = current.cart.copy(overallDiscount = discount))
        }
    }

    fun setNote(note: String?) {
        _uiState.update { current ->
            current.copy(cart = current.cart.copy(note = note))
        }
    }

    fun submitCheckout() {
        val state = _uiState.value
        val orgId = activeOrgId

        // Duplicate submission prevention
        if (state.isSubmitting) return

        if (state.cart.items.isEmpty()) {
            _uiState.update { it.copy(submissionError = "Cart is empty") }
            return
        }

        // Without a rate the price is 0; never let gold go out for nothing
        val unpriced = state.cart.items.firstOrNull { it.product.metal != null && it.unitPrice.signum() <= 0 }
        if (unpriced != null) {
            _uiState.update { it.copy(submissionError = "\"${unpriced.product.name}\" এর দাম নেই। আজকের রেট দিন, অথবা রেট ঘরে দাম লিখুন।") }
            return
        }

        for (item in state.cart.items.filter { it.product.trackSerial }) {
            val numbers = item.filledSerials
            val problem = when {
                numbers.size != item.quantity -> "\"${item.product.name}\" এর প্রতিটির IMEI / সিরিয়াল নম্বর দিন।"
                numbers.toSet().size != numbers.size -> "\"${item.product.name}\" এ একই IMEI / সিরিয়াল দুইবার লেখা হয়েছে।"
                else -> null
            } ?: continue
            _uiState.update { it.copy(submissionError = problem) }
            return
        }

        val branch = state.selectedBranch
        if (branch == null) {
            _uiState.update { it.copy(submissionError = "No branch selected for sale") }
            return
        }

        // Backend rule: Unpaid / credit sale requires registered customer
        if (state.cart.dueAmount > BigDecimal.ZERO && state.cart.selectedCustomer == null) {
            _uiState.update {
                it.copy(submissionError = "বাকি/ক্রেডিট বিক্রির জন্য কাস্টমার সিলেক্ট করা আবশ্যক")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, submissionError = null) }

            // Reuses the exact same idempotency key for retries
            val idempotencyKey = state.activeIdempotencyKey

            val result = salesRepository.submitSale(
                organizationId = orgId,
                branchId = branch.id,
                cart = state.cart,
                idempotencyKey = idempotencyKey
            )

            result.fold(
                onSuccess = { saleRecord ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            completedSale = saleRecord,
                            submissionError = null,
                            // Clear cart and generate new idempotency key for next logical sale
                            cart = PosCart(),
                            activeIdempotencyKey = UUID.randomUUID().toString()
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            submissionError = error.localizedMessage ?: "Sale submission failed. Please retry."
                        )
                    }
                }
            )
        }
    }

    fun clearCompletedSale() {
        _uiState.update { it.copy(completedSale = null) }
    }

    fun clearCart() {
        _uiState.update {
            it.copy(
                cart = PosCart(),
                activeIdempotencyKey = UUID.randomUUID().toString(),
                submissionError = null
            )
        }
    }

    class Factory(
        private val masterDataRepository: MasterDataRepository,
        private val salesRepository: SalesRepository,
        private val secureStorage: SecureStorage,
        private val metalRateRepository: MetalRateRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PosViewModel(masterDataRepository, salesRepository, secureStorage, metalRateRepository) as T
        }
    }
}
