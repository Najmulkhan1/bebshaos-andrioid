package com.bebshaos.app.ui.product

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Category
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.domain.model.ProductMetal
import com.bebshaos.app.domain.model.ProductMetalChange
import com.bebshaos.app.domain.model.ProductPack
import com.bebshaos.app.domain.model.ProductPharmacyFields
import com.bebshaos.app.domain.model.ProductSerialFields
import com.bebshaos.app.domain.model.ProductWholesaleChange
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.MetalRateRepository
import com.bebshaos.app.util.Jewellery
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

/** One pack row in the product form: name (পাতা), how many base units (10), optional barcode. */
data class PackRow(
    val name: String = "",
    val factor: String = "",
    val barcode: String = ""
)

/** Pharmacy part of the product form. */
data class PharmacyForm(
    val trackBatch: Boolean = false,
    val genericName: String = "",
    val strength: String = "",
    val dosageForm: String = "",
    val requiresPrescription: Boolean = false,
    val rack: String = "",
    val shelfRow: String = "",
    val packs: List<PackRow> = emptyList()
) {
    val hasAnyValue: Boolean
        get() = trackBatch || requiresPrescription || packs.isNotEmpty() ||
            listOf(genericName, strength, dosageForm, rack, shelfRow).any { it.isNotBlank() }
}

/** Gold/silver part of the product form. A blank [metal] means a normally priced product. */
data class JewelleryForm(
    val metal: String = "",
    val purity: String = "K22",
    val grams: String = "",
    val makingChargeType: String = "PER_GRAM",
    val makingCharge: String = "",
    val stonePrice: String = ""
)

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
    val selectedCategoryId: String? = null,
    /** Active organization is a pharmacy: show medicine, shelf and pack fields. */
    val isPharmacy: Boolean = false,
    val pharmacyForm: PharmacyForm = PharmacyForm(),
    /** The product being edited already has pharmacy data (shown and kept even outside a pharmacy). */
    val editingHasPharmacyData: Boolean = false,
    /** Active organization is a jewellery shop, or the product being edited is gold/silver. */
    val showJewellerySection: Boolean = false,
    val jewelleryForm: JewelleryForm = JewelleryForm(),
    val metalRates: List<MetalRate> = emptyList(),
    /** Active organization is a restaurant, or the product being edited sells without stock. */
    val showStockChoice: Boolean = false,
    val countStock: Boolean = true,
    /** Active organization sells electronics, or the product being edited has these settings. */
    val showSerialSection: Boolean = false,
    val trackSerial: Boolean = false,
    val warrantyMonths: String = "",
    /** Active organization is a wholesaler, or the product being edited has a wholesale price. */
    val showWholesalePrice: Boolean = false,
    val newProductWholesalePrice: String = "",
    /** Active organization sells clothes: offers the form that makes all sizes and colors at once. */
    val isClothing: Boolean = false
) {
    /** The price comes from weight and rate, so the selling price field is not used. */
    val isPricedByWeight: Boolean get() = showJewellerySection && jewelleryForm.metal.isNotBlank()
    val showPharmacySection: Boolean get() = isPharmacy || editingHasPharmacyData
}

class ProductViewModel(
    private val masterDataRepository: MasterDataRepository,
    private val secureStorage: SecureStorage,
    private val metalRateRepository: MetalRateRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductUiState(isPharmacy = secureStorage.isActiveOrganizationPharmacy(), isClothing = secureStorage.isActiveOrganizationClothing()))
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
        metalRateRepository?.let { repo ->
            viewModelScope.launch {
                repo.observeRates(activeOrgId).collect { rates -> _uiState.update { it.copy(metalRates = rates) } }
            }
            if (secureStorage.isActiveOrganizationJewellery()) viewModelScope.launch { repo.refresh(activeOrgId) }
        }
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
                selectedCategoryId = null,
                isPharmacy = secureStorage.isActiveOrganizationPharmacy(),
                // Medicines are bought in batches with an expiry date, so a pharmacy tracks them by default.
                pharmacyForm = PharmacyForm(trackBatch = secureStorage.isActiveOrganizationPharmacy()),
                editingHasPharmacyData = false,
                showJewellerySection = secureStorage.isActiveOrganizationJewellery(),
                jewelleryForm = JewelleryForm(metal = if (secureStorage.isActiveOrganizationJewellery()) "GOLD" else ""),
                showStockChoice = secureStorage.isActiveOrganizationRestaurant(),
                countStock = !secureStorage.isActiveOrganizationRestaurant(),
                showSerialSection = secureStorage.isActiveOrganizationElectronics(),
                trackSerial = false,
                warrantyMonths = "",
                showWholesalePrice = secureStorage.isActiveOrganizationWholesale(),
                newProductWholesalePrice = ""
            )
        }
    }

    fun showEditProductDialog(product: Product) {
        fun formatNumber(value: Double): String {
            return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
        }
        val form = PharmacyForm(
            trackBatch = product.trackBatch,
            genericName = product.genericName.orEmpty(),
            strength = product.strength.orEmpty(),
            dosageForm = product.dosageForm.orEmpty(),
            requiresPrescription = product.requiresPrescription,
            rack = product.rack.orEmpty(),
            shelfRow = product.shelfRow.orEmpty(),
            packs = product.units.map { PackRow(it.name, it.factor.toString(), it.barcode.orEmpty()) }
        )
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
                selectedCategoryId = product.categoryId,
                isPharmacy = secureStorage.isActiveOrganizationPharmacy(),
                pharmacyForm = form,
                editingHasPharmacyData = form.hasAnyValue,
                showJewellerySection = secureStorage.isActiveOrganizationJewellery() || product.metal != null,
                jewelleryForm = product.metal?.let { m ->
                    fun amount(v: Double) = if (v == 0.0) "" else formatNumber(v)
                    JewelleryForm(m.type, m.purity, formatNumber(m.weightGrams), m.makingChargeType ?: "PER_GRAM", amount(m.makingCharge), amount(m.stonePrice))
                } ?: JewelleryForm(),
                showStockChoice = secureStorage.isActiveOrganizationRestaurant() || !product.trackStock,
                countStock = product.trackStock,
                showSerialSection = secureStorage.isActiveOrganizationElectronics() || product.trackSerial || product.warrantyMonths != null,
                trackSerial = product.trackSerial,
                warrantyMonths = product.warrantyMonths?.toString().orEmpty(),
                showWholesalePrice = secureStorage.isActiveOrganizationWholesale() || product.wholesalePrice != null,
                newProductWholesalePrice = product.wholesalePrice?.let(::formatNumber).orEmpty()
            )
        }
    }

    fun onPharmacyFormChanged(transform: (PharmacyForm) -> PharmacyForm) {
        _uiState.update { it.copy(pharmacyForm = transform(it.pharmacyForm)) }
    }

    fun onCountStockChanged(countStock: Boolean) = _uiState.update { it.copy(countStock = countStock) }

    fun onSerialChanged(trackSerial: Boolean, warrantyMonths: String) =
        _uiState.update { it.copy(trackSerial = trackSerial, warrantyMonths = warrantyMonths) }

    fun onJewelleryFormChanged(transform: (JewelleryForm) -> JewelleryForm) {
        _uiState.update { it.copy(jewelleryForm = transform(it.jewelleryForm)) }
    }

    /** The gold/silver details to save, or an error message in Bangla. */
    private fun parseMetal(form: JewelleryForm): Pair<ProductMetal?, String?> {
        if (form.metal.isBlank()) return null to null
        val grams = Jewellery.number(form.grams)?.setScale(4, java.math.RoundingMode.HALF_UP)
        if (grams == null || grams.signum() <= 0) return null to "গহনার ওজন দিন।"
        fun amount(text: String) = if (text.isBlank()) java.math.BigDecimal.ZERO else Jewellery.number(text)
        val making = amount(form.makingCharge)
        val stones = amount(form.stonePrice)
        if (making == null || making.signum() < 0) return null to "মজুরি সঠিক সংখ্যায় দিন।"
        if (stones == null || stones.signum() < 0) return null to "পাথরের দাম সঠিক সংখ্যায় দিন।"
        return ProductMetal(form.metal, form.purity, grams.toDouble(), form.makingChargeType, making.toDouble(), stones.toDouble()) to null
    }

    /** Checks the pack rows; returns the packs, or an error message in Bangla. */
    private fun parsePacks(rows: List<PackRow>, productBarcode: String): Pair<List<ProductPack>?, String?> {
        val filled = rows.filter { it.name.isNotBlank() || it.factor.isNotBlank() || it.barcode.isNotBlank() }
        if (filled.size > 5) return null to "সর্বোচ্চ ৫টি প্যাক দেওয়া যায়।"
        val packs = mutableListOf<ProductPack>()
        for (row in filled) {
            val name = row.name.trim()
            val factor = row.factor.trim().toIntOrNull()
            if (name.isEmpty()) return null to "প্যাকের নাম দিন (যেমন পাতা, বক্স)।"
            if (name.length > 30) return null to "প্যাকের নাম ৩০ অক্ষরের মধ্যে রাখুন।"
            if (factor == null || factor < 2 || factor > 100000) {
                return null to "\"$name\" এ কয়টি পিস আছে, তা ২ বা তার বেশি সংখ্যায় দিন।"
            }
            val barcode = row.barcode.trim().ifBlank { null }
            if (barcode != null && barcode == productBarcode.trim()) {
                return null to "প্যাকের বারকোড পণ্যের বারকোডের সাথে মিলে গেছে।"
            }
            packs += ProductPack(name, factor, barcode)
        }
        if (packs.map { it.name.lowercase() }.toSet().size != packs.size) return null to "একই নামের দুটি প্যাক দেওয়া যাবে না।"
        if (packs.map { it.factor }.toSet().size != packs.size) return null to "একই সংখ্যার দুটি প্যাক দেওয়া যাবে না।"
        val barcodes = packs.mapNotNull { it.barcode }
        if (barcodes.toSet().size != barcodes.size) return null to "একই বারকোড দুটি প্যাকে দেওয়া যাবে না।"
        return packs.sortedBy { it.factor } to null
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
        wholesalePrice: String? = null,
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
                newProductWholesalePrice = wholesalePrice ?: state.newProductWholesalePrice,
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

        // Pharmacy fields go only when the section is shown; otherwise the product keeps what it has.
        var pharmacy: ProductPharmacyFields? = null
        if (state.showPharmacySection) {
            val (packs, packError) = parsePacks(state.pharmacyForm.packs, state.newProductBarcode)
            if (packError != null) {
                _uiState.update { it.copy(errorMessage = packError) }
                return
            }
            val f = state.pharmacyForm
            pharmacy = ProductPharmacyFields(
                trackBatch = f.trackBatch,
                genericName = f.genericName.trim().ifBlank { null },
                strength = f.strength.trim().ifBlank { null },
                dosageForm = f.dosageForm.trim().ifBlank { null },
                requiresPrescription = f.requiresPrescription,
                rack = f.rack.trim().ifBlank { null },
                shelfRow = f.shelfRow.trim().ifBlank { null },
                units = packs.orEmpty()
            )
        }

        // Same rule for gold/silver details.
        var metalChange: ProductMetalChange? = null
        if (state.showJewellerySection) {
            val (metal, metalError) = parseMetal(state.jewelleryForm)
            if (metalError != null) {
                _uiState.update { it.copy(errorMessage = metalError) }
                return
            }
            metalChange = ProductMetalChange(metal)
        }

        // And for IMEI/serial and warranty.
        var serial: ProductSerialFields? = null
        if (state.showSerialSection) {
            val months = if (state.warrantyMonths.isBlank()) null else Jewellery.number(state.warrantyMonths)?.toInt() ?: 0
            if (months != null && months !in 1..240) {
                _uiState.update { it.copy(errorMessage = "ওয়ারেন্টি ১ থেকে ২৪০ মাসের মধ্যে দিন, না থাকলে খালি রাখুন।") }
                return
            }
            serial = ProductSerialFields(state.trackSerial && state.countStock, months)
        }

        // And for the wholesale price. An item priced by weight keeps what it has.
        var wholesale: ProductWholesaleChange? = null
        if (state.showWholesalePrice && !state.isPricedByWeight) {
            val price = if (state.newProductWholesalePrice.isBlank()) null else Jewellery.number(state.newProductWholesalePrice)
            if (state.newProductWholesalePrice.isNotBlank() && (price == null || price.signum() < 0)) {
                _uiState.update { it.copy(errorMessage = "পাইকারি দাম সঠিক সংখ্যায় দিন, না থাকলে খালি রাখুন।") }
                return
            }
            wholesale = ProductWholesaleChange(price?.toDouble()?.takeIf { it > 0 })
        }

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
                    status = state.newProductStatus,
                    pharmacy = pharmacy,
                    metalChange = metalChange,
                    trackStock = state.countStock.takeIf { state.showStockChoice },
                    serial = serial,
                    wholesale = wholesale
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
                    status = state.newProductStatus,
                    pharmacy = pharmacy,
                    metalChange = metalChange,
                    trackStock = state.countStock.takeIf { state.showStockChoice },
                    serial = serial,
                    wholesale = wholesale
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
        private val secureStorage: SecureStorage,
        private val metalRateRepository: MetalRateRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProductViewModel(masterDataRepository, secureStorage, metalRateRepository) as T
        }
    }
}
