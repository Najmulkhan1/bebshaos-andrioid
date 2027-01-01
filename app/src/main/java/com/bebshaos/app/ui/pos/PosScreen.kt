package com.bebshaos.app.ui.pos

import com.bebshaos.app.ui.theme.bsTextFieldColors
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bebshaos.app.R
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.CartItem
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.model.PaymentOption
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.ui.components.AppNavTab
import com.bebshaos.app.ui.components.BebshaBottomNavBar
import com.bebshaos.app.ui.components.EmptyStateView
import com.bebshaos.app.ui.components.ErrorBanner
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDivider
import com.bebshaos.app.ui.theme.BsFieldLabel
import com.bebshaos.app.ui.theme.BsNotice
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.BsSectionHeader
import com.bebshaos.app.ui.theme.BsSegmented
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsTopBar
import com.bebshaos.app.ui.theme.BsType
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

// Screen aliases for the shared tokens
private val ScreenBg = BsColors.Canvas
private val CardBg = BsColors.Surface
private val BrandTerracotta = BsColors.Brand
private val TextDark = BsColors.Ink
private val TextMuted = BsColors.InkMuted
private val BorderColor = BsColors.Border

enum class PosScreenMode {
    CATALOG,    // Image 2: Grid of products with header, branch, categories
    CART,       // Image 1 (Left & Middle): Cart review with customer select, discount, cash/due toggle
    PAYMENT     // Image 1 (Right): Payment methods (Cash, Card, bKash, Nagad, Bank, etc.)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    viewModel: PosViewModel,
    onNavigateBack: () -> Unit,
    onSaleCompleted: (SaleRecord) -> Unit,
    onNavigateToHome: () -> Unit = onNavigateBack,
    onNavigateToInventory: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToMore: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val availableProducts by viewModel.availableProducts.collectAsStateWithLifecycle()
    val availableCustomers by viewModel.availableCustomers.collectAsStateWithLifecycle()
    val searchQuery by viewModel.productSearchQuery.collectAsStateWithLifecycle()

    var currentMode by remember { mutableStateOf(PosScreenMode.CATALOG) }
    var selectedCategoryFilter by remember { mutableStateOf("সব পণ্য") }
    var showCustomerPicker by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var discountInput by remember { mutableStateOf("") }
    var isPercentageDiscount by remember { mutableStateOf(false) }
    var noteInput by remember { mutableStateOf("") }
    var paidAmountInput by remember { mutableStateOf("") }
    var taxInput by remember { mutableStateOf("") }
    var selectedPaymentMethod by remember { mutableStateOf("CASH") }
    var isDueSaleMode by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.completedSale) {
        uiState.completedSale?.let { sale ->
            onSaleCompleted(sale)
            viewModel.clearCompletedSale()
        }
    }

    // Refresh inventory stocks on entry
    LaunchedEffect(Unit) {
        viewModel.loadInventoryStock()
        viewModel.refreshCatalog()
        viewModel.refreshMetalRates()
    }

    // Categories list - derived only from actual product data
    val categories = remember(availableProducts) {
        val list = mutableListOf("সব পণ্য")
        val cats = availableProducts.mapNotNull { it.categoryName }.filter { it.isNotBlank() }.distinct()
        list.addAll(cats)
        list
    }

    val filteredProducts = remember(availableProducts, selectedCategoryFilter) {
        if (selectedCategoryFilter == "সব পণ্য") availableProducts
        else availableProducts.filter { it.categoryName == selectedCategoryFilter }
    }

    val totalItemsCount = uiState.cart.items.sumOf { it.quantity }
    val numberFormat = NumberFormat.getNumberInstance(Locale.US)
    val grandTotalStr = numberFormat.format(uiState.cart.grandTotal)

    when (currentMode) {
        PosScreenMode.CATALOG -> {
            CatalogView(
                uiState = uiState,
                searchQuery = searchQuery,
                onSearchQueryChange = viewModel::onProductSearchQueryChanged,
                categories = categories,
                selectedCategory = selectedCategoryFilter,
                onSelectCategory = { selectedCategoryFilter = it },
                filteredProducts = filteredProducts,
                allProducts = availableProducts,
                allProductsCount = availableProducts.size,
                onAddToCart = { viewModel.addProductToCart(it) },
                onAddPack = { product, step -> viewModel.addProductToCart(product, step) },
                onRetailSaleChange = viewModel::setRetailSale,
                onOpenCart = { currentMode = PosScreenMode.CART },
                onNavigateBack = onNavigateBack,
                onNavigateToHome = onNavigateToHome,
                onNavigateToInventory = onNavigateToInventory,
                onNavigateToReports = onNavigateToReports,
                onNavigateToMore = onNavigateToMore,
                onNavigateToNotifications = onNavigateToNotifications,
                modifier = modifier
            )
        }
        PosScreenMode.CART, PosScreenMode.PAYMENT -> {
            CartReviewView(
                uiState = uiState,
                availableCustomers = availableCustomers,
                isDueSale = isDueSaleMode,
                onToggleDueSale = { due ->
                    isDueSaleMode = due
                    viewModel.setPaymentOption(if (due) PaymentOption.CREDIT else PaymentOption.CASH)
                },
                discountInput = discountInput,
                onDiscountInputChange = {
                    discountInput = it
                    val d = it.toDoubleOrNull() ?: 0.0
                    viewModel.setOverallDiscount(BigDecimal.valueOf(d))
                },
                taxInput = taxInput,
                onTaxInputChange = {
                    taxInput = it
                    val t = it.toDoubleOrNull() ?: 0.0
                    viewModel.setOverallTax(BigDecimal.valueOf(t))
                },
                noteInput = noteInput,
                onNoteInputChange = {
                    noteInput = it
                    viewModel.setNote(it)
                },
                paidAmountInput = paidAmountInput,
                onPaidAmountChange = {
                    paidAmountInput = it
                    val bd = it.toDoubleOrNull()?.let { d -> BigDecimal.valueOf(d) }
                    viewModel.setCustomPaidAmount(bd)
                },
                selectedPaymentMethod = selectedPaymentMethod,
                onSelectPaymentMethod = { method ->
                    selectedPaymentMethod = method
                    when (method) {
                        "CASH" -> viewModel.setPaymentOption(PaymentOption.CASH)
                        "CARD" -> viewModel.setPaymentOption(PaymentOption.CARD)
                        "BKASH", "NAGAD" -> viewModel.setPaymentOption(PaymentOption.MOBILE_BANKING)
                        else -> viewModel.setPaymentOption(PaymentOption.CASH)
                    }
                },
                onUpdateQuantity = { prodId, qty -> viewModel.updateItemQuantity(prodId, qty) },
                onUpdatePrice = { prodId, price -> viewModel.updateItemPrice(prodId, price) },
                onUpdateSerial = viewModel::updateItemSerial,
                onRemoveItem = { prodId -> viewModel.removeItemFromCart(prodId) },
                onClearCart = { viewModel.clearCart() },
                onSelectCustomer = { cust ->
                    viewModel.selectCustomer(cust)
                    if (cust == null) {
                        isDueSaleMode = false
                        viewModel.setPaymentOption(PaymentOption.CASH)
                    }
                },
                onAddCustomerClick = { showAddCustomerDialog = true },
                onBackClick = { currentMode = PosScreenMode.CATALOG },
                onCompleteSale = { viewModel.submitCheckout() },
                modifier = modifier
            )
        }
    }

    // Customer Picker Dialog
    if (showCustomerPicker) {
        CustomerPickerModal(
            customers = availableCustomers,
            onSelect = {
                viewModel.selectCustomer(it)
                showCustomerPicker = false
            },
            onAddNew = {
                showCustomerPicker = false
                showAddCustomerDialog = true
            },
            onDismiss = { showCustomerPicker = false }
        )
    }

    // Add Customer Dialog
    if (showAddCustomerDialog) {
        AddCustomerQuickModal(
            onSave = { name, phone ->
                viewModel.createCustomerAndSelect(name, phone)
                showAddCustomerDialog = false
            },
            onDismiss = { showAddCustomerDialog = false }
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 1. CATALOG VIEW (Screen 2: Grid of Products with Brown/Terracotta Theme)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun CatalogView(
    uiState: PosUiState,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    filteredProducts: List<Product>,
    allProducts: List<Product> = filteredProducts,
    allProductsCount: Int,
    onAddToCart: (Product) -> Unit,
    onAddPack: (Product, Int) -> Unit = { product, _ -> onAddToCart(product) },
    onRetailSaleChange: (Boolean) -> Unit = {},
    onOpenCart: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToMore: () -> Unit,
    onNavigateToNotifications: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isListView by remember { mutableStateOf(true) }
    var sortByAsc by remember { mutableStateOf(true) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("pos_prefs", Context.MODE_PRIVATE) }
    var isHeaderPinned by rememberSaveable {
        mutableStateOf(prefs.getBoolean("is_pos_header_pinned", false))
    }
    var isHeaderVisible by remember { mutableStateOf(true) }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    val isAtTop = remember {
        derivedStateOf {
            if (isListView) {
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
            } else {
                gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
            }
        }
    }

    LaunchedEffect(isAtTop.value) {
        if (isAtTop.value) {
            isHeaderVisible = true
        }
    }

    val nestedScrollConnection = remember(isHeaderPinned) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isHeaderPinned) {
                    if (!isHeaderVisible) isHeaderVisible = true
                    return Offset.Zero
                }
                // User scrolls up (drags finger down) -> show header
                if (available.y > 8f) {
                    isHeaderVisible = true
                }
                // User scrolls down (drags finger up) -> hide header
                else if (available.y < -8f) {
                    isHeaderVisible = false
                }
                return Offset.Zero
            }
        }
    }

    val sortedProducts = remember(filteredProducts, sortByAsc) {
        if (sortByAsc) filteredProducts.sortedBy { it.name }
        else filteredProducts.sortedByDescending { it.name }
    }

    val totalItemsCount = uiState.cart.items.sumOf { it.quantity }
    val numberFormat = NumberFormat.getNumberInstance(Locale.US)
    val grandTotalStr = numberFormat.format(uiState.cart.grandTotal)

    val posContext = LocalContext.current
    val scanBarcode: () -> Unit = {
        com.bebshaos.app.util.BarcodeScannerHelper.scanBarcode(
            context = posContext,
            onSuccess = { barcode ->
                val product = allProducts.firstOrNull {
                    it.barcode.equals(barcode, ignoreCase = true) ||
                    it.sku.equals(barcode, ignoreCase = true)
                }
                // A pack's own barcode (e.g. a box) adds the whole pack.
                val packMatch = if (product == null) {
                    allProducts.firstNotNullOfOrNull { p ->
                        p.units.firstOrNull { it.barcode.equals(barcode, ignoreCase = true) }?.let { p to it }
                    }
                } else null
                if (packMatch != null) {
                    onAddPack(packMatch.first, packMatch.second.factor)
                    Toast.makeText(
                        posContext,
                        "কার্টে যোগ করা হয়েছে: ${packMatch.first.name} (১ ${packMatch.second.name})",
                        Toast.LENGTH_SHORT
                    ).show()
                } else if (product != null) {
                    onAddToCart(product)
                    Toast.makeText(
                        posContext,
                        "কার্টে যোগ করা হয়েছে: ${product.name}",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    onSearchQueryChange(barcode)
                    Toast.makeText(
                        posContext,
                        "পণ্য পাওয়া যায়নি: $barcode",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBg)
            .nestedScroll(nestedScrollConnection),
        containerColor = ScreenBg,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(BsColors.Surface)) {
                BsTopBar(
                    title = "বিক্রি",
                    subtitle = uiState.selectedBranch?.name,
                    onBack = onNavigateBack,
                    actions = {
                        IconButton(onClick = {
                            isHeaderPinned = !isHeaderPinned
                            prefs.edit().putBoolean("is_pos_header_pinned", isHeaderPinned).apply()
                            if (isHeaderPinned) isHeaderVisible = true
                            val toastMsg = if (isHeaderPinned) {
                                "সার্চ বার স্থির রাখা হয়েছে"
                            } else {
                                "স্ক্রোল করলে সার্চ বার লুকিয়ে যাবে"
                            }
                            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                imageVector = if (isHeaderPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isHeaderPinned) "সার্চ বার আনপিন করুন" else "সার্চ বার পিন করুন",
                                tint = if (isHeaderPinned) BrandTerracotta else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onNavigateToNotifications) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "নোটিফিকেশন", tint = BsColors.InkSecondary)
                        }
                    }
                )

                // Search + categories collapse while scrolling down unless pinned
                AnimatedVisibility(
                    visible = isHeaderPinned || isHeaderVisible || searchQuery.isNotEmpty(),
                    enter = expandVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) + fadeIn(animationSpec = tween(150)),
                    exit = shrinkVertically(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(150))
                ) {
                    Column(modifier = Modifier.background(ScreenBg).padding(top = 12.dp)) {
                        BsTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = "নাম, SKU বা বারকোড",
                            leadingIcon = Icons.Outlined.Search,
                            trailing = {
                                IconButton(onClick = scanBarcode) {
                                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = "বারকোড স্ক্যান", tint = BrandTerracotta, modifier = Modifier.size(22.dp))
                                }
                            },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                BsChip(
                                    label = if (cat == "সব পণ্য") "সব পণ্য · $allProductsCount" else cat,
                                    selected = selectedCategory == cat,
                                    onClick = { onSelectCategory(cat) }
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column {
                // Cart summary bar while the cart has items
                if (totalItemsCount > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BsColors.Surface)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Button(
                            onClick = onOpenCart,
                            shape = RoundedCornerShape(BsRadius.control),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandTerracotta),
                            elevation = null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.ShoppingCart, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "কার্ট দেখুন · $totalItemsCount টি",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = "৳ $grandTotalStr",
                                    style = BsType.Amount,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                BebshaBottomNavBar(
                    currentTab = AppNavTab.SALES,
                    onTabSelected = { navTab ->
                        when (navTab) {
                            AppNavTab.HOME -> onNavigateToHome()
                            AppNavTab.SALES -> { /* Current */ }
                            AppNavTab.INVENTORY -> onNavigateToInventory()
                            AppNavTab.REPORTS -> onNavigateToReports()
                            AppNavTab.MORE -> onNavigateToMore()
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Count, sort and list/grid switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${sortedProducts.size} টি পণ্য",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextDark,
                    modifier = Modifier.weight(1f)
                )
                BsChip(
                    label = if (sortByAsc) "নাম: ক-ঝ" else "নাম: ঝ-ক",
                    selected = false,
                    leadingIcon = Icons.AutoMirrored.Outlined.Sort,
                    onClick = { sortByAsc = !sortByAsc }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(BsRadius.control))
                        .background(BsColors.SurfaceSunken)
                        .padding(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(true to Icons.AutoMirrored.Outlined.FormatListBulleted, false to Icons.Outlined.GridView).forEach { (list, icon) ->
                        val on = isListView == list
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(BsRadius.sm))
                                .background(if (on) BsColors.Surface else Color.Transparent)
                                .clickable { isListView = list },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = if (list) "তালিকা আকারে" else "গ্রিড আকারে",
                                tint = if (on) TextDark else TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (uiState.isJewellery) MetalRateLine(uiState.metalRates)
            if (uiState.isWholesaleShop) {
                BsSegmented(
                    options = listOf("পাইকারি দাম", "খুচরা দাম"),
                    selectedIndex = if (uiState.retailSale) 1 else 0,
                    onSelect = { onRetailSaleChange(it == 1) },
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Products display: List or Grid matching mockups
            if (sortedProducts.isEmpty()) {
                EmptyStateView(
                    message = if (searchQuery.isNotBlank()) "কোনো পণ্য পাওয়া যায়নি: \"$searchQuery\"" else "ক্যাটালগে কোনো পণ্য নেই।"
                )
            } else if (isListView) {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(sortedProducts, key = { it.id }) { product ->
                        val stockQty = if (product.trackStock) uiState.stockMap[product.id] ?: 0.0 else Double.POSITIVE_INFINITY
                        PosProductListItem(
                            product = product,
                            price = product.priceFor(uiState.atWholesale),
                            stockQuantity = stockQty,
                            onAddToCart = { onAddToCart(product) },
                            onAddPack = { step -> onAddPack(product, step) },
                            onFindOtherBrands = onSearchQueryChange
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(2),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(sortedProducts, key = { it.id }) { product ->
                        val stockQty = if (product.trackStock) uiState.stockMap[product.id] ?: 0.0 else Double.POSITIVE_INFINITY
                        PosProductGridCard(
                            product = product,
                            price = product.priceFor(uiState.atWholesale),
                            stockQuantity = stockQty,
                            onAddToCart = { onAddToCart(product) },
                            onFindOtherBrands = onSearchQueryChange
                        )
                    }
                }
            }
        }
    }
}

/** Stock state shared by list and grid items: one label, one tone. */
private fun stockBadge(stockQuantity: Double, minStock: Double, unit: String): Pair<String, BsTone> {
    val qty = if (stockQuantity % 1.0 == 0.0) "${stockQuantity.toInt()}" else "$stockQuantity"
    return when {
        stockQuantity == Double.POSITIVE_INFINITY -> "স্টক লাগে না" to BsTone.Neutral
        stockQuantity <= 0 -> "স্টক শেষ" to BsTone.Danger
        stockQuantity <= minStock -> "কম: $qty $unit" to BsTone.Warning
        else -> "$qty $unit" to BsTone.Success
    }
}

/** First letter of the product name on a neutral tile; no guessed pictures. */
@Composable
private fun ProductInitial(name: String, size: androidx.compose.ui.unit.Dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(BsRadius.sm))
            .background(BsColors.SurfaceSunken),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().take(1).uppercase().ifEmpty { "?" },
            style = MaterialTheme.typography.titleMedium,
            color = BsColors.InkSecondary
        )
    }
}

@Composable
private fun AddToCartButton(onClick: () -> Unit, enabled: Boolean = true) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(BsRadius.control))
            .background(if (enabled) BrandTerracotta else BsColors.SurfaceSunken)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = "কার্টে যোগ করুন",
            tint = if (enabled) Color.White else BsColors.InkDisabled,
            modifier = Modifier.size(22.dp)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENT: Product row (list view)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PosProductListItem(
    product: Product,
    price: Double,
    stockQuantity: Double,
    onAddToCart: () -> Unit,
    onAddPack: (Int) -> Unit = {},
    onFindOtherBrands: (String) -> Unit = {}
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale.US)
    val isInStock = stockQuantity > 0
    val (stockLabel, stockTone) = stockBadge(stockQuantity, product.minStock.toDouble(), product.unit)
    val meta = listOfNotNull(product.sku?.takeIf { it.isNotBlank() }, product.categoryName?.takeIf { it.isNotBlank() })
        .joinToString(" · ")

    BsCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onAddToCart,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            ProductInitial(product.name, 44.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextDark,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PharmacyInfoLines(product)
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "৳ ${numberFormat.format(price)}",
                        style = BsType.Amount,
                        color = TextDark
                    )
                    BsBadge(stockLabel, tone = stockTone)
                }
                if (product.units.isNotEmpty() && product.trackStock && stockQuantity > 0) {
                    Text(
                        text = "স্টক: " + com.bebshaos.app.util.PharmacyText.formatPackQuantity(stockQuantity, product.units, product.unit),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isInStock) {
                    PackAddButtons(product.units, onAdd = onAddPack, modifier = Modifier.padding(top = 2.dp))
                } else {
                    OtherBrandsLink(product, onFindOtherBrands)
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            AddToCartButton(onClick = onAddToCart)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENT: Product card (grid view)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PosProductGridCard(
    product: Product,
    price: Double,
    stockQuantity: Double,
    onAddToCart: () -> Unit,
    onFindOtherBrands: (String) -> Unit = {}
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale.US)
    val isInStock = stockQuantity > 0
    val (stockLabel, stockTone) = stockBadge(stockQuantity, product.minStock.toDouble(), product.unit)

    BsCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onAddToCart,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProductInitial(product.name, 36.dp)
            Spacer(modifier = Modifier.weight(1f))
            BsBadge(stockLabel, tone = stockTone)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = product.name,
            style = MaterialTheme.typography.titleSmall,
            color = TextDark,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = product.sku?.takeIf { it.isNotBlank() } ?: (product.categoryName ?: " "),
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        PharmacyInfoLines(product)
        if (!isInStock) OtherBrandsLink(product, onFindOtherBrands)
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "৳ ${numberFormat.format(price)}",
                style = BsType.Amount,
                color = TextDark,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AddToCartButton(onClick = onAddToCart)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. CART: customer, items, adjustments, payment, totals + complete button
// ─────────────────────────────────────────────────────────────────────────────
private val PaymentMethods = listOf(
    "CASH" to "নগদ টাকা",
    "CARD" to "কার্ড",
    "BKASH" to "bKash",
    "NAGAD" to "Nagad",
    "BANK" to "ব্যাংক",
    "OTHER" to "অন্যান্য"
)

@Composable
private fun CartReviewView(
    uiState: PosUiState,
    availableCustomers: List<Customer>,
    isDueSale: Boolean,
    onToggleDueSale: (Boolean) -> Unit,
    discountInput: String,
    onDiscountInputChange: (String) -> Unit,
    taxInput: String,
    onTaxInputChange: (String) -> Unit,
    noteInput: String,
    onNoteInputChange: (String) -> Unit,
    paidAmountInput: String,
    onPaidAmountChange: (String) -> Unit,
    selectedPaymentMethod: String,
    onSelectPaymentMethod: (String) -> Unit,
    onUpdateQuantity: (String, Int) -> Unit,
    onUpdatePrice: (String, BigDecimal) -> Unit,
    onUpdateSerial: (String, Int, String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearCart: () -> Unit,
    onSelectCustomer: (Customer?) -> Unit,
    onAddCustomerClick: () -> Unit,
    onBackClick: () -> Unit,
    onCompleteSale: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalItemsCount = uiState.cart.items.sumOf { it.quantity }
    val numberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    val subtotalStr = numberFormat.format(uiState.cart.subtotal)
    val grandTotalStr = numberFormat.format(uiState.cart.grandTotal)

    // Credit sale: what is paid now and what goes to the customer's khata
    val customPaidDouble = paidAmountInput.toDoubleOrNull() ?: 0.0
    val dueAmountVal = if (isDueSale) {
        uiState.cart.grandTotal.subtract(BigDecimal.valueOf(customPaidDouble)).max(BigDecimal.ZERO)
    } else {
        BigDecimal.ZERO
    }
    val dueAmountStr = numberFormat.format(dueAmountVal)
    val paidAmountStr = numberFormat.format(customPaidDouble)

    var customerDropdownExpanded by remember { mutableStateOf(false) }
    val isCustomerRequiredAndMissing = isDueSale && uiState.cart.selectedCustomer == null
    val context = LocalContext.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ScreenBg,
        topBar = {
            BsTopBar(
                title = "কার্ট",
                subtitle = if (totalItemsCount > 0) "$totalItemsCount টি পণ্য" else null,
                onBack = onBackClick,
                actions = {
                    if (uiState.cart.items.isNotEmpty()) {
                        BsTextButton(text = "সব মুছুন", onClick = onClearCart, danger = true)
                    }
                }
            )
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth().background(BsColors.Surface)) {
                HorizontalDivider(thickness = 1.dp, color = BsColors.Border)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TotalLine("সাবটোটাল", "৳ $subtotalStr")
                    if (isDueSale) {
                        TotalLine("এখন পরিশোধ", "৳ $paidAmountStr", valueColor = BsColors.Success)
                        TotalLine("খাতায় বাকি", "৳ $dueAmountStr", valueColor = BsColors.Danger)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("মোট", style = MaterialTheme.typography.titleMedium, color = TextDark, modifier = Modifier.weight(1f))
                        Text("৳ $grandTotalStr", style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp, lineHeight = 32.sp), color = TextDark)
                    }

                    if (uiState.submissionError != null) {
                        BsNotice(text = uiState.submissionError!!, icon = Icons.Outlined.Error, tone = BsTone.Danger)
                    } else if (isCustomerRequiredAndMissing) {
                        BsNotice(
                            text = "বাকিতে বিক্রির জন্য গ্রাহক নির্বাচন করুন",
                            icon = Icons.Outlined.Warning,
                            tone = BsTone.Warning,
                            modifier = Modifier.clickable { customerDropdownExpanded = true }
                        )
                    }

                    BsPrimaryButton(
                        text = if (isDueSale) "বিক্রি সম্পন্ন করুন · বাকি ৳ $dueAmountStr" else "বিক্রি সম্পন্ন করুন · ৳ $grandTotalStr",
                        loading = uiState.isSubmitting,
                        enabled = uiState.cart.items.isNotEmpty(),
                        onClick = {
                            if (isCustomerRequiredAndMissing) {
                                Toast.makeText(context, "বাকিতে বিক্রির জন্য গ্রাহক নির্বাচন করা আবশ্যক", Toast.LENGTH_SHORT).show()
                                customerDropdownExpanded = true
                            }
                            onCompleteSale()
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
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
            // ── Customer ──
            BsCard {
                BsSectionHeader(title = "গ্রাহক", actionLabel = "নতুন গ্রাহক", onAction = onAddCustomerClick)
                Spacer(modifier = Modifier.height(10.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    val currentCust = uiState.cart.selectedCustomer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(BsRadius.control))
                            .background(if (isCustomerRequiredAndMissing) BsColors.DangerSubtle else BsColors.Surface)
                            .border(
                                1.dp,
                                if (isCustomerRequiredAndMissing) BsColors.Danger else BsColors.BorderStrong,
                                RoundedCornerShape(BsRadius.control)
                            )
                            .clickable { customerDropdownExpanded = true }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Person, contentDescription = null, tint = TextMuted, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    currentCust != null -> currentCust.name
                                    isCustomerRequiredAndMissing -> "গ্রাহক নির্বাচন করুন"
                                    else -> "সাধারণ ক্রেতা"
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isCustomerRequiredAndMissing) BsColors.Danger else TextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (currentCust?.phone != null) {
                                Text(currentCust.phone, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                        }
                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, tint = TextMuted)
                    }

                    DropdownMenu(
                        expanded = customerDropdownExpanded,
                        onDismissRequest = { customerDropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        DropdownMenuItem(
                            text = { Text("সাধারণ ক্রেতা", style = MaterialTheme.typography.bodyMedium) },
                            onClick = {
                                onSelectCustomer(null)
                                customerDropdownExpanded = false
                            }
                        )
                        availableCustomers.forEach { cust ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(cust.name, style = MaterialTheme.typography.bodyMedium, color = TextDark)
                                        if (cust.phone != null) Text(cust.phone, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                    }
                                },
                                onClick = {
                                    onSelectCustomer(cust)
                                    customerDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // ── Items ──
            BsCard(contentPadding = PaddingValues(0.dp)) {
                if (uiState.cart.items.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.ShoppingCart, contentDescription = null, tint = BsColors.InkDisabled, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("কার্ট খালি", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                        BsTextButton(text = "পণ্য যোগ করুন", onClick = onBackClick)
                    }
                } else {
                    uiState.cart.items.forEachIndexed { index, item ->
                        if (index > 0) BsDivider()
                        val maxStock = if (item.product.trackStock) uiState.stockMap[item.product.id]?.toInt() else null
                        CartItemWebRow(
                            item = item,
                            maxStock = maxStock,
                            onUpdatePrice = { onUpdatePrice(item.product.id, it) },
                            onIncrement = { onUpdateQuantity(item.product.id, item.quantity + 1) },
                            onDecrement = { onUpdateQuantity(item.product.id, item.quantity - 1) },
                            onDelete = { onRemoveItem(item.product.id) },
                            onAddPack = { step -> onUpdateQuantity(item.product.id, item.quantity + step) },
                            onUpdateSerial = { index, text -> onUpdateSerial(item.product.id, index, text) }
                        )
                    }
                }
            }

            // ── Discount, VAT, note ──
            BsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BsTextField(
                        value = discountInput,
                        onValueChange = onDiscountInputChange,
                        label = "ডিসকাউন্ট (৳)",
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    BsTextField(
                        value = taxInput,
                        onValueChange = onTaxInputChange,
                        label = "ভ্যাট / ট্যাক্স (৳)",
                        placeholder = "0",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                BsTextField(
                    value = noteInput,
                    onValueChange = onNoteInputChange,
                    label = "নোট (ঐচ্ছিক)",
                    placeholder = "যেমন: অর্ডার নম্বর বা মন্তব্য"
                )
            }

            // ── Payment ──
            BsCard {
                Text("পেমেন্ট", style = MaterialTheme.typography.titleMedium, color = TextDark)
                Spacer(modifier = Modifier.height(10.dp))
                BsSegmented(
                    options = listOf("এখনই পরিশোধ", "বাকিতে বিক্রি"),
                    selectedIndex = if (isDueSale) 1 else 0,
                    onSelect = { onToggleDueSale(it == 1) }
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (isDueSale) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        BsTextField(
                            value = paidAmountInput,
                            onValueChange = onPaidAmountChange,
                            label = "এখন পরিশোধ (৳)",
                            placeholder = "0",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            BsFieldLabel("খাতায় বাকি")
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .clip(RoundedCornerShape(BsRadius.control))
                                    .background(BsColors.DangerSubtle)
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text("৳ $dueAmountStr", style = BsType.Amount, color = BsColors.Danger)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "বাকি টাকা গ্রাহকের খাতায় যোগ হবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                } else {
                    PaymentMethods.chunked(3).forEachIndexed { rowIndex, row ->
                        if (rowIndex > 0) Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { (method, label) ->
                                PaymentMethodWebButton(
                                    title = label,
                                    isSelected = selectedPaymentMethod == method,
                                    onClick = { onSelectPaymentMethod(method) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalLine(label: String, value: String, valueColor: Color = TextMuted) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextMuted, modifier = Modifier.weight(1f))
        Text(value, style = BsType.Amount.copy(fontSize = 14.sp), color = valueColor)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENT: one cart line — name, pack breakdown, rate, qty stepper, total
// ─────────────────────────────────────────────────────────────────────────────
@Composable
internal fun CartItemWebRow(
    item: CartItem,
    maxStock: Int?,
    onUpdatePrice: (BigDecimal) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onDelete: () -> Unit,
    onAddPack: (Int) -> Unit = {},
    onUpdateSerial: (Int, String) -> Unit = { _, _ -> }
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    val lineTotalStr = numberFormat.format(item.lineTotal)
    var priceText by remember(item.unitPrice) { mutableStateOf(item.unitPrice.stripTrailingZeros().toPlainString()) }
    var isCostRevealed by remember(item.product.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.product.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextDark,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(item.product.sku?.takeIf { it.isNotBlank() }, maxStock?.let { "স্টক $it" }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                if (item.product.units.isNotEmpty()) {
                    Text(
                        text = "= " + com.bebshaos.app.util.PharmacyText.formatPackQuantity(
                            item.quantity.toDouble(), item.product.units, item.product.unit
                        ) + " · রেট প্রতি ${com.bebshaos.app.util.PharmacyText.baseUnitLabel(item.product.unit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BsColors.Info
                    )
                }
                PharmacyInfoLines(item.product)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "৳ $lineTotalStr",
                style = BsType.Amount,
                color = TextDark
            )
        }

        // Purchase price stays hidden until tapped (customer may be looking at the screen)
        if (item.product.purchasePrice > 0.0) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(BsRadius.xs))
                    .clickable { isCostRevealed = !isCostRevealed }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isCostRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isCostRevealed) {
                        "ক্রয় মূল্য ৳ ${numberFormat.format(item.product.purchasePrice)}"
                    } else {
                        "ক্রয় মূল্য দেখুন"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        PackAddButtons(item.product.units, onAdd = onAddPack)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("রেট", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            Spacer(modifier = Modifier.width(8.dp))
            BasicTextFieldRateBox(
                value = priceText,
                onValueChange = {
                    priceText = it
                    val d = it.toDoubleOrNull() ?: 0.0
                    onUpdatePrice(BigDecimal.valueOf(d))
                }
            )
            Spacer(modifier = Modifier.weight(1f))

            // Quantity stepper
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(BsRadius.control))
                    .border(1.dp, BsColors.BorderStrong, RoundedCornerShape(BsRadius.control)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepperButton(icon = Icons.Outlined.Remove, description = "কমান", onClick = onDecrement)
                Text(
                    text = "${item.quantity}",
                    style = BsType.Amount.copy(fontSize = 15.sp),
                    color = TextDark,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(40.dp)
                )
                StepperButton(icon = Icons.Outlined.Add, description = "বাড়ান", onClick = onIncrement)
            }

            Spacer(modifier = Modifier.width(4.dp))
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = "কার্ট থেকে সরান",
                    tint = TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (item.product.trackSerial) SerialFields(item.quantity, item.serials, onUpdateSerial)
    }
}

/** One box per piece, each with its own camera button. */
@Composable
private fun SerialFields(quantity: Int, serials: List<String>, onChange: (Int, String) -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(quantity) { i ->
            BsTextField(
                value = serials.getOrElse(i) { "" },
                onValueChange = { onChange(i, it.take(60)) },
                placeholder = "IMEI / সিরিয়াল ${i + 1}",
                trailing = {
                    IconButton(onClick = {
                        com.bebshaos.app.util.BarcodeScannerHelper.scanBarcode(context, onSuccess = { onChange(i, it.take(60)) })
                    }) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = "IMEI স্ক্যান করুন", tint = BrandTerracotta, modifier = Modifier.size(20.dp))
                    }
                }
            )
        }
    }
}

@Composable
private fun StepperButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = description, tint = TextDark, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun BasicTextFieldRateBox(
    value: String,
    onValueChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .width(84.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(BsRadius.control))
            .background(BsColors.Surface)
            .border(1.dp, BsColors.BorderStrong, RoundedCornerShape(BsRadius.control))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = onValueChange,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            textStyle = BsType.Amount.copy(fontSize = 14.sp, color = TextDark, textAlign = TextAlign.Center),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(BrandTerracotta),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun PaymentMethodWebButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(BsRadius.control))
            .background(if (isSelected) BsColors.BrandSubtle else BsColors.Surface)
            .border(
                if (isSelected) 1.5.dp else 1.dp,
                if (isSelected) BrandTerracotta else BsColors.BorderStrong,
                RoundedCornerShape(BsRadius.control)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = if (isSelected) BsColors.BrandStrong else TextDark
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENT: Customer Picker Modal
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun CustomerPickerModal(
    customers: List<Customer>,
    onSelect: (Customer) -> Unit,
    onAddNew: () -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(customers, search) {
        if (search.isBlank()) customers
        else customers.filter {
            it.name.contains(search, ignoreCase = true) ||
            (it.phone ?: "").contains(search)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("গ্রাহক নির্বাচন করুন", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    text = "নতুন গ্রাহক",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandTerracotta,
                    modifier = Modifier.clickable { onAddNew() }
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("গ্রাহকের নাম বা ফোন নম্বর...", fontSize = 12.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("কোনো গ্রাহক পাওয়া যায়নি", color = TextMuted, fontSize = 13.sp)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        filtered.forEach { cust ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(BsColors.Surface, shape = RoundedCornerShape(8.dp))
                                    .border(1.dp, BorderColor, shape = RoundedCornerShape(8.dp))
                                    .clickable { onSelect(cust) }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(cust.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextDark)
                                    Text(cust.phone ?: "নম্বর নেই", fontSize = 11.5.sp, color = TextMuted)
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = TextMuted)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENT: Add Customer Quick Modal
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun AddCustomerQuickModal(
    onSave: (name: String, phone: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = null, tint = BrandTerracotta)
                Spacer(modifier = Modifier.width(8.dp))
                Text("নতুন গ্রাহক যোগ করুন", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("গ্রাহকের নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(BsRadius.control),
                colors = ButtonDefaults.buttonColors(containerColor = BrandTerracotta),
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), phone.trim().ifBlank { null })
                    }
                }
            ) {
                Text("সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
