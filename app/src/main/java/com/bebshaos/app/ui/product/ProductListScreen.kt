package com.bebshaos.app.ui.product

import com.bebshaos.app.ui.theme.BsBadge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.HorizontalDivider
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDivider
import com.bebshaos.app.ui.theme.BsDropdownField
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.BsSecondaryButton
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsTopBar
import com.bebshaos.app.ui.theme.BsType
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.ui.components.AppNavTab
import com.bebshaos.app.ui.components.BebshaBottomNavBar
import com.bebshaos.app.ui.components.EmptyStateView
import com.bebshaos.app.ui.components.ErrorBanner
import java.text.NumberFormat
import java.util.Locale

import androidx.compose.foundation.layout.statusBarsPadding

// Design Palette
private val ScreenBg = BsColors.Canvas
private val CardBg = BsColors.Surface
private val BrandTerracotta = BsColors.Brand
private val TextDark = BsColors.Ink
private val TextMuted = BsColors.InkMuted
private val BorderColor = BsColors.Border

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductListScreen(
    viewModel: ProductViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit = onNavigateBack,
    onNavigateToPos: () -> Unit = {},
    onNavigateToInventory: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToMore: () -> Unit = {},
    /** Opens the size/color form, for a new design or for the given product's design. */
    onOpenVariants: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val products by viewModel.products.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedStockTab by remember { mutableStateOf("সব") } // সব (246), স্টকে আছে (198), স্টক শেষ (12)

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSuccessMessage()
        }
    }

    val stockOf: (String) -> Double = { id -> uiState.stockByProductId[id] ?: 0.0 }

    val filteredProducts = remember(products, selectedStockTab, uiState.stockByProductId) {
        when (selectedStockTab) {
            "স্টকে আছে" -> products.filter { !it.trackStock || stockOf(it.id) > 0 }
            "স্টক শেষ" -> products.filter { it.trackStock && stockOf(it.id) <= 0 }
            else -> products
        }
    }

    if (uiState.isAddProductDialogVisible) {
        AddProductPage(
            uiState = uiState,
            onNameChange = { viewModel.onProductFieldChanged(name = it) },
            onSkuChange = { viewModel.onProductFieldChanged(sku = it) },
            onBarcodeChange = { viewModel.onProductFieldChanged(barcode = it) },
            onBrandChange = { viewModel.onProductFieldChanged(brand = it) },
            onUnitChange = { viewModel.onProductFieldChanged(unit = it) },
            onPurchasePriceChange = { viewModel.onProductFieldChanged(purchasePrice = it) },
            onSellingPriceChange = { viewModel.onProductFieldChanged(sellingPrice = it) },
            onWholesalePriceChange = { viewModel.onProductFieldChanged(wholesalePrice = it) },
            onTaxRateChange = { viewModel.onProductFieldChanged(taxRate = it) },
            onMinStockChange = { viewModel.onProductFieldChanged(minStock = it) },
            onStatusChange = { viewModel.onProductFieldChanged(status = it) },
            onCategorySelected = { viewModel.onProductFieldChanged(categoryId = it) },
            onPharmacyChange = viewModel::onPharmacyFormChanged,
            onJewelleryChange = viewModel::onJewelleryFormChanged,
            onCountStockChange = viewModel::onCountStockChanged,
            onSerialChange = viewModel::onSerialChanged,
            onAddVariants = { uiState.editingProductId?.let(onOpenVariants) },
            canAddVariants = products.any { it.id == uiState.editingProductId && it.variantGroup != null },
            onSave = viewModel::saveProduct,
            onDismiss = viewModel::dismissAddProductDialog
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ScreenBg,
        topBar = {
            BsTopBar(
                title = if (uiState.isPharmacy) "ওষুধ ও পণ্য" else "পণ্য",
                subtitle = "${products.size} টি",
                onBack = onNavigateBack,
                actions = {
                    BsPrimaryButton(
                        text = "নতুন",
                        leadingIcon = Icons.Outlined.Add,
                        onClick = { viewModel.showAddProductDialog() },
                        modifier = Modifier.padding(end = 8.dp).height(40.dp)
                    )
                }
            )
        },
        bottomBar = {
            BebshaBottomNavBar(
                currentTab = AppNavTab.MORE,
                onTabSelected = { navTab ->
                    when (navTab) {
                        AppNavTab.HOME -> onNavigateToHome()
                        AppNavTab.SALES -> onNavigateToPos()
                        AppNavTab.INVENTORY -> onNavigateToInventory()
                        AppNavTab.REPORTS -> onNavigateToReports()
                        AppNavTab.MORE -> onNavigateToMore()
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            val totalCount = products.size
            val inStock = products.count { !it.trackStock || stockOf(it.id) > 0 }
            val outStock = totalCount - inStock

            val pScanContext = androidx.compose.ui.platform.LocalContext.current
            BsTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                placeholder = "নাম, কোড বা বারকোড",
                leadingIcon = Icons.Outlined.Search,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.searchQuery.isNotBlank()) {
                            IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                Icon(Icons.Outlined.Clear, contentDescription = "মুছুন", tint = TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(onClick = {
                            com.bebshaos.app.util.BarcodeScannerHelper.scanBarcode(
                                context = pScanContext,
                                onSuccess = { barcode -> viewModel.onSearchQueryChanged(barcode) }
                            )
                        }) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = "বারকোড স্ক্যান", tint = BrandTerracotta, modifier = Modifier.size(22.dp))
                        }
                    }
                },
                modifier = Modifier.padding(top = 12.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StockFilterPill("সব · $totalCount", selectedStockTab == "সব") { selectedStockTab = "সব" }
                StockFilterPill("স্টকে আছে · $inStock", selectedStockTab == "স্টকে আছে") { selectedStockTab = "স্টকে আছে" }
                StockFilterPill("স্টক শেষ · $outStock", selectedStockTab == "স্টক শেষ") { selectedStockTab = "স্টক শেষ" }
            }

            if (uiState.isClothing) BsSecondaryButton("সাইজ ও রংসহ পণ্য যোগ করুন", { onOpenVariants(null) }, Modifier.fillMaxWidth().padding(bottom = 12.dp))

            uiState.errorMessage?.let { msg ->
                ErrorBanner(
                    errorMessage = msg,
                    onDismiss = { viewModel.clearErrorMessage() },
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (filteredProducts.isEmpty() && !uiState.isRefreshing) {
                EmptyStateView(
                    message = if (uiState.searchQuery.isNotBlank()) "\"${uiState.searchQuery}\" নামে কোনো পণ্য পাওয়া যায়নি" else "এখনো কোনো পণ্য নেই। উপরে \"নতুন\" চেপে পণ্য যোগ করুন।"
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .clip(RoundedCornerShape(BsRadius.card))
                        .background(BsColors.Surface)
                ) {
                    itemsIndexed(filteredProducts, key = { _, p -> p.id }) { index, product ->
                        if (index > 0) BsDivider(inset = 72.dp)
                        ProductItemCardView(
                            product = product,
                            stockQuantity = stockOf(product.id),
                            onEditClick = { viewModel.showEditProductDialog(product) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StockFilterPill(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    BsChip(label = title, selected = isSelected, onClick = onClick)
}

@Composable
private fun ProductItemCardView(
    product: Product,
    stockQuantity: Double,
    onEditClick: () -> Unit
) {
    val stockText = if (stockQuantity % 1.0 == 0.0) stockQuantity.toLong().toString() else stockQuantity.toString()
    val priceFormatted = NumberFormat.getNumberInstance(Locale.US).format(product.currentPrice)
    val (stockLabel, stockTone) = when {
        !product.trackStock -> "স্টক লাগে না" to BsTone.Neutral
        stockQuantity <= 0 -> "স্টক শেষ" to BsTone.Danger
        stockQuantity <= product.minStock -> "কম: $stockText ${product.unit}" to BsTone.Warning
        else -> "$stockText ${product.unit}" to BsTone.Success
    }
    val subText = listOfNotNull(
        product.sku?.takeIf { it.isNotBlank() },
        product.categoryName?.takeIf { it.isNotBlank() },
        product.wholesalePrice?.let { "পাইকারি ৳${NumberFormat.getNumberInstance(Locale.US).format(it)}" }
    ).joinToString(" · ")
    val medicine = com.bebshaos.app.util.PharmacyText.medicineLine(product)
    val shelf = com.bebshaos.app.util.PharmacyText.shelfLabel(product)
    val metal = com.bebshaos.app.util.Jewellery.line(product)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(BsRadius.sm))
                .background(BsColors.SurfaceSunken),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = product.name.trim().take(1).uppercase().ifEmpty { "?" },
                style = MaterialTheme.typography.titleMedium,
                color = BsColors.InkSecondary
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextDark,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subText.isNotEmpty()) {
                Text(text = subText, style = MaterialTheme.typography.bodySmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (medicine.isNotEmpty() || product.requiresPrescription) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (product.requiresPrescription) BsBadge("Rx", tone = BsTone.Danger)
                    if (medicine.isNotEmpty()) {
                        Text(medicine, style = MaterialTheme.typography.bodySmall, color = BsColors.Info, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            if (metal.isNotEmpty()) {
                Text(text = metal, style = MaterialTheme.typography.bodySmall, color = BsColors.Info, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (shelf.isNotEmpty()) {
                Text(text = "তাক: $shelf", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "৳ $priceFormatted", style = BsType.Amount, color = TextDark)
            BsBadge(stockLabel, tone = stockTone)
        }
    }
}

private data class SellingCostItem(
    val id: String,
    val name: String,
    val method: String = "Per Unit", // Per Unit, Per Order, Per Campaign, Shared Overhead
    val amount: String = "",
    val units: String = "1"
)

private val CostMethodLabels = listOf(
    "Per Unit" to "প্রতি একক",
    "Per Order" to "প্রতি অর্ডার",
    "Per Campaign" to "প্রতি ক্যাম্পেইন",
    "Shared Overhead" to "সাধারণ খরচ"
)

/** Preset extra costs and the allocation method each one usually uses. */
private val CostPresets = listOf(
    "প্যাকেজিং ও লেবেল" to "Per Unit",
    "বিজ্ঞাপন" to "Per Campaign",
    "ডেলিভারি খরচ" to "Per Order",
    "পেমেন্ট / COD চার্জ" to "Per Order",
    "বিক্রয় কমিশন" to "Per Unit",
    "শ্রমিক খরচ" to "Per Unit",
    "গুদাম ও অন্যান্য" to "Shared Overhead"
)

private val StandardUnitOptions = listOf(
    "pcs" to "পিস (pcs)",
    "kg" to "কেজি",
    "gm" to "গ্রাম",
    "litre" to "লিটার",
    "dorjon" to "ডজন",
    "bosta" to "বস্তা",
    "packet" to "প্যাকেট",
    "box" to "বক্স / কার্টুন",
    "metre" to "মিটার",
    "gaj" to "গজ",
    "hali" to "হালি",
    "other" to "অন্য একক…"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddProductPage(
    uiState: ProductUiState,
    onNameChange: (String) -> Unit,
    onSkuChange: (String) -> Unit,
    onBarcodeChange: (String) -> Unit,
    onBrandChange: (String) -> Unit,
    onUnitChange: (String) -> Unit,
    onPurchasePriceChange: (String) -> Unit,
    onSellingPriceChange: (String) -> Unit,
    onWholesalePriceChange: (String) -> Unit,
    onTaxRateChange: (String) -> Unit,
    onMinStockChange: (String) -> Unit,
    onStatusChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onPharmacyChange: ((PharmacyForm) -> PharmacyForm) -> Unit = {},
    onJewelleryChange: ((JewelleryForm) -> JewelleryForm) -> Unit = {},
    onCountStockChange: (Boolean) -> Unit = {},
    onSerialChange: (Boolean, String) -> Unit = { _, _ -> },
    onAddVariants: () -> Unit = {},
    canAddVariants: Boolean = false,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    val isCustomUnit = uiState.newProductUnit.isNotBlank() &&
            StandardUnitOptions.none { it.first == uiState.newProductUnit }
    val selectedUnitKey = when {
        uiState.newProductUnit.isBlank() || isCustomUnit -> "other"
        else -> uiState.newProductUnit
    }

    val noCategory = "__CLEAR__" to "ক্যাটাগরি নেই"
    val categoryOptions = listOf(noCategory) + uiState.categories.map { it.id to it.name }
    val selectedCategory = categoryOptions.firstOrNull { it.first == uiState.selectedCategoryId }

    // Optional extra-cost planner (kept on screen only, not saved with the product)
    var showCostPlanner by remember { mutableStateOf(false) }
    var costItems by remember { mutableStateOf<List<SellingCostItem>>(emptyList()) }
    var customExpenseName by remember { mutableStateOf("") }

    val sellingPriceVal = uiState.newProductSellingPrice.toDoubleOrNull() ?: 0.0
    val purchasePriceVal = uiState.newProductPurchasePrice.toDoubleOrNull() ?: 0.0
    val additionalSellingCostPerUnit = costItems.sumOf { item ->
        val amt = item.amount.toDoubleOrNull() ?: 0.0
        val u = (item.units.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
        when (item.method) {
            "Per Order", "Per Campaign", "Shared Overhead" -> amt / u
            else -> amt
        }
    }
    val totalCostPerUnit = purchasePriceVal + additionalSellingCostPerUnit
    val profitPerUnit = sellingPriceVal - totalCostPerUnit
    val profitMarginPct = if (sellingPriceVal > 0.0) (profitPerUnit / sellingPriceVal) * 100.0 else null
    val money = NumberFormat.getNumberInstance(Locale.US).apply { maximumFractionDigits = 2 }

    val isEditing = uiState.editingProductId != null

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = BsColors.Canvas,
        topBar = {
            BsTopBar(
                title = if (isEditing) "পণ্য সম্পাদনা" else "নতুন পণ্য",
                onBack = onDismiss
            )
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().background(BsColors.Surface)) {
                HorizontalDivider(thickness = 1.dp, color = BsColors.Border)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BsSecondaryButton(
                        text = "বাতিল",
                        onClick = onDismiss,
                        enabled = !uiState.isSavingProduct,
                        modifier = Modifier.weight(1f)
                    )
                    BsPrimaryButton(
                        text = if (isEditing) "পরিবর্তন সংরক্ষণ" else "পণ্য সংরক্ষণ",
                        onClick = onSave,
                        loading = uiState.isSavingProduct,
                        modifier = Modifier.weight(1.4f)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            uiState.errorMessage?.let { error ->
                ErrorBanner(errorMessage = error, modifier = Modifier.fillMaxWidth())
            }

            // ── Basic info ──
            FormSection(title = "মূল তথ্য") {
                BsTextField(
                    value = uiState.newProductName,
                    onValueChange = onNameChange,
                    label = if (uiState.isPharmacy) "ওষুধ / পণ্যের নাম" else "পণ্যের নাম",
                    required = true,
                    placeholder = if (uiState.isPharmacy) "যেমন Napa 500mg" else "যেমন মিনিকেট চাল ৫ কেজি"
                )
                BsDropdownField(
                    selected = selectedCategory,
                    options = categoryOptions,
                    optionLabel = { it.second },
                    onSelect = { onCategorySelected(it.first) },
                    label = "ক্যাটাগরি",
                    placeholder = "ক্যাটাগরি নেই"
                )
                BsTextField(
                    value = uiState.newProductBrand,
                    onValueChange = onBrandChange,
                    label = if (uiState.isPharmacy) "কোম্পানি / প্রস্তুতকারক" else "ব্র্যান্ড",
                    placeholder = "ঐচ্ছিক"
                )
                BsDropdownField(
                    selected = StandardUnitOptions.firstOrNull { it.first == selectedUnitKey },
                    options = StandardUnitOptions,
                    optionLabel = { it.second },
                    onSelect = { opt -> onUnitChange(if (opt.first == "other") "" else opt.first) },
                    label = "বিক্রির একক"
                )
                if (selectedUnitKey == "other") {
                    BsTextField(
                        value = uiState.newProductUnit,
                        onValueChange = onUnitChange,
                        label = "এককের নাম",
                        placeholder = "যেমন রোল, বান্ডিল, রিম"
                    )
                }
            }

            if (uiState.showJewellerySection) {
                JewelleryProductSection(form = uiState.jewelleryForm, rates = uiState.metalRates, onChange = onJewelleryChange)
            }

            // ── Price ──
            FormSection(title = "দাম") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Gold/silver takes its price from the weight and today's rate
                    if (!uiState.isPricedByWeight) BsTextField(
                        value = uiState.newProductSellingPrice,
                        onValueChange = onSellingPriceChange,
                        label = "বিক্রয় মূল্য",
                        required = true,
                        prefix = "৳ ",
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    BsTextField(
                        value = uiState.newProductPurchasePrice,
                        onValueChange = onPurchasePriceChange,
                        label = "ক্রয় মূল্য",
                        prefix = "৳ ",
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (uiState.showWholesalePrice && !uiState.isPricedByWeight) {
                    val wholesaleVal = com.bebshaos.app.util.Jewellery.number(uiState.newProductWholesalePrice)?.toDouble() ?: 0.0
                    BsTextField(
                        value = uiState.newProductWholesalePrice,
                        onValueChange = onWholesalePriceChange,
                        label = "পাইকারি দাম",
                        prefix = "৳ ",
                        placeholder = "খালি রাখলে বিক্রয় মূল্যই থাকবে",
                        helper = when {
                            wholesaleVal > 0.0 && wholesaleVal < purchasePriceVal -> "ক্রয় মূল্যের চেয়ে কম, এই দামে বিক্রি করা যাবে না।"
                            sellingPriceVal > 0.0 && wholesaleVal > sellingPriceVal -> "পাইকারি দাম খুচরা দামের চেয়ে বেশি।"
                            else -> "বিক্রির সময় \"পাইকারি\" বাছা থাকলে এই দাম বসবে।"
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
                Text(
                    "ক্রয় মূল্য আনুমানিক। স্টকের আসল খরচ ক্রয় এন্ট্রি থেকে হিসাব হয়।",
                    style = MaterialTheme.typography.bodySmall,
                    color = BsColors.InkMuted
                )
                if (sellingPriceVal > 0.0 && purchasePriceVal > 0.0) {
                    val good = profitPerUnit >= 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(BsRadius.control))
                            .background(if (good) BsColors.SuccessSubtle else BsColors.DangerSubtle)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (good) "প্রতি এককে লাভ" else "প্রতি এককে লোকসান",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BsColors.InkSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "৳ ${money.format(kotlin.math.abs(profitPerUnit))}" +
                                (profitMarginPct?.let { " · ${String.format(Locale.US, "%.1f", it)}%" } ?: ""),
                            style = BsType.Amount,
                            color = if (good) BsColors.Success else BsColors.Danger
                        )
                    }
                }
            }

            // ── Codes & stock alert ──
            FormSection(title = "কোড ও স্টক") {
                BsTextField(
                    value = uiState.newProductSku,
                    onValueChange = onSkuChange,
                    label = "SKU কোড",
                    placeholder = "খালি রাখলে নিজে তৈরি হবে",
                    trailing = {
                        BsTextButton(text = "তৈরি করুন", onClick = { onSkuChange("SKU-" + (100000..999999).random()) })
                    }
                )
                BsTextField(
                    value = uiState.newProductBarcode,
                    onValueChange = onBarcodeChange,
                    label = "বারকোড",
                    placeholder = "স্ক্যান করুন বা টাইপ করুন",
                    trailing = {
                        IconButton(onClick = {
                            com.bebshaos.app.util.BarcodeScannerHelper.scanBarcode(
                                context = context,
                                onSuccess = { scanned ->
                                    onBarcodeChange(scanned)
                                    if (uiState.newProductSku.isBlank()) {
                                        onSkuChange("SKU-${scanned.takeLast(6).uppercase()}")
                                    }
                                }
                            )
                        }) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = "বারকোড স্ক্যান", tint = BsColors.Brand)
                        }
                    }
                )
                Text(
                    text = "পণ্যে বারকোড না থাকলে নতুন বারকোড তৈরি করুন",
                    style = MaterialTheme.typography.labelLarge,
                    color = BsColors.Brand,
                    modifier = Modifier
                        .clip(RoundedCornerShape(BsRadius.xs))
                        .clickable {
                            val randomBarcode = "200" + (100000000L..999999999L).random()
                            onBarcodeChange(randomBarcode)
                            if (uiState.newProductSku.isBlank()) {
                                onSkuChange("SKU-${randomBarcode.takeLast(6).uppercase()}")
                            }
                        }
                        .padding(vertical = 4.dp)
                )
                BsTextField(
                    value = uiState.newProductMinStock,
                    onValueChange = onMinStockChange,
                    label = "স্টক কম হলে সতর্ক করুন",
                    placeholder = "0",
                    helper = "স্টক এই সংখ্যার নিচে নামলে \"স্টক কম\" দেখাবে",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }

            if (uiState.showStockChoice) {
                BsCard(modifier = Modifier.fillMaxWidth()) {
                    SwitchRow(
                        title = "স্টক গুনে রাখুন",
                        subtitle = "রান্না করা খাবারে বন্ধ রাখুন। পানি, কোমল পানীয় বা প্যাকেট খাবারে চালু করুন।",
                        checked = uiState.countStock,
                        onCheckedChange = onCountStockChange
                    )
                }
            }

            if (uiState.showSerialSection) {
                FormSection(title = "IMEI ও ওয়ারেন্টি") {
                    SwitchRow(
                        title = "IMEI / সিরিয়াল নম্বর রাখুন",
                        subtitle = "বিক্রির সময় প্রতিটির নম্বর দিতে হবে, রসিদেও উঠবে।",
                        checked = uiState.trackSerial,
                        onCheckedChange = { onSerialChange(it, uiState.warrantyMonths) }
                    )
                    BsTextField(
                        value = uiState.warrantyMonths,
                        onValueChange = { onSerialChange(uiState.trackSerial, it) },
                        label = "ওয়ারেন্টি (মাস)",
                        placeholder = "না থাকলে খালি রাখুন",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            }

            if (canAddVariants) BsSecondaryButton("এই ডিজাইনে আরও সাইজ বা রং", onAddVariants, Modifier.fillMaxWidth())

            if (uiState.showPharmacySection) {
                PharmacyProductSection(
                    form = uiState.pharmacyForm,
                    baseUnit = uiState.newProductUnit,
                    sellingPrice = uiState.newProductSellingPrice,
                    onChange = onPharmacyChange
                )
            }

            // ── Optional extra-cost planner, collapsed by default ──
            BsCard(contentPadding = PaddingValues(0.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCostPlanner = !showCostPlanner }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("বাড়তি খরচ ধরে লাভ দেখুন", style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
                        Text(
                            if (costItems.isEmpty()) "ঐচ্ছিক · প্যাকেজিং, ডেলিভারি, বিজ্ঞাপন" else "${costItems.size} টি খরচ · প্রতি একক ৳ ${money.format(additionalSellingCostPerUnit)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BsColors.InkMuted
                        )
                    }
                    Icon(
                        imageVector = if (showCostPlanner) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = BsColors.InkMuted
                    )
                }
                AnimatedVisibility(visible = showCostPlanner) {
                    Column(
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "শুধু হিসাবের জন্য; পণ্যের সাথে সংরক্ষণ হয় না।",
                            style = MaterialTheme.typography.bodySmall,
                            color = BsColors.InkMuted
                        )

                        costItems.forEach { item ->
                            CostItemEditor(
                                item = item,
                                onChange = { updated -> costItems = costItems.map { if (it.id == item.id) updated else it } },
                                onRemove = { costItems = costItems.filter { it.id != item.id } }
                            )
                        }

                        val unusedPresets = CostPresets.filter { p -> costItems.none { it.name == p.first } }
                        if (unusedPresets.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                unusedPresets.forEach { (name, method) ->
                                    BsChip(
                                        label = name,
                                        selected = false,
                                        leadingIcon = Icons.Outlined.Add,
                                        onClick = {
                                            costItems = costItems + SellingCostItem(
                                                id = java.util.UUID.randomUUID().toString(),
                                                name = name,
                                                method = method
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BsTextField(
                                value = customExpenseName,
                                onValueChange = { customExpenseName = it },
                                label = "অন্য খরচ",
                                placeholder = "খরচের নাম",
                                modifier = Modifier.weight(1f)
                            )
                            BsSecondaryButton(
                                text = "যোগ",
                                enabled = customExpenseName.isNotBlank(),
                                onClick = {
                                    costItems = costItems + SellingCostItem(
                                        id = java.util.UUID.randomUUID().toString(),
                                        name = customExpenseName.trim()
                                    )
                                    customExpenseName = ""
                                },
                                modifier = Modifier.height(56.dp)
                            )
                        }

                        if (sellingPriceVal > 0.0) {
                            BsDivider()
                            SummaryLine("ক্রয় মূল্য", "৳ ${money.format(purchasePriceVal)}")
                            SummaryLine("বাড়তি খরচ (প্রতি একক)", "৳ ${money.format(additionalSellingCostPerUnit)}")
                            SummaryLine("মোট খরচ (প্রতি একক)", "৳ ${money.format(totalCostPerUnit)}", strong = true)
                            SummaryLine("বিক্রয় মূল্য", "৳ ${money.format(sellingPriceVal)}")
                            SummaryLine(
                                if (profitPerUnit >= 0) "লাভ (প্রতি একক)" else "লোকসান (প্রতি একক)",
                                "৳ ${money.format(kotlin.math.abs(profitPerUnit))}",
                                strong = true,
                                color = if (profitPerUnit >= 0) BsColors.Success else BsColors.Danger
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun FormSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    BsCard {
        Text(title, style = MaterialTheme.typography.titleMedium, color = BsColors.Ink)
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
private fun SummaryLine(label: String, value: String, strong: Boolean = false, color: Color = BsColors.Ink) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = if (strong) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (strong) BsColors.Ink else BsColors.InkSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(value, style = BsType.Amount.copy(fontSize = 14.sp), color = color)
    }
}

@Composable
private fun CostItemEditor(
    item: SellingCostItem,
    onChange: (SellingCostItem) -> Unit,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(BsRadius.control))
            .border(1.dp, BsColors.Border, RoundedCornerShape(BsRadius.control))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(item.name, style = MaterialTheme.typography.titleSmall, color = BsColors.Ink, modifier = Modifier.weight(1f))
            IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = "খরচ মুছুন", tint = BsColors.InkMuted, modifier = Modifier.size(18.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BsTextField(
                value = item.amount,
                onValueChange = { onChange(item.copy(amount = it)) },
                label = "টাকা",
                prefix = "৳ ",
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            BsDropdownField(
                selected = CostMethodLabels.firstOrNull { it.first == item.method },
                options = CostMethodLabels,
                optionLabel = { it.second },
                onSelect = { onChange(item.copy(method = it.first)) },
                label = "হিসাব",
                modifier = Modifier.weight(1f)
            )
        }
        if (item.method != "Per Unit") {
            BsTextField(
                value = item.units,
                onValueChange = { onChange(item.copy(units = it)) },
                label = if (item.method == "Per Order") "প্রতি অর্ডারে কয়টি" else "কয়টি এককে ভাগ হবে",
                placeholder = "1",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
    }
}
