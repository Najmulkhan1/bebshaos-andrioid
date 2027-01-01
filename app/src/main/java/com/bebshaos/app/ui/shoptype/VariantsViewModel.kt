package com.bebshaos.app.ui.shoptype

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Category
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.VariantDesign
import com.bebshaos.app.domain.model.VariantInput
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.SalesRepository
import com.bebshaos.app.domain.repository.ShopTypeRepository
import com.bebshaos.app.util.Jewellery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

private fun labelOf(size: String?, color: String?) = listOfNotNull(size, color).joinToString(" / ")

/** "S, M, L" to [S, M, L], without blanks and repeats. */
private fun words(text: String) = text.split(',', '،', '\n').map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }

/** "Shirt - M / Red" to "Shirt". */
fun designName(product: Product): String = product.name.removeSuffix(" - ${labelOf(product.size, product.color)}")

/** What was typed for one size/color. A null price follows the design's. */
data class VariantEdit(val price: String? = null, val stock: String = "", val barcode: String = "", val off: Boolean = false)

data class VariantRow(val size: String?, val color: String?, val edit: VariantEdit) {
    val key: String get() = "${size.orEmpty()}|${color.orEmpty()}"
    val label: String get() = labelOf(size, color)
}

data class VariantsUiState(
    val name: String = "",
    val category: Category? = null,
    val brand: String = "",
    val cost: String = "",
    val price: String = "",
    val sizes: String = "",
    val colors: String = "",
    val edits: Map<String, VariantEdit> = emptyMap(),
    /** The product whose design gets more sizes/colors; null for a new design. */
    val from: Product? = null,
    val categories: List<Category> = emptyList(),
    val branches: List<Branch> = emptyList(),
    val branch: Branch? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    /** The products exist, so the form must not be sent again. */
    val isCreated: Boolean = false,
    val isDone: Boolean = false
) {
    val rows: List<VariantRow> = run {
        val sizeList = words(sizes)
        val colorList = words(colors)
        if (sizeList.isEmpty() && colorList.isEmpty()) emptyList()
        else sizeList.ifEmpty { listOf(null) }.flatMap { size ->
            colorList.ifEmpty { listOf(null) }.map { color -> VariantRow(size, color, edits["${size.orEmpty()}|${color.orEmpty()}"] ?: VariantEdit()) }
        }
    }
    val chosen: List<VariantRow> get() = rows.filterNot { it.edit.off }

    fun priceOf(row: VariantRow): BigDecimal? = typedNumber(row.edit.price ?: price, 2)
}

class VariantsViewModel(
    private val fromProductId: String?,
    private val repository: ShopTypeRepository,
    private val masterData: MasterDataRepository,
    private val sales: SalesRepository,
    secureStorage: SecureStorage
) : ViewModel() {

    private val orgId = secureStorage.getActiveOrganizationId().orEmpty()
    private val _uiState = MutableStateFlow(VariantsUiState(isLoading = fromProductId != null))
    val uiState: StateFlow<VariantsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val categories = masterData.observeCategories(orgId).first()
            _uiState.update { it.copy(categories = categories) }
            if (fromProductId == null) return@launch
            val from = masterData.observeProducts(orgId).first().firstOrNull { it.id == fromProductId && it.variantGroup != null }
            fun text(v: Double) = if (v == 0.0) "" else Jewellery.plain(BigDecimal.valueOf(v))
            _uiState.update {
                if (from == null) it.copy(isLoading = false, error = "এই ডিজাইনটি পাওয়া যায়নি")
                else it.copy(
                    isLoading = false, from = from, name = designName(from), brand = from.brand.orEmpty(),
                    category = categories.firstOrNull { c -> c.id == from.categoryId },
                    cost = text(from.purchasePrice), price = text(from.sellingPrice)
                )
            }
        }
        viewModelScope.launch {
            sales.serverBranches(orgId)
                .onSuccess { list -> _uiState.update { it.copy(branches = list, branch = list.first()) } }
                .onFailure { e -> _uiState.update { it.copy(error = e.message) } }
        }
    }

    fun change(transform: (VariantsUiState) -> VariantsUiState) = _uiState.update { transform(it).copy(error = null) }

    fun edit(row: VariantRow, transform: (VariantEdit) -> VariantEdit) =
        change { it.copy(edits = it.edits + (row.key to transform(row.edit))) }

    private fun problem(state: VariantsUiState): String? {
        val cost = if (state.cost.isBlank()) BigDecimal.ZERO else typedNumber(state.cost, 2) ?: return "কেনা দাম সঠিক সংখ্যায় দিন।"
        if (state.name.isBlank()) return "পণ্যের নাম দিন।"
        if (fromProductId != null && state.from == null) return "এই ডিজাইনটি পাওয়া যায়নি"
        if (state.chosen.isEmpty()) return "অন্তত একটি সাইজ বা রং দিন।"
        if (state.rows.size > MAX) return "একবারে সর্বোচ্চ ${MAX}টি তৈরি করা যায়।"
        if (state.branch == null) return "শাখার তথ্য আসেনি। ইন্টারনেট সংযোগ দেখে আবার খুলুন।"
        for (row in state.chosen) {
            val price = state.priceOf(row)
            if (price == null || price.signum() == 0) return "${row.label}: বিক্রির দাম দিন।"
            if (price < cost) return "${row.label}: বিক্রির দাম কেনা দামের কম।"
            if (row.edit.stock.isNotBlank() && Jewellery.number(row.edit.stock)?.let { it.signum() < 0 || it.stripTrailingZeros().scale() > 0 } != false) {
                return "${row.label}: স্টক পূর্ণ সংখ্যায় দিন।"
            }
        }
        return null
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.isCreated) return
        problem(state)?.let { text -> _uiState.update { it.copy(error = text) }; return }
        val branch = state.branch ?: return
        val chosen = state.chosen
        _uiState.update { it.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val design = VariantDesign(
                name = state.name.trim(), categoryId = state.category?.id?.takeIf(::isOnServer), brand = state.brand.trim().ifBlank { null },
                unit = state.from?.unit ?: "pcs", purchasePrice = typedNumber(state.cost, 2) ?: BigDecimal.ZERO,
                sellingPrice = typedNumber(state.price, 2) ?: state.priceOf(chosen.first())!!, variantGroup = state.from?.variantGroup
            )
            val products = repository.createVariants(
                orgId, design,
                chosen.map { VariantInput(it.size, it.color, state.priceOf(it)!!, it.edit.barcode.trim().ifBlank { null }) }
            ).getOrElse { e ->
                _uiState.update { it.copy(isSaving = false, error = e.message) }
                return@launch
            }
            // The answer keeps the order of the list
            val failed = chosen.zip(products).filter { (row, product) ->
                val stock = Jewellery.number(row.edit.stock)?.toDouble() ?: 0.0
                val result =
                    if (stock > 0) masterData.stockIn(orgId, product.id, branch.id, stock, "পণ্য তৈরির সময় প্রারম্ভিক স্টক এন্ট্রি")
                    // Puts the product on the branch's list
                    else masterData.adjustInventory(orgId, product.id, branch.id, 0.0, "নতুন শাখায় পণ্য যুক্ত")
                stock > 0 && result.isFailure
            }
            _uiState.update {
                it.copy(
                    isSaving = false, isCreated = true, isDone = failed.isEmpty(),
                    error = if (failed.isEmpty()) null
                    else "পণ্য তৈরি হয়েছে, কিন্তু এগুলোর স্টক ওঠেনি: ${failed.joinToString(", ") { (row, _) -> row.label }}। স্টক পেজ থেকে যোগ করুন।"
                )
            }
        }
    }

    class Factory(
        private val fromProductId: String?,
        private val repository: ShopTypeRepository,
        private val masterData: MasterDataRepository,
        private val sales: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            VariantsViewModel(fromProductId, repository, masterData, sales, secureStorage) as T
    }

    companion object {
        const val MAX = 60
    }
}
