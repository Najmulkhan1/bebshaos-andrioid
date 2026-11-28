package com.bebshaos.app.ui.pos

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
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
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
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

// Design Palette
private val ScreenBg = Color(0xFFFBF8F4)
private val CardBg = Color(0xFFFFFFFF)
private val BrandTerracotta = Color(0xFF8B3A14)
private val BrandTerracottaDark = Color(0xFF6E2B0C)
private val TextDark = Color(0xFF2C1810)
private val TextMuted = Color(0xFF8D7B70)
private val BorderColor = Color(0xFFECE7E0)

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

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBg)
            .nestedScroll(nestedScrollConnection),
        containerColor = ScreenBg,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScreenBg)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Header Bar: Hamburger + BebshaOS Logo + Pin Button + Notification + Profile Icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.Menu, contentDescription = "Menu", tint = TextDark)
                    }

                    // Full BebshaOS Logo & Tagline
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.bebshaos_logo),
                            contentDescription = "BebshaOS",
                            modifier = Modifier
                                .height(32.dp)
                                .aspectRatio(1024f / 341f),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit
                        )
                        Text(
                            text = "আপনার ব্যবসা, আরও সহজে",
                            fontSize = 9.5.sp,
                            color = TextMuted
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Pin / Unpin Toggle Button
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(
                                    if (isHeaderPinned) Color(0xFFFFEDE5) else Color(0xFFF3ECE4),
                                    shape = CircleShape
                                )
                                .clickable {
                                    isHeaderPinned = !isHeaderPinned
                                    prefs.edit().putBoolean("is_pos_header_pinned", isHeaderPinned).apply()
                                    if (isHeaderPinned) {
                                        isHeaderVisible = true
                                    }
                                    val toastMsg = if (isHeaderPinned) {
                                        "হেডার পিন করা হয়েছে (স্থায়ী থাকবে)"
                                    } else {
                                        "হেডার আনপিন করা হয়েছে (নিচে স্ক্রোল করলে সরে যাবে)"
                                    }
                                    Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isHeaderPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isHeaderPinned) "আনপিন করুন" else "পিন করুন",
                                tint = if (isHeaderPinned) BrandTerracotta else TextDark,
                                modifier = Modifier
                                    .size(18.dp)
                                    .graphicsLayer {
                                        rotationZ = if (isHeaderPinned) 0f else -30f
                                    }
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color(0xFFF3ECE4), shape = CircleShape)
                                .clickable { onNavigateToNotifications() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = TextDark, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(BrandTerracotta, shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("N", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }

                // Collapsible Header Section: Branch Selector + Search Bar + Category Pills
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
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))

                        // Branch Selector Pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFFF8F3), shape = RoundedCornerShape(12.dp))
                                .border(1.dp, Color(0xFFF3E7DC), shape = RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFFFFEDE5), shape = RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = null, tint = BrandTerracotta, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.selectedBranch?.name ?: "Main Branch (Main Branch)",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text(
                                    text = "Mirpur, Dhaka",
                                    fontSize = 11.sp,
                                    color = TextMuted
                                )
                            }
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = TextMuted)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Search Bar with Barcode Scanner Icon
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    text = "পণ্যের নাম, SKU বা বারকোড দিয়ে খুঁজুন...",
                                    fontSize = 13.sp,
                                    color = TextMuted
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(20.dp))
                            },
                            trailingIcon = {
                                val posContext = LocalContext.current
                                IconButton(
                                    onClick = {
                                        com.bebshaos.app.util.BarcodeScannerHelper.scanBarcode(
                                            context = posContext,
                                            onSuccess = { barcode ->
                                                val product = allProducts.firstOrNull {
                                                    it.barcode.equals(barcode, ignoreCase = true) ||
                                                    it.sku.equals(barcode, ignoreCase = true)
                                                }
                                                if (product != null) {
                                                    onAddToCart(product)
                                                    Toast.makeText(
                                                        posContext,
                                                        "কার্টে যোগ করা হয়েছে: ${product.name}",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } else {
                                                    onSearchQueryChange(barcode)
                                                    Toast.makeText(
                                                        posContext,
                                                        "পণ্য পাওয়া যায়নি: $barcode",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan", tint = BrandTerracotta, modifier = Modifier.size(20.dp))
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
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Categories Row (Horizontal scrollable pills)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                val isSelected = selectedCategory == cat
                                val displayCat = if (cat == "সব পণ্য") "সব পণ্য ($allProductsCount)" else cat
                                val icon = if (cat.startsWith("সব")) Icons.Default.GridView else Icons.Default.Category
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) BrandTerracotta else CardBg)
                                        .border(1.dp, if (isSelected) BrandTerracotta else BorderColor, RoundedCornerShape(12.dp))
                                        .clickable { onSelectCategory(cat) }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else TextDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = displayCat,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else TextDark
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column {
                // Floating Cart Preview Bar if items exist in cart
                if (totalItemsCount > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Button(
                            onClick = onOpenCart,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandTerracotta),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .shadow(4.dp, RoundedCornerShape(16.dp))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "$totalItemsCount টি পণ্য",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "৳ $grandTotalStr",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }
                }

                // Bottom 5-Tab Navigation Bar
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
            // Header Row 1: Sort + Filter + List/Grid Toggle matching mockup
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Sort Pill
                    Row(
                        modifier = Modifier
                            .background(CardBg, shape = RoundedCornerShape(10.dp))
                            .border(1.dp, BorderColor, shape = RoundedCornerShape(10.dp))
                            .clickable { sortByAsc = !sortByAsc }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Sort, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (sortByAsc) "নাম (A-Z)" else "নাম (Z-A)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark
                        )
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                    }

                    // Filter Pill
                    Row(
                        modifier = Modifier
                            .background(CardBg, shape = RoundedCornerShape(10.dp))
                            .border(1.dp, BorderColor, shape = RoundedCornerShape(10.dp))
                            .clickable { /* Filter option toggle */ }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FilterAlt, contentDescription = null, tint = BrandTerracotta, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "ফিল্টার",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark
                        )
                    }
                }

                // View Toggle Pill (List vs Grid) matching mockup terracotta background
                Row(
                    modifier = Modifier
                        .background(BrandTerracotta, shape = RoundedCornerShape(10.dp))
                        .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isListView) Color.White.copy(alpha = 0.25f) else Color.Transparent)
                            .clickable { isListView = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatListBulleted,
                            contentDescription = "List View",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (!isListView) Color.White.copy(alpha = 0.25f) else Color.Transparent)
                            .clickable { isListView = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Grid View",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Title: "পণ্যের তালিকা (124)"
            Text(
                text = "পণ্যের তালিকা (${sortedProducts.size})",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark,
                modifier = Modifier.padding(bottom = 8.dp)
            )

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
                        val stockQty = uiState.stockMap[product.id] ?: 0.0
                        PosProductListItem(
                            product = product,
                            stockQuantity = stockQty,
                            onAddToCart = { onAddToCart(product) }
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
                        val stockQty = uiState.stockMap[product.id] ?: 0.0
                        PosProductGridCard(
                            product = product,
                            stockQuantity = stockQty,
                            onAddToCart = { onAddToCart(product) }
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENT: Product Item in 1-Column List
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PosProductListItem(
    product: Product,
    stockQuantity: Double,
    onAddToCart: () -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale.US)
    val isInStock = stockQuantity > 0
    val isLowStock = isInStock && stockQuantity <= product.minStock

    val stockBgColor = when {
        !isInStock -> Color(0xFFFEE2E2)
        isLowStock -> Color(0xFFFEF3C7)
        else -> Color(0xFFE6F4EA)
    }
    val stockTextColor = when {
        !isInStock -> Color(0xFFB91C1C)
        isLowStock -> Color(0xFFB45309)
        else -> Color(0xFF166534)
    }
    val stockLabel = when {
        !isInStock -> "স্টক শেষ"
        isLowStock -> "কম আছে"
        else -> "স্টকে আছে"
    }
    val productIcon = when {
        product.name.contains("Phone", ignoreCase = true) ||
        product.name.contains("i phone", ignoreCase = true) -> Icons.Default.PhoneIphone
        product.name.contains("Pen", ignoreCase = true) -> Icons.Default.Edit
        product.name.contains("Oil", ignoreCase = true) -> Icons.Default.LocalDrink
        product.name.contains("Milk", ignoreCase = true) -> Icons.Default.BreakfastDining
        product.name.contains("Rice", ignoreCase = true) -> Icons.Default.RiceBowl
        product.name.contains("Cola", ignoreCase = true) -> Icons.Default.LocalDrink
        product.name.contains("Chips", ignoreCase = true) -> Icons.Default.Fastfood
        else -> Icons.Default.Inventory2
    }
    val qtyFormatted = if (stockQuantity % 1.0 == 0.0) "${stockQuantity.toInt()}" else "$stockQuantity"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp))
            .clickable(onClick = onAddToCart),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ── Left: Product Icon ──────────────────────────────────────────
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(
                        Color(0xFFF7F1EC),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = productIcon,
                    contentDescription = null,
                    tint = BrandTerracotta,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // ── Center: Info ────────────────────────────────────────────────
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = product.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "SKU: ${product.sku ?: "N/A"}",
                    fontSize = 11.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!product.categoryName.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFFFF0E6), shape = RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = product.categoryName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFAD4209)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "৳ ${numberFormat.format(product.sellingPrice)}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandTerracotta
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // ── Right: Stock badge + qty pill + add btn ─────────────────────
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Stock badge + MoreVert
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(stockBgColor, shape = RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = stockLabel,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = stockTextColor
                        )
                    }
                    Spacer(modifier = Modifier.width(3.dp))
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }

                // Qty pill with border
                Box(
                    modifier = Modifier
                        .background(Color(0xFFF0FBF4), shape = RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFA8D5B8), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$qtyFormatted ${product.unit}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF166534)
                    )
                }

                // Add button
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .shadow(3.dp, CircleShape)
                        .background(BrandTerracotta, CircleShape)
                        .clickable(onClick = onAddToCart),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENT: Product Card in 2-Column Grid
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PosProductGridCard(
    product: Product,
    stockQuantity: Double,
    onAddToCart: () -> Unit
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale.US)
    val isInStock = stockQuantity > 0
    val isLowStock = isInStock && stockQuantity <= product.minStock

    val stockBgColor = when {
        !isInStock -> Color(0xFFFEE2E2)
        isLowStock -> Color(0xFFFEF3C7)
        else -> Color(0xFFE6F4EA)
    }
    val stockTextColor = when {
        !isInStock -> Color(0xFFB91C1C)
        isLowStock -> Color(0xFFB45309)
        else -> Color(0xFF166534)
    }
    val stockLabel = when {
        !isInStock -> "স্টক শেষ"
        isLowStock -> "কম আছে"
        else -> "স্টকে আছে"
    }
    val productIcon = when {
        product.name.contains("Phone", ignoreCase = true) ||
        product.name.contains("i phone", ignoreCase = true) -> Icons.Default.PhoneIphone
        product.name.contains("Pen", ignoreCase = true) -> Icons.Default.Edit
        product.name.contains("Oil", ignoreCase = true) -> Icons.Default.LocalDrink
        product.name.contains("Milk", ignoreCase = true) -> Icons.Default.BreakfastDining
        product.name.contains("Rice", ignoreCase = true) -> Icons.Default.RiceBowl
        product.name.contains("Cola", ignoreCase = true) -> Icons.Default.LocalDrink
        product.name.contains("Chips", ignoreCase = true) -> Icons.Default.Fastfood
        else -> Icons.Default.Inventory2
    }
    val qtyFormatted = if (stockQuantity % 1.0 == 0.0) "${stockQuantity.toInt()}" else "$stockQuantity"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = RoundedCornerShape(16.dp))
            .clickable(onClick = onAddToCart),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // ── Image area with stock badge (top-right) + icon (center) + add btn ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .background(Color(0xFFF7F1EC), shape = RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Product icon centered
                Icon(
                    imageVector = productIcon,
                    contentDescription = null,
                    tint = BrandTerracotta,
                    modifier = Modifier.size(36.dp)
                )
                // Stock badge top-end
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .background(stockBgColor, shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = stockLabel,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = stockTextColor
                    )
                }
                // Minus placeholder bottom-start
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .size(28.dp)
                        .background(Color(0xFFEDE0D8), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = null,
                        tint = BrandTerracotta,
                        modifier = Modifier.size(14.dp)
                    )
                }
                // Add btn bottom-end
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(32.dp)
                        .shadow(3.dp, CircleShape)
                        .background(BrandTerracotta, CircleShape)
                        .clickable(onClick = onAddToCart),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Name + SKU (minLines=2 ensures equal height across all cards)
            // Product Name
            Text(
                text = product.name,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(2.dp))

            // SKU
            Text(
                text = "SKU: ${product.sku ?: "N/A"}",
                fontSize = 10.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Bottom Row: Price + Qty pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "৳ ${numberFormat.format(product.sellingPrice)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BrandTerracotta
                )

                Box(
                    modifier = Modifier
                        .background(Color(0xFFF0FBF4), shape = RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFFA8D5B8), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "$qtyFormatted ${product.unit}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF166534)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 2. CART REVIEW VIEW (Exact Web App POS Cart Panel Implementation)
// ─────────────────────────────────────────────────────────────────────────────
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

    // Calculate customer ledger due amounts
    val customPaidDouble = paidAmountInput.toDoubleOrNull() ?: 0.0
    val dueAmountVal = if (isDueSale) {
        uiState.cart.grandTotal.subtract(BigDecimal.valueOf(customPaidDouble)).max(BigDecimal.ZERO)
    } else {
        BigDecimal.ZERO
    }
    val dueAmountStr = numberFormat.format(dueAmountVal)
    val paidAmountStr = numberFormat.format(customPaidDouble)

    var customerDropdownExpanded by remember { mutableStateOf(false) }

    // Colors exactly mirroring the web app CSS
    val panelBorder = Color(0xFFE5E7EB)
    val cardBackground = Color(0xFFFFFFFF)
    val primaryAmber = Color(0xFFD97706)
    val amberLight = Color(0xFFFEF3C7)
    val amberDark = Color(0xFF92400E)
    val textLabel = Color(0xFF6B7280)
    val textTitle = Color(0xFF111827)
    val fieldBg = Color(0xFFFFFFFF)
    val fieldBorder = Color(0xFFE5E7EB)
    val errorColor = Color(0xFFDC2626)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF9FAFB)),
        containerColor = Color(0xFFF9FAFB),
        topBar = {
            // Compact Navigation Bar to go back to catalog
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = cardBackground,
                shadowElevation = 0.5.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, panelBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Catalog",
                            tint = textTitle,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "POS Terminal",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = textTitle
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
                .padding(12.dp)
        ) {
            // ── Main Cart Container Card (Exact Web App Panel) ───────────────────
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = cardBackground,
                shadowElevation = 1.dp,
                border = androidx.compose.foundation.BorderStroke(1.dp, panelBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {

                    // 1. Header: Shopping Cart Icon + "Active Cart" + "1 items" pill + "Clear" button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = primaryAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Active Cart",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = textTitle
                            )
                            // Pill: "1 items"
                            Box(
                                modifier = Modifier
                                    .background(amberLight, shape = RoundedCornerShape(20.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "$totalItemsCount items",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = primaryAmber
                                )
                            }
                        }

                        if (uiState.cart.items.isNotEmpty()) {
                            Text(
                                text = "Clear",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF6B7280),
                                modifier = Modifier
                                    .clickable { onClearCart() }
                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = panelBorder, thickness = 1.dp)

                    // 2. Customer Association
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFCFCFC))
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = primaryAmber,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "CUSTOMER ASSOCIATION",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textLabel,
                                    letterSpacing = 0.5.sp
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clickable { onAddCustomerClick() }
                                    .padding(vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Default.PersonAdd,
                                    contentDescription = null,
                                    tint = primaryAmber,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "+ New Customer",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = primaryAmber
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Customer Dropdown Box
                        val isCustomerRequiredAndMissing = isDueSale && uiState.cart.selectedCustomer == null
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { customerDropdownExpanded = true },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isCustomerRequiredAndMissing) Color(0xFFFEF2F2) else fieldBg,
                                border = androidx.compose.foundation.BorderStroke(
                                    if (isCustomerRequiredAndMissing) 1.5.dp else 1.dp,
                                    if (isCustomerRequiredAndMissing) errorColor else fieldBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val currentCust = uiState.cart.selectedCustomer
                                    Text(
                                        text = if (currentCust != null) {
                                            "${currentCust.name} (${currentCust.phone ?: "No Phone"})"
                                        } else if (isCustomerRequiredAndMissing) {
                                            "Select Customer (Required for Credit Sale)"
                                        } else {
                                            "Walk-in Customer"
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = if (isCustomerRequiredAndMissing) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isCustomerRequiredAndMissing) errorColor else textTitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = if (isCustomerRequiredAndMissing) errorColor else textLabel,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            DropdownMenu(
                                expanded = customerDropdownExpanded,
                                onDismissRequest = { customerDropdownExpanded = false },
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .background(cardBackground)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Walk-in Customer", fontSize = 13.sp) },
                                    onClick = {
                                        onSelectCustomer(null)
                                        customerDropdownExpanded = false
                                    }
                                )
                                availableCustomers.forEach { cust ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${cust.name} ${cust.phone?.let { "($it)" } ?: ""}",
                                                fontSize = 13.sp
                                            )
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

                    HorizontalDivider(color = panelBorder, thickness = 1.dp)

                    // 3. Cart Items List
                    if (uiState.cart.items.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.ShoppingCart,
                                contentDescription = null,
                                tint = textLabel.copy(alpha = 0.4f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Cart is empty",
                                fontSize = 13.sp,
                                color = textLabel
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            uiState.cart.items.forEachIndexed { index, item ->
                                if (index > 0) {
                                    HorizontalDivider(color = panelBorder.copy(alpha = 0.6f), thickness = 1.dp)
                                }
                                val maxStock = (uiState.stockMap[item.product.id]?.toInt()) ?: 10
                                CartItemWebRow(
                                    item = item,
                                    maxStock = maxStock,
                                    onUpdatePrice = { onUpdatePrice(item.product.id, it) },
                                    onIncrement = { onUpdateQuantity(item.product.id, item.quantity + 1) },
                                    onDecrement = { onUpdateQuantity(item.product.id, item.quantity - 1) },
                                    onDelete = { onRemoveItem(item.product.id) }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = panelBorder, thickness = 1.dp)

                    // 4. Adjustments: Discount (BDT), Tax (BDT) & Sale Notes
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFFAFAFA))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // DISCOUNT (BDT)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "DISCOUNT (BDT)",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textLabel,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = discountInput,
                                    onValueChange = onDiscountInputChange,
                                    placeholder = { Text("0.00", fontSize = 12.5.sp, color = textLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = fieldBg,
                                        unfocusedContainerColor = fieldBg,
                                        focusedBorderColor = primaryAmber,
                                        unfocusedBorderColor = fieldBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // TAX (BDT)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "TAX (BDT)",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textLabel,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = taxInput,
                                    onValueChange = onTaxInputChange,
                                    placeholder = { Text("0.00", fontSize = 12.5.sp, color = textLabel) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = fieldBg,
                                        unfocusedContainerColor = fieldBg,
                                        focusedBorderColor = primaryAmber,
                                        unfocusedBorderColor = fieldBorder
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Sale notes input
                        OutlinedTextField(
                            value = noteInput,
                            onValueChange = onNoteInputChange,
                            placeholder = {
                                Text(
                                    "Sale notes, order reference, or cashier remarks...",
                                    fontSize = 12.sp,
                                    color = textLabel
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = fieldBg,
                                unfocusedContainerColor = fieldBg,
                                focusedBorderColor = primaryAmber,
                                unfocusedBorderColor = fieldBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = panelBorder, thickness = 1.dp)

                    // 5. Payment Method & Type
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "PAYMENT METHOD & TYPE",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = textLabel,
                                letterSpacing = 0.5.sp
                            )

                            // Credit Sale button pill
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isDueSale) Color(0xFFFEF3C7) else cardBackground,
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isDueSale) primaryAmber else fieldBorder
                                ),
                                modifier = Modifier.clickable {
                                    onToggleDueSale(!isDueSale)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = primaryAmber,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = if (isDueSale) "✓ Credit Sale (Active)" else "+ Credit Sale",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDueSale) Color(0xFFB45309) else textLabel
                                    )
                                }
                            }
                        }

                        // If Credit Sale is Active -> Show Customer Due Ledger
                        if (isDueSale) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFFFBEB),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFDE68A))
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
                                            text = "Customer Due Ledger",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = amberDark
                                        )
                                        Box(
                                            modifier = Modifier
                                                .background(Color(0xFFFDE68A), shape = RoundedCornerShape(12.dp))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "Added to Digital Khata",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF78350F)
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        // Paid Now
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Paid Now",
                                                fontSize = 11.sp,
                                                color = textLabel
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            OutlinedTextField(
                                                value = paidAmountInput,
                                                onValueChange = onPaidAmountChange,
                                                placeholder = { Text("0.00", fontSize = 12.5.sp) },
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                singleLine = true,
                                                shape = RoundedCornerShape(6.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = fieldBg,
                                                    unfocusedContainerColor = fieldBg,
                                                    focusedBorderColor = primaryAmber,
                                                    unfocusedBorderColor = fieldBorder
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }

                                        // Due Amount
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Due Amount",
                                                fontSize = 11.sp,
                                                color = textLabel
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(52.dp),
                                                shape = RoundedCornerShape(6.dp),
                                                color = fieldBg,
                                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFDE68A))
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(horizontal = 12.dp),
                                                    contentAlignment = Alignment.CenterStart
                                                ) {
                                                    Text(
                                                        text = "BDT $dueAmountStr",
                                                        fontSize = 13.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = errorColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Standard Payment Grid: CASH, CARD, BKASH, NAGAD, BANK, OTHER
                            val methods = listOf("CASH", "CARD", "BKASH", "NAGAD", "BANK", "OTHER")
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    methods.take(3).forEach { method ->
                                        PaymentMethodWebButton(
                                            title = method,
                                            isSelected = selectedPaymentMethod == method,
                                            onClick = { onSelectPaymentMethod(method) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    methods.drop(3).forEach { method ->
                                        PaymentMethodWebButton(
                                            title = method,
                                            isSelected = selectedPaymentMethod == method,
                                            onClick = { onSelectPaymentMethod(method) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = panelBorder, thickness = 1.dp)

                    // 6. Totals Breakdown & Complete Sale CTA Button
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Subtotal
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Subtotal:", fontSize = 13.sp, color = textLabel)
                            Text("BDT $subtotalStr", fontSize = 13.sp, color = textLabel)
                        }

                        // Total Amount
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Amount:",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = textTitle
                            )
                            Text(
                                text = "BDT $grandTotalStr",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryAmber
                            )
                        }

                        // If Credit Sale is active, show Paid and Due to Khata breakdown
                        if (isDueSale) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Paid Amount:", fontSize = 12.5.sp, color = textLabel)
                                Text("BDT $paidAmountStr", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF059669))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Due to Khata:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = errorColor)
                                Text("BDT $dueAmountStr", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = errorColor)
                            }
                        }

                        // Submission Error or Validation Warning Banner
                        if (uiState.submissionError != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFEE2E2),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFCA5A5))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Error,
                                        contentDescription = null,
                                        tint = errorColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = uiState.submissionError!!,
                                        color = errorColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        } else if (isDueSale && uiState.cart.selectedCustomer == null) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { customerDropdownExpanded = true },
                                shape = RoundedCornerShape(8.dp),
                                color = Color(0xFFFEF3C7),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFCD34D))
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = Color(0xFFB45309),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "বাকি/ক্রেডিট বিক্রির জন্য কাস্টমার সিলেক্ট করুন",
                                        color = Color(0xFFB45309),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        val context = LocalContext.current

                        // Large CTA Complete Sale Button
                        Button(
                            onClick = {
                                if (isDueSale && uiState.cart.selectedCustomer == null) {
                                    Toast.makeText(context, "বাকি/ক্রেডিট বিক্রির জন্য কাস্টমার সিলেক্ট করা আবশ্যক", Toast.LENGTH_SHORT).show()
                                    customerDropdownExpanded = true
                                }
                                onCompleteSale()
                            },
                            enabled = !uiState.isSubmitting && uiState.cart.items.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryAmber
                            )
                        ) {
                            if (uiState.isSubmitting) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Processing...")
                            } else {
                                Icon(
                                    Icons.Default.Payment,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isDueSale) "Complete Sale (Due: BDT $dueAmountStr)" else "Complete Sale (BDT $grandTotalStr)",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// COMPONENT: CartItemWebRow (Exact Layout of Web App Cart Item)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun CartItemWebRow(
    item: CartItem,
    maxStock: Int,
    onUpdatePrice: (BigDecimal) -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onDelete: () -> Unit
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
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Line 1: Product Name & SKU/Stock on left, Total on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.product.name,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.product.sku ?: "No SKU"} • Stock: $maxStock",
                    fontSize = 11.sp,
                    color = Color(0xFF6B7280)
                )
            }

            Text(
                text = "BDT $lineTotalStr",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827)
            )
        }

        // Hidden Cost Price Strip (password-masked with tap toggle above Rate box)
        if (item.product.purchasePrice > 0.0) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color(0xFFF3F4F6),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isCostRevealed = !isCostRevealed }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ক্রয় মূল্য:",
                        fontSize = 11.sp,
                        color = Color(0xFF6B7280)
                    )
                    Text(
                        text = if (isCostRevealed) {
                            "৳ ${numberFormat.format(item.product.purchasePrice)} (লুকান)"
                        } else {
                            "৳ •••• (দেখুন)"
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF374151)
                    )
                }
            }
        }

        // Line 2: Rate Input on left, Stepper [- 1 +] and Trash on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rate: [ 25 ]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Rate: ",
                    fontSize = 12.sp,
                    color = Color(0xFF6B7280)
                )
                Spacer(modifier = Modifier.width(6.dp))
                BasicTextFieldRateBox(
                    value = priceText,
                    onValueChange = {
                        priceText = it
                        val d = it.toDoubleOrNull() ?: 0.0
                        onUpdatePrice(BigDecimal.valueOf(d))
                    }
                )
            }

            // Stepper: [-] [1] [+] [Delete]
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Minus
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    color = Color(0xFFFFFFFF),
                    modifier = Modifier
                        .size(30.dp)
                        .clickable { onDecrement() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("-", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF374151))
                    }
                }

                // Qty box
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    color = Color(0xFFFFFFFF),
                    modifier = Modifier
                        .width(36.dp)
                        .height(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${item.quantity}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827)
                        )
                    }
                }

                // Plus
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB)),
                    color = Color(0xFFFFFFFF),
                    modifier = Modifier
                        .size(30.dp)
                        .clickable { onIncrement() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("+", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF374151))
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Delete Trash
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete",
                        tint = Color(0xFF6B7280),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BasicTextFieldRateBox(
    value: String,
    onValueChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB)),
        color = Color(0xFFFFFFFF),
        modifier = Modifier
            .width(64.dp)
            .height(28.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onValueChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF111827),
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun PaymentMethodWebButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (isSelected) Color(0xFFD97706) else Color(0xFFFFFFFF),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) Color(0xFFD97706) else Color(0xFFE5E7EB)
        ),
        modifier = modifier
            .height(34.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else Color(0xFF374151)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 3. PAYMENT METHOD VIEW (Screen 1 Right: Select payment, Amount, Submit)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun PaymentMethodView(
    uiState: PosUiState,
    paidAmountInput: String,
    onPaidAmountChange: (String) -> Unit,
    onSelectPaymentOption: (PaymentOption) -> Unit,
    onBackClick: () -> Unit,
    onSubmitSale: () -> Unit,
    modifier: Modifier = Modifier
) {
    val numberFormat = NumberFormat.getNumberInstance(Locale.US)
    val grandTotalStr = numberFormat.format(uiState.cart.grandTotal)
    val subtotalStr = numberFormat.format(uiState.cart.subtotal)
    val discountStr = numberFormat.format(uiState.cart.totalDiscount)

    var noteInput by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf("CASH") }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBg),
        containerColor = ScreenBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScreenBg)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextDark)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "পেমেন্ট পদ্ধতি",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = "বিক্রয়ের মোট পরিমাণ: ৳ $grandTotalStr",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Button(
                    onClick = onSubmitSale,
                    enabled = !uiState.isSubmitting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandTerracotta)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("বিল তৈরি হচ্ছে...")
                    } else {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "বিক্রি সম্পন্ন করুন",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = onBackClick,
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("বাতিল করুন", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            if (uiState.submissionError != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEE2E2)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(
                        text = uiState.submissionError!!,
                        color = Color(0xFFDC2626),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Receipt summary card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderColor, shape = RoundedCornerShape(14.dp)),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = BrandTerracotta, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("সাবটোটাল:", fontSize = 13.sp, color = TextMuted)
                        }
                        Text("৳ $subtotalStr", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("ডিসকাউন্ট:", fontSize = 13.sp, color = TextMuted)
                        Text("- ৳ $discountStr", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF047857))
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = BorderColor)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("মোট পরিমাণ:", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text("৳ $grandTotalStr", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = BrandTerracotta)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text("পেমেন্ট পদ্ধতি নির্বাচন", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(modifier = Modifier.height(10.dp))

            // 6-grid Payment Methods matching Screen 3:
            // 1. নগদ (Cash)
            // 2. কার্ড (Card)
            // 3. bKash
            // 4. Nagad
            // 5. ব্যাংক (Bank)
            // 6. অন্যান্য (Other)
            val paymentMethods = listOf(
                Triple("CASH", "নগদ (Cash)", Icons.Default.Money),
                Triple("CARD", "কার্ড (Card)", Icons.Default.CreditCard),
                Triple("BKASH", "bKash", Icons.Default.Send),
                Triple("NAGAD", "Nagad", Icons.Default.LocalFireDepartment),
                Triple("BANK", "ব্যাংক (Bank)", Icons.Default.AccountBalance),
                Triple("OTHER", "অন্যান্য (Other)", Icons.Default.MoreHoriz)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                items(paymentMethods) { (code, label, icon) ->
                    val isSelected = selectedMethod == code
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) BrandTerracotta else BorderColor,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedMethod = code
                                when (code) {
                                    "CASH" -> onSelectPaymentOption(PaymentOption.CASH)
                                    "CARD" -> onSelectPaymentOption(PaymentOption.CARD)
                                    "BKASH", "NAGAD" -> onSelectPaymentOption(PaymentOption.MOBILE_BANKING)
                                    else -> onSelectPaymentOption(PaymentOption.CASH)
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isSelected) Color(0xFFFFF8F3) else CardBg)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isSelected) BrandTerracotta else when (code) {
                                    "BKASH" -> Color(0xFFE2136E)
                                    "NAGAD" -> Color(0xFFF7941D)
                                    else -> TextDark
                                },
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) BrandTerracotta else TextDark,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // প্রদত্ব পরিমাণ
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("প্রদত্ত পরিমাণ", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Text(
                    text = "সম্পূর্ণ পরিশোধ",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandTerracotta,
                    modifier = Modifier.clickable { onPaidAmountChange(uiState.cart.grandTotal.toString()) }
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = paidAmountInput,
                onValueChange = onPaidAmountChange,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardBg,
                    unfocusedContainerColor = CardBg,
                    focusedBorderColor = BrandTerracotta,
                    unfocusedBorderColor = BorderColor
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // ফেরত (যদি থাকে)
            Text("ফেরত (যদি থাকে)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Spacer(modifier = Modifier.height(6.dp))
            val paidDouble = paidAmountInput.toDoubleOrNull() ?: 0.0
            val grandTotalDouble = uiState.cart.grandTotal.toDouble()
            val change = maxOf(0.0, paidDouble - grandTotalDouble)
            OutlinedTextField(
                value = numberFormat.format(change),
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFF3ECE4),
                    unfocusedContainerColor = Color(0xFFF3ECE4),
                    focusedBorderColor = BorderColor,
                    unfocusedBorderColor = BorderColor
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // লেনদেনের নোট
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.EditNote, contentDescription = null, tint = BrandTerracotta, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("লেনদেনের নোট (ঐচ্ছিক)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it },
                placeholder = { Text("যেমন: কাস্টমার থেকে ক্যাশ পেয়েছি...", fontSize = 12.5.sp, color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardBg,
                    unfocusedContainerColor = CardBg,
                    focusedBorderColor = BrandTerracotta,
                    unfocusedBorderColor = BorderColor
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(20.dp))
        }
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
                    text = "+ নতুন গ্রাহক",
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
                                    .background(Color(0xFFFAFAFA), shape = RoundedCornerShape(8.dp))
                                    .border(1.dp, BorderColor, shape = RoundedCornerShape(8.dp))
                                    .clickable { onSelect(cust) }
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(cust.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextDark)
                                    Text(cust.phone ?: "নম্বর নেই", fontSize = 11.sp, color = TextMuted)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextMuted)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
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
                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = BrandTerracotta)
                Spacer(modifier = Modifier.width(8.dp))
                Text("নতুন গ্রাহক যোগ করুন", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("গ্রাহকের নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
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
            OutlinedButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
