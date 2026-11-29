package com.bebshaos.app.ui.product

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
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
private val ScreenBg = Color(0xFFF9F7F4)
private val CardBg = Color(0xFFFFFFFF)
private val BrandTerracotta = Color(0xFF8B3A14)
private val TextDark = Color(0xFF2C1810)
private val TextMuted = Color(0xFF8D7B70)
private val BorderColor = Color(0xFFECE7E0)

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
            "স্টকে আছে" -> products.filter { stockOf(it.id) > 0 }
            "স্টক শেষ" -> products.filter { stockOf(it.id) <= 0 }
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
            onTaxRateChange = { viewModel.onProductFieldChanged(taxRate = it) },
            onMinStockChange = { viewModel.onProductFieldChanged(minStock = it) },
            onStatusChange = { viewModel.onProductFieldChanged(status = it) },
            onCategorySelected = { viewModel.onProductFieldChanged(categoryId = it) },
            onSave = viewModel::saveProduct,
            onDismiss = viewModel::dismissAddProductDialog
        )
        return
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBg),
        containerColor = ScreenBg,
        topBar = {
            // Header matching Mockup Screen 3: Back Arrow + পণ্য (Products) + Add (+) Brown Circle Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScreenBg)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextDark
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "পণ্য (Products)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                // Brown Circular Add Button (+) matching Screen 3
                Box(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(36.dp)
                        .background(BrandTerracotta, shape = CircleShape)
                        .clickable { viewModel.showAddProductDialog() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add Product",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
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
            val inStock = products.count { stockOf(it.id) > 0 }
            val outStock = totalCount - inStock

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tab 1: সব (Count)
                StockFilterPill(
                    title = "সব ($totalCount)",
                    isSelected = selectedStockTab == "সব",
                    onClick = { selectedStockTab = "সব" }
                )
                // Tab 2: স্টকে আছে (Count)
                StockFilterPill(
                    title = "স্টকে আছে ($inStock)",
                    isSelected = selectedStockTab == "স্টকে আছে",
                    onClick = { selectedStockTab = "স্টকে আছে" }
                )
                // Tab 3: স্টক শেষ (Count)
                StockFilterPill(
                    title = "স্টক শেষ ($outStock)",
                    isSelected = selectedStockTab == "স্টক শেষ",
                    onClick = { selectedStockTab = "স্টক শেষ" }
                )
            }

            // Search Bar with Filter Icon matching Mockup Screen 3
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                placeholder = {
                    Text(
                        text = "পণ্য খুঁজুন... (নাম, কোড, বারকোড)",
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = TextDark,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    val pContext = androidx.compose.ui.platform.LocalContext.current
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (uiState.searchQuery.isNotBlank()) {
                            IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                com.bebshaos.app.util.BarcodeScannerHelper.scanBarcode(
                                    context = pContext,
                                    onSuccess = { barcode ->
                                        viewModel.onSearchQueryChanged(barcode)
                                    }
                                )
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "Scan Barcode",
                                tint = BrandTerracotta,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardBg,
                    unfocusedContainerColor = CardBg,
                    focusedBorderColor = BrandTerracotta,
                    unfocusedBorderColor = BorderColor
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )

            uiState.errorMessage?.let { msg ->
                ErrorBanner(
                    errorMessage = msg,
                    onDismiss = { viewModel.clearErrorMessage() },
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (filteredProducts.isEmpty() && !uiState.isRefreshing) {
                EmptyStateView(
                    message = if (uiState.searchQuery.isNotBlank()) "কোনো পণ্য পাওয়া যায়নি: \"${uiState.searchQuery}\"" else "কোনো পণ্য নেই। উপরে + আইকনে ক্লিক করে পণ্য যোগ করুন।"
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
                ) {
                    items(filteredProducts, key = { it.id }) { product ->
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
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) BrandTerracotta else CardBg)
            .border(1.dp, if (isSelected) BrandTerracotta else BorderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else TextDark
        )
    }
}

@Composable
private fun ProductItemCardView(
    product: Product,
    stockQuantity: Double,
    onEditClick: () -> Unit
) {
    val stockText = if (stockQuantity % 1.0 == 0.0) stockQuantity.toLong().toString() else stockQuantity.toString()
    val priceFormatted = NumberFormat.getNumberInstance(Locale.US).format(product.sellingPrice)
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderColor, shape = RoundedCornerShape(14.dp))
            .clickable(onClick = onEditClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Product Icon box
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(Color(0xFFF4EDE7), shape = RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null,
                    tint = BrandTerracotta,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subText = buildString {
                    if (!product.sku.isNullOrBlank()) append("SKU: ${product.sku}")
                    if (!product.barcode.isNullOrBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append("বারকোড: ${product.barcode}")
                    }
                    if (isEmpty()) append(product.categoryName ?: "N/A")
                }
                Text(
                    text = subText,
                    fontSize = 11.5.sp,
                    color = TextMuted
                )
                Text(
                    text = if (stockQuantity > 0) "স্টক: $stockText" else "স্টক নেই",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (stockQuantity > 0) Color(0xFF047857) else Color(0xFFDC2626),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            // Price on right + 3 dots icon
            Column(horizontalAlignment = Alignment.End) {
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Product") },
                            onClick = {
                                menuExpanded = false
                                onEditClick()
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "৳ $priceFormatted",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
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

@OptIn(ExperimentalMaterial3Api::class)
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
    onTaxRateChange: (String) -> Unit,
    onMinStockChange: (String) -> Unit,
    onStatusChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var categoryExpanded by remember { mutableStateOf(false) }
    var unitExpanded by remember { mutableStateOf(false) }

    val standardUnitOptions = listOf(
        Pair("pcs", "Pieces (pcs / টি / পিস)"),
        Pair("kg", "Kilogram (কেজি)"),
        Pair("gm", "Gram (গ্রাম)"),
        Pair("litre", "Litre (লিটার)"),
        Pair("dorjon", "Dozen (ডজন)"),
        Pair("bosta", "Sack / Bag (বস্তা)"),
        Pair("packet", "Packet (প্যাকেট)"),
        Pair("box", "Box (বক্স / কার্টুন)"),
        Pair("metre", "Metre (মিটার)"),
        Pair("gaj", "Yard (গজ)"),
        Pair("hali", "Hali (হালি)"),
        Pair("other", "Custom Unit... (কাস্টম একক)")
    )

    val isCustomUnit = uiState.newProductUnit.isNotBlank() &&
            standardUnitOptions.none { it.first == uiState.newProductUnit }

    val selectedUnitLabel = if (isCustomUnit) {
        "Custom (${uiState.newProductUnit})"
    } else {
        standardUnitOptions.firstOrNull { it.first == uiState.newProductUnit }?.second ?: "Pieces (pcs / টি / পিস)"
    }

    val selectedCategoryName = uiState.categories.firstOrNull { it.id == uiState.selectedCategoryId }?.name
        ?: "No Category"

    // Section C & D calculations matching Web App
    val standardCostPresets = listOf(
        "Packaging, Labels & Inserts",
        "Advertising (FB/Insta/Google)",
        "Delivery Subsidy / Shipping",
        "Payment Gateway / COD Fee",
        "Sales Commission",
        "Direct Labour / Finishing",
        "Storage & Shared Overhead"
    )

    var costItems by remember { mutableStateOf<List<SellingCostItem>>(emptyList()) }
    var customExpenseName by remember { mutableStateOf("") }
    var customExpenseMethod by remember { mutableStateOf("Per Unit") }
    var customExpenseMethodExpanded by remember { mutableStateOf(false) }

    val sellingPriceVal = uiState.newProductSellingPrice.toDoubleOrNull() ?: 0.0
    val purchasePriceVal = uiState.newProductPurchasePrice.toDoubleOrNull() ?: 0.0

    // Additional selling costs allocated per unit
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
    val breakEvenPrice = totalCostPerUnit

    val isCalculationIncomplete = sellingPriceVal <= 0.0 || purchasePriceVal <= 0.0

    // Common styling colors from screenshot
    val sectionBorderColor = Color(0xFFF3ECE4)
    val sectionHeaderBg = Color(0xFFFFF8F1)
    val primaryAmber = Color(0xFFD97706)
    val textPrimary = Color(0xFF1E293B)
    val textMutedColor = Color(0xFF64748B)

    val isEditing = uiState.editingProductId != null

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8FAFC)),
        containerColor = Color(0xFFF8FAFC),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEditing) "Edit Product" else "Add New Product",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color(0xFF1E1E1E)
                        )
                        Text(
                            text = if (isEditing) "Update product details in your catalog." else "Enter product details to add it to your catalog.",
                            fontSize = 12.sp,
                            color = textMutedColor
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF1E293B)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 8.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !uiState.isSavingProduct,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Text("Cancel", fontSize = 14.sp, color = textPrimary)
                    }

                    Button(
                        onClick = onSave,
                        enabled = !uiState.isSavingProduct,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = primaryAmber),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (uiState.isSavingProduct) {
                                if (isEditing) "Updating..." else "Creating..."
                            } else {
                                if (isEditing) "Update Product" else "Create Product"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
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
                    ErrorBanner(
                        errorMessage = error,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // ═════════════════════════════════════════════════════════════════════
                // SECTION A: BASIC PRODUCT INFORMATION
                // ═════════════════════════════════════════════════════════════════════
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, sectionBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFFF7ED)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = primaryAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "SECTION A: BASIC PRODUCT INFORMATION",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                                Text(
                                    text = "Core catalog specifications, SKU identifiers, and classification",
                                    fontSize = 10.5.sp,
                                    color = textMutedColor
                                )
                            }
                        }

                        // Product Name
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row {
                                Text("Product Name ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                                Text("*", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                            }
                            OutlinedTextField(
                                value = uiState.newProductName,
                                onValueChange = onNameChange,
                                placeholder = { Text("e.g. Wireless Barcode Scanner", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    focusedBorderColor = primaryAmber
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // SKU Code (Optional) + Generate Button
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("SKU Code (Optional)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable {
                                            val generated = "SKU-" + (100000..999999).random()
                                            onSkuChange(generated)
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = primaryAmber,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text("Generate", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = primaryAmber)
                                }
                            }
                            OutlinedTextField(
                                value = uiState.newProductSku,
                                onValueChange = onSkuChange,
                                placeholder = { Text("Auto-generated if empty", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    focusedBorderColor = primaryAmber
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Barcode / QR Code + Generate Button
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Barcode / QR Code", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable {
                                            val randomBarcode = "200" + (100000000L..999999999L).random()
                                            onBarcodeChange(randomBarcode)
                                            if (uiState.newProductSku.isBlank()) {
                                                onSkuChange("SKU-${randomBarcode.takeLast(6).uppercase()}")
                                            }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QrCode,
                                        contentDescription = null,
                                        tint = Color(0xFF059669),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text("Generate Barcode/QR", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF059669))
                                }
                            }
                            OutlinedTextField(
                                value = uiState.newProductBarcode,
                                onValueChange = onBarcodeChange,
                                placeholder = { Text("Scan or click generate button", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                trailingIcon = {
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
                                        Icon(
                                            imageVector = Icons.Default.QrCodeScanner,
                                            contentDescription = "Scan",
                                            tint = textMutedColor,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    focusedBorderColor = primaryAmber
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "If product lacks a code, click Generate to assign a unique barcode/QR code.",
                                fontSize = 10.5.sp,
                                color = textMutedColor
                            )
                        }

                        // Category Dropdown
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Category", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = selectedCategoryName,
                                    onValueChange = {},
                                    readOnly = true,
                                    shape = RoundedCornerShape(8.dp),
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            modifier = Modifier.clickable { categoryExpanded = !categoryExpanded }
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = Color(0xFFE2E8F0),
                                        focusedBorderColor = primaryAmber
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { categoryExpanded = true }
                                )
                                DropdownMenu(
                                    expanded = categoryExpanded,
                                    onDismissRequest = { categoryExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("No Category") },
                                        onClick = {
                                            onCategorySelected("__CLEAR__")
                                            categoryExpanded = false
                                        }
                                    )
                                    uiState.categories.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat.name) },
                                            onClick = {
                                                onCategorySelected(cat.id)
                                                categoryExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Brand (Optional)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Brand (Optional)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                            OutlinedTextField(
                                value = uiState.newProductBrand,
                                onValueChange = onBrandChange,
                                placeholder = { Text("e.g. Acme Retail", fontSize = 13.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    focusedBorderColor = primaryAmber
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Unit of Measure
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Unit of Measure", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = selectedUnitLabel,
                                    onValueChange = {},
                                    readOnly = true,
                                    shape = RoundedCornerShape(8.dp),
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown,
                                            contentDescription = null,
                                            modifier = Modifier.clickable { unitExpanded = !unitExpanded }
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = Color(0xFFE2E8F0),
                                        focusedBorderColor = primaryAmber
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { unitExpanded = true }
                                )
                                DropdownMenu(
                                    expanded = unitExpanded,
                                    onDismissRequest = { unitExpanded = false }
                                ) {
                                    standardUnitOptions.forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text(opt.second) },
                                            onClick = {
                                                if (opt.first == "other") {
                                                    onUnitChange("")
                                                } else {
                                                    onUnitChange(opt.first)
                                                }
                                                unitExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (isCustomUnit || uiState.newProductUnit.isBlank()) {
                                OutlinedTextField(
                                    value = uiState.newProductUnit,
                                    onValueChange = onUnitChange,
                                    placeholder = { Text("Enter custom unit (e.g. roll, bundle, rim)", fontSize = 13.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = Color(0xFFE2E8F0),
                                        focusedBorderColor = primaryAmber
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Min Stock Alert Level
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Min Stock Alert Level", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                            OutlinedTextField(
                                value = uiState.newProductMinStock,
                                onValueChange = onMinStockChange,
                                placeholder = { Text("0", fontSize = 13.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    focusedBorderColor = primaryAmber
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // ═════════════════════════════════════════════════════════════════════
                // SECTION B: PRICING & PURCHASE COST REFERENCE
                // ═════════════════════════════════════════════════════════════════════
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, sectionBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFECFDF5)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MonetizationOn,
                                    contentDescription = null,
                                    tint = Color(0xFF059669),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "SECTION B: PRICING & PURCHASE COST REFERENCE",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                                Text(
                                    text = "Baseline purchase reference and retail sales pricing",
                                    fontSize = 10.5.sp,
                                    color = textMutedColor
                                )
                            }
                        }

                        // Accounting Principle Banner
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFFBEB))
                                .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(8.dp))
                                .padding(12.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = primaryAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Accounting & Inventory Cost Principle:",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFB45309)
                                    )
                                    Text(
                                        text = "The Purchase Reference Price entered here is a catalog benchmark. Actual financial inventory valuation and Cost of Goods Sold (COGS) are governed by recorded Purchase Orders and BebshaOS's Branch-level Moving Weighted-Average Costing (MWAC) including capitalized landed charges.",
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF92400E),
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }

                        // Target Selling Price (BDT) *
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row {
                                Text("Target Selling Price (BDT) ", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                                Text("*", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                            }
                            OutlinedTextField(
                                value = uiState.newProductSellingPrice,
                                onValueChange = onSellingPriceChange,
                                placeholder = { Text("0.00", fontSize = 13.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    focusedBorderColor = primaryAmber
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Standard POS / ecommerce retail sales price",
                                fontSize = 10.5.sp,
                                color = textMutedColor
                            )
                        }

                        // Purchase Reference Price (BDT)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Purchase Reference Price (BDT)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = textPrimary)
                            OutlinedTextField(
                                value = uiState.newProductPurchasePrice,
                                onValueChange = onPurchasePriceChange,
                                placeholder = { Text("0.00", fontSize = 13.sp) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color(0xFFE2E8F0),
                                    focusedBorderColor = primaryAmber
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Catalog benchmark unit acquisition estimate",
                                fontSize = 10.5.sp,
                                color = textMutedColor
                            )
                        }
                    }
                }

                // ═════════════════════════════════════════════════════════════════════
                // SECTION C: OPTIONAL SELLING & OPERATIONAL COST ESTIMATES
                // ═════════════════════════════════════════════════════════════════════
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, sectionBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFFFBEB)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = primaryAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Section C: Optional Selling & Operational Cost Estimates",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                                Text(
                                    text = "Plan marketing, shipping, gateway, and fulfillment fees. These are purely planning estimates and will never post ledger entries.",
                                    fontSize = 10.5.sp,
                                    color = textMutedColor,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        // Quick Add Standard Categories
                        Text(
                            text = "✨ Quick Add Standard Categories:",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryAmber
                        )

                        // Preset Category Pills
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            standardCostPresets.forEach { preset ->
                                val isAdded = costItems.any { it.name == preset }
                                if (!isAdded) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                                            .background(Color(0xFFF8FAFC))
                                            .clickable {
                                                val defaultMethod = when (preset) {
                                                    "Advertising (FB/Insta/Google)" -> "Per Campaign"
                                                    "Delivery Subsidy / Shipping", "Payment Gateway / COD Fee" -> "Per Order"
                                                    "Storage & Shared Overhead" -> "Shared Overhead"
                                                    else -> "Per Unit"
                                                }
                                                val defaultUnits = when (preset) {
                                                    "Advertising (FB/Insta/Google)" -> "100"
                                                    "Storage & Shared Overhead" -> "500"
                                                    else -> "1"
                                                }
                                                costItems = costItems + SellingCostItem(
                                                    id = "cost_${System.currentTimeMillis()}_${(100..999).random()}",
                                                    name = preset,
                                                    method = defaultMethod,
                                                    amount = "",
                                                    units = defaultUnits
                                                )
                                            }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(
                                            text = "+ $preset",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF334155)
                                        )
                                    }
                                }
                            }
                        }

                        // Added Cost Items List
                        if (costItems.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFAFAFA))
                                    .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                    .padding(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No optional selling costs added. Click any quick-add category above or add a custom category below.",
                                    fontSize = 11.sp,
                                    color = textMutedColor,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    lineHeight = 16.sp
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                costItems.forEach { item ->
                                    Card(
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC)),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(item.name, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                                IconButton(
                                                    onClick = { costItems = costItems.filter { it.id != item.id } },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = Color(0xFFEF4444), modifier = Modifier.size(16.dp))
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedTextField(
                                                    value = item.amount,
                                                    onValueChange = { newAmt ->
                                                        costItems = costItems.map { if (it.id == item.id) it.copy(amount = newAmt) else it }
                                                    },
                                                    label = { Text("Amount (BDT)", fontSize = 10.sp) },
                                                    placeholder = { Text("0.00", fontSize = 11.sp) },
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                    singleLine = true,
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (item.method != "Per Unit") {
                                                    OutlinedTextField(
                                                        value = item.units,
                                                        onValueChange = { newU ->
                                                            costItems = costItems.map { if (it.id == item.id) it.copy(units = newU) else it }
                                                        },
                                                        label = { Text(if (item.method == "Per Order") "Units / Order" else "Batch Units", fontSize = 10.sp) },
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(6.dp),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Add Custom Expense Category Box
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFFF1F5F9), RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("+ Add Custom Expense Category", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = textPrimary)
                                OutlinedTextField(
                                    value = customExpenseName,
                                    onValueChange = { customExpenseName = it },
                                    placeholder = { Text("e.g. Custom influencer gifted boxes", fontSize = 12.sp) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(6.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        unfocusedBorderColor = Color(0xFFE2E8F0),
                                        focusedBorderColor = primaryAmber
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Scope Dropdown
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = customExpenseMethod,
                                        onValueChange = {},
                                        readOnly = true,
                                        shape = RoundedCornerShape(6.dp),
                                        trailingIcon = {
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.clickable { customExpenseMethodExpanded = !customExpenseMethodExpanded })
                                        },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedBorderColor = Color(0xFFE2E8F0),
                                            focusedBorderColor = primaryAmber
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { customExpenseMethodExpanded = true }
                                    )
                                    DropdownMenu(
                                        expanded = customExpenseMethodExpanded,
                                        onDismissRequest = { customExpenseMethodExpanded = false }
                                    ) {
                                        listOf("Per Unit", "Per Order", "Per Campaign", "Shared Overhead").forEach { m ->
                                            DropdownMenuItem(
                                                text = { Text(m) },
                                                onClick = {
                                                    customExpenseMethod = m
                                                    customExpenseMethodExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (customExpenseName.isNotBlank()) {
                                            costItems = costItems + SellingCostItem(
                                                id = "custom_${System.currentTimeMillis()}",
                                                name = customExpenseName.trim(),
                                                method = customExpenseMethod,
                                                amount = "",
                                                units = "1"
                                            )
                                            customExpenseName = ""
                                        }
                                    },
                                    enabled = customExpenseName.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFFBEB),
                                        contentColor = primaryAmber,
                                        disabledContainerColor = Color(0xFFF1F5F9),
                                        disabledContentColor = Color(0xFF94A3B8)
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("+ Add Category", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // ═════════════════════════════════════════════════════════════════════
                // SECTION D: ESTIMATED PROFIT & MARGIN PREVIEW
                // ═════════════════════════════════════════════════════════════════════
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, sectionBorderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFFFBEB)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = primaryAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "SECTION D: ESTIMATED PROFIT & MARGIN PREVIEW",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                                Text(
                                    text = "Pre-sale projection only • Actual profit realized via completed POS / sales orders",
                                    fontSize = 10.5.sp,
                                    color = textMutedColor,
                                    lineHeight = 15.sp
                                )
                            }
                        }

                        // Completeness Pill Tag
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isCalculationIncomplete) Color(0xFFFEF3C7) else Color(0xFFDCFCE7))
                                .border(1.dp, if (isCalculationIncomplete) Color(0xFFFDE68A) else Color(0xFF86EFAC), RoundedCornerShape(16.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCalculationIncomplete) Icons.Default.HelpOutline else Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (isCalculationIncomplete) primaryAmber else Color(0xFF059669),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (isCalculationIncomplete) "Incomplete Inputs" else "Estimate Ready",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCalculationIncomplete) Color(0xFF92400E) else Color(0xFF166534)
                                )
                            }
                        }

                        // Calculation Incomplete Warning Box
                        if (isCalculationIncomplete) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFFFBEB))
                                    .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(8.dp))
                                    .padding(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = primaryAmber, modifier = Modifier.size(14.dp))
                                        Text("Calculation is incomplete:", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                                    }
                                    if (sellingPriceVal <= 0.0) {
                                        Text("• Selling price is not set or zero.", fontSize = 10.5.sp, color = Color(0xFF92400E))
                                    }
                                    if (purchasePriceVal <= 0.0) {
                                        Text("• No purchase reference price or branch inventory average cost entered.", fontSize = 10.5.sp, color = Color(0xFF92400E))
                                    }
                                }
                            }
                        }

                        // 4 Metric KPI Cards Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1. EST. UNIT PROFIT
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("EST. UNIT PROFIT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = textMutedColor)
                                    Text(
                                        text = if (isCalculationIncomplete) "—" else "BDT ${String.format(Locale.US, "%.2f", profitPerUnit)}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (profitPerUnit >= 0) Color(0xFF0F172A) else Color(0xFFEF4444)
                                    )
                                    Text("Selling Price – Total Cost", fontSize = 8.5.sp, color = textMutedColor)
                                }
                            }

                            // 2. EST. PROFIT MARGIN
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("EST. PROFIT MARGIN", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = textMutedColor)
                                    Text(
                                        text = if (profitMarginPct == null) "—" else "${String.format(Locale.US, "%.1f", profitMarginPct)}%",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if ((profitMarginPct ?: 0.0) >= 0) Color(0xFF0F172A) else Color(0xFFEF4444)
                                    )
                                    Text("Profit ÷ Selling Price", fontSize = 8.5.sp, color = textMutedColor)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 3. EST. TOTAL COST / UNIT
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("EST. TOTAL COST / UNIT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = textMutedColor)
                                    Text(
                                        text = "BDT ${String.format(Locale.US, "%.2f", totalCostPerUnit)}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Text("Base Cost + Selling Ops", fontSize = 8.5.sp, color = textMutedColor)
                                }
                            }

                            // 4. BREAK-EVEN PRICE
                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text("BREAK-EVEN PRICE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = textMutedColor)
                                    Text(
                                        text = "BDT ${String.format(Locale.US, "%.2f", breakEvenPrice)}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Text("Zero profit threshold", fontSize = 8.5.sp, color = textMutedColor)
                                }
                            }
                        }

                        // Cost Composition Breakdown (Per Unit) Box
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "COST COMPOSITION BREAKDOWN (PER UNIT)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E293B),
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Text(
                                        text = "BASE: CATALOG REF PRICE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textMutedColor
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("1. Base Product Cost:", fontSize = 11.sp, color = Color(0xFF334155))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFFFEF3C7))
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        ) {
                                            Text("Catalog Reference", fontSize = 9.sp, color = Color(0xFF78350F))
                                        }
                                        Text("BDT ${String.format(Locale.US, "%.2f", purchasePriceVal)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }
                                }

                                if (costItems.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("2. Additional Selling Ops:", fontSize = 11.sp, color = Color(0xFF334155))
                                        Text("BDT ${String.format(Locale.US, "%.2f", additionalSellingCostPerUnit)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(Color(0xFFE2E8F0))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Total Estimated Cost per Unit:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                                    Text("BDT ${String.format(Locale.US, "%.2f", totalCostPerUnit)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Target Selling Price:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                                    Text("BDT ${String.format(Locale.US, "%.2f", sellingPriceVal)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
