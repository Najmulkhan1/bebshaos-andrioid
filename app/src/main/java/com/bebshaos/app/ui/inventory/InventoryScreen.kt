package com.bebshaos.app.ui.inventory

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.bebshaos.app.R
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.derivedStateOf
import android.content.Context
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.InventoryItem
import com.bebshaos.app.ui.components.AppNavTab
import com.bebshaos.app.ui.components.BebshaBottomNavBar

// Visual palette exactly matching BebshaOS Inventory Design Mockup
private val BgCanvas = Color(0xFFF9F7F4)
private val BgCard = Color(0xFFFFFFFF)
private val BorderColor = Color(0xFFECE7E0)
private val BrandDarkBrown = Color(0xFF5D2E12)
private val BrandBrownBtn = Color(0xFF8B3A13)
private val BrandOrange = Color(0xFFEA580C)
private val TextDark = Color(0xFF1C1917)
private val TextMuted = Color(0xFF78716C)
private val TextLight = Color(0xFF9CA3AF)

// Status Badges Colors
private val BadgeGreenBg = Color(0xFFDCFCE7)
private val BadgeGreenText = Color(0xFF15803D)
private val BadgeAmberBg = Color(0xFFFEF3C7)
private val BadgeAmberText = Color(0xFFB45309)
private val BadgeRedBg = Color(0xFFFEE2E2)
private val BadgeRedText = Color(0xFFDC2626)

@Composable
fun InventoryScreen(
    viewModel: InventoryViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToHome: () -> Unit = {},
    onNavigateToPos: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToMore: () -> Unit = {},
    onNavigateToAddProduct: (String?) -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val prefs = remember { context.getSharedPreferences("inventory_prefs", Context.MODE_PRIVATE) }
    var isHeaderPinned by rememberSaveable {
        mutableStateOf(prefs.getBoolean("is_inventory_header_pinned", false))
    }
    var isHeaderVisible by remember { mutableStateOf(true) }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()

    val isAtTop = remember {
        derivedStateOf {
            if (state.isGridView) {
                gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
            } else {
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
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

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var quickStockInItem by remember { mutableStateOf<InventoryItem?>(null) }
    var adjustStockItem by remember { mutableStateOf<InventoryItem?>(null) }
    var scannedNotFoundBarcode by remember { mutableStateOf<String?>(null) }
    val selectedItemIds = remember { mutableStateListOf<String>() }

    LaunchedEffect(state.successMessage) {
        state.successMessage?.let { msg ->
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
            viewModel.clearMessages()
        }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { err ->
            val friendlyMsg = com.bebshaos.app.ui.components.formatUserFriendlyError(err)
            android.widget.Toast.makeText(context, friendlyMsg, android.widget.Toast.LENGTH_LONG).show()
            viewModel.clearMessages()
        }
    }

    Scaffold(
        bottomBar = {
            BebshaBottomNavBar(
                currentTab = AppNavTab.INVENTORY,
                onTabSelected = { tab ->
                    when (tab) {
                        AppNavTab.HOME -> onNavigateToHome()
                        AppNavTab.SALES -> onNavigateToPos()
                        AppNavTab.INVENTORY -> { /* already here */ }
                        AppNavTab.REPORTS -> onNavigateToReports()
                        AppNavTab.MORE -> onNavigateToMore()
                    }
                }
            )
        },
        containerColor = BgCanvas,
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ─── 1. TOP APP BAR (BebshaOS Logo, Store, Bell, Avatar) ─────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Menu",
                        tint = TextDark,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Full BebshaOS Logo & Tagline
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.bebshaos_logo),
                        contentDescription = "BebshaOS",
                        modifier = Modifier
                            .height(34.dp)
                            .aspectRatio(1024f / 341f),
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.CenterStart
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "আপনার ব্যবসা, আরও সহজে",
                        fontSize = 10.5.sp,
                        color = TextMuted
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Pin / Unpin Toggle Button
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            if (isHeaderPinned) Color(0xFFFFEDE5) else Color(0xFFF3ECE4),
                            shape = CircleShape
                        )
                        .clickable {
                            isHeaderPinned = !isHeaderPinned
                            prefs.edit().putBoolean("is_inventory_header_pinned", isHeaderPinned).apply()
                            if (isHeaderPinned) {
                                isHeaderVisible = true
                            }
                            val toastMsg = if (isHeaderPinned) {
                                "হেডার পিন করা হয়েছে (স্থায়ী থাকবে)"
                            } else {
                                "হেডার আনপিন করা হয়েছে (নিচে স্ক্রোল করলে সরে যাবে)"
                            }
                            android.widget.Toast.makeText(context, toastMsg, android.widget.Toast.LENGTH_SHORT).show()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isHeaderPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isHeaderPinned) "আনপিন করুন" else "পিন করুন",
                        tint = if (isHeaderPinned) BrandBrownBtn else TextDark,
                        modifier = Modifier
                            .size(17.dp)
                            .graphicsLayer {
                                rotationZ = if (isHeaderPinned) 0f else -30f
                            }
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Bell with notification red dot
                Box(contentAlignment = Alignment.TopEnd) {
                    IconButton(
                        onClick = onNavigateToNotifications,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = TextDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp, end = 6.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color.Red)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF8B4513)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "N",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Collapsible Header Section: Screen Title + Action Buttons + Stat Cards + Status Filters + Search Bar + Category Chips
            AnimatedVisibility(
                visible = isHeaderPinned || isHeaderVisible || state.searchQuery.isNotEmpty(),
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // ─── 2. SCREEN TITLE & ACTION BUTTONS (ইম্পোর্ট, + নতুন পণ্য) ──────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = BrandDarkBrown,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "ইনভেন্টরি",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text(
                                    text = "আপনার সকল পণ্য, স্টক এবং মজুদের সম্পূর্ণ নিয়ন্ত্রণ",
                                    fontSize = 10.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // ইম্পোর্ট Button
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BgCard)
                                    .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                                    .clickable { /* Import */ }
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Upload,
                                    contentDescription = null,
                                    tint = TextDark,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "ইম্পোর্ট",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextDark
                                )
                            }

                            // + নতুন পণ্য Button
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BrandBrownBtn)
                                    .clickable { onNavigateToAddProduct(null) }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "নতুন পণ্য",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // ─── 3. 4 TOP STAT CARDS (মোট পণ্য, স্টকে আছে, স্টক শেষ, কম স্টক) ─
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TopStatMiniCard(
                            title = "মোট পণ্য",
                            count = state.totalProductCount.toString(),
                            growth = "↑ +12%",
                            growthColor = BadgeGreenText,
                            iconBg = Color(0xFFDCFCE7),
                            iconTint = Color(0xFF16A34A),
                            modifier = Modifier.weight(1f)
                        )

                        TopStatMiniCard(
                            title = "স্টকে আছে",
                            count = state.inStockCount.toString(),
                            growth = "↑ +8%",
                            growthColor = BadgeGreenText,
                            iconBg = Color(0xFFFEF3C7),
                            iconTint = Color(0xFFD97706),
                            modifier = Modifier.weight(1f)
                        )

                        TopStatMiniCard(
                            title = "স্টক শেষ",
                            count = state.outOfStockCount.toString(),
                            growth = "↓ +4%",
                            growthColor = BadgeRedText,
                            iconBg = Color(0xFFFEE2E2),
                            iconTint = Color(0xFFDC2626),
                            modifier = Modifier.weight(1f)
                        )

                        TopStatMiniCard(
                            title = "কম স্টক",
                            count = state.lowStockCount.toString(),
                            growth = "↓ +2%",
                            growthColor = BadgeRedText,
                            iconBg = Color(0xFFDBEAFE),
                            iconTint = Color(0xFF2563EB),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // ─── 4. STATUS FILTER PILL TABS ──────────────────────────────────
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StatusFilterChip(
                            label = "সব পণ্য (${state.totalProductCount})",
                            icon = Icons.Default.GridView,
                            isSelected = state.stockFilter == StockFilter.ALL,
                            onClick = { viewModel.setStockFilter(StockFilter.ALL) }
                        )

                        StatusFilterChip(
                            label = "স্টকে আছে (${state.inStockCount})",
                            icon = Icons.Outlined.Inventory2,
                            isSelected = state.stockFilter == StockFilter.IN_STOCK,
                            onClick = { viewModel.setStockFilter(StockFilter.IN_STOCK) }
                        )

                        StatusFilterChip(
                            label = "কম স্টক (${state.lowStockCount})",
                            icon = Icons.Outlined.Schedule,
                            isSelected = state.stockFilter == StockFilter.LOW_STOCK,
                            onClick = { viewModel.setStockFilter(StockFilter.LOW_STOCK) }
                        )

                        StatusFilterChip(
                            label = "স্টক শেষ (${state.outOfStockCount})",
                            icon = Icons.Default.WarningAmber,
                            isSelected = state.stockFilter == StockFilter.OUT_OF_STOCK,
                            onClick = { viewModel.setStockFilter(StockFilter.OUT_OF_STOCK) }
                        )
                    }

                    // ─── 5. SEARCH & SCANNER BAR ─────────────────────────────────────
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgCard)
                            .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = TextLight,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(modifier = Modifier.weight(1f)) {
                            if (state.searchQuery.isEmpty()) {
                                Text(
                                    text = "পণ্যের নাম, SKU বা বারকোড দিয়ে খুঁজুন...",
                                    fontSize = 12.sp,
                                    color = TextLight
                                )
                            }
                            BasicTextField(
                                value = state.searchQuery,
                                onValueChange = { viewModel.onSearchChange(it) },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontSize = 12.sp,
                                    color = TextDark
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan",
                            tint = BrandOrange,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    com.bebshaos.app.util.BarcodeScannerHelper.scanBarcode(
                                        context = context,
                                        onSuccess = { barcode ->
                                            viewModel.onSearchChange(barcode)
                                            val matchingProduct = state.allProducts.firstOrNull {
                                                it.barcode.equals(barcode, ignoreCase = true) ||
                                                it.sku.equals(barcode, ignoreCase = true)
                                            }
                                            if (matchingProduct == null && state.items.none { it.sku.equals(barcode, ignoreCase = true) }) {
                                                scannedNotFoundBarcode = barcode
                                            } else {
                                                android.widget.Toast.makeText(
                                                    context,
                                                    "পণ্য পাওয়া গেছে!",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                }
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Filters",
                            tint = TextDark,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // ─── 6. CATEGORY CHIPS ROW (Categories from Database) ───────────
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CategoryChip(
                            name = "সব ক্যাটাগরি",
                            icon = "⊞",
                            isSelected = state.selectedCategory == null,
                            onClick = { viewModel.selectCategory(null) }
                        )

                        // Only real categories from the database
                        val catList = if (state.categories.isNotEmpty()) {
                            state.categories.map { it.name }.distinct()
                        } else {
                            state.allProducts.mapNotNull { it.categoryName }.filter { it.isNotBlank() }.distinct()
                        }

                        catList.forEach { catName ->
                            val isSel = state.selectedCategory == catName
                            CategoryChip(
                                name = catName,
                                icon = "🏷️",
                                isSelected = isSel,
                                onClick = { viewModel.selectCategory(if (isSel) null else catName) }
                            )
                        }
                    }
                }
            }

            // ─── 7. SORTING & VIEW MODE TOGGLE (Grid vs List) ────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sort dropdown
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(BgCard)
                            .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                            .clickable { sortMenuExpanded = true }
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.selectedSort,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        listOf(
                            "নাম (A-Z)",
                            "নাম (Z-A)",
                            "দাম: কম থেকে বেশি",
                            "দাম: বেশি থেকে কম",
                            "স্টক: বেশি থেকে কম",
                            "স্টক: কম থেকে বেশি"
                        ).forEach { sortOption ->
                            DropdownMenuItem(
                                text = { Text(sortOption, fontSize = 12.sp) },
                                onClick = {
                                    viewModel.setSort(sortOption)
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                // Grid / List View Toggle buttons
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(BgCard)
                        .border(1.dp, BorderColor, RoundedCornerShape(8.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                            .background(if (state.isGridView) BrandBrownBtn else Color.Transparent)
                            .clickable { if (!state.isGridView) viewModel.toggleViewMode() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = "Grid",
                            tint = if (state.isGridView) Color.White else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                            .background(if (!state.isGridView) BrandBrownBtn else Color.Transparent)
                            .clickable { if (state.isGridView) viewModel.toggleViewMode() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = "List",
                            tint = if (!state.isGridView) Color.White else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // ─── 8. FILTERED & SORTED ITEMS LIST / GRID ──────────────────────
            val filteredItems = remember(
                state.items,
                state.searchQuery,
                state.stockFilter,
                state.selectedCategory,
                state.selectedSort
            ) {
                var list = state.items

                // Filter by Search Query (Name, SKU, or Barcode)
                if (state.searchQuery.isNotBlank()) {
                    val q = state.searchQuery.trim().lowercase()
                    list = list.filter { item ->
                        item.productName.lowercase().contains(q) ||
                        item.sku?.lowercase()?.contains(q) == true ||
                        item.barcode?.lowercase()?.contains(q) == true
                    }
                }

                // Filter by Stock status
                list = when (state.stockFilter) {
                    StockFilter.ALL -> list
                    StockFilter.IN_STOCK -> list.filter { it.quantity > it.minStock }
                    StockFilter.LOW_STOCK -> list.filter { it.quantity > 0 && it.quantity <= it.minStock }
                    StockFilter.OUT_OF_STOCK -> list.filter { it.quantity <= 0 }
                }

                // Filter by Category
                if (state.selectedCategory != null) {
                    list = list.filter { it.categoryName?.equals(state.selectedCategory, ignoreCase = true) == true }
                }

                // Sorting
                when (state.selectedSort) {
                    "নাম (A-Z)" -> list.sortedBy { it.productName.lowercase() }
                    "নাম (Z-A)" -> list.sortedByDescending { it.productName.lowercase() }
                    "দাম: কম থেকে বেশি" -> list.sortedBy { it.sellingPrice }
                    "দাম: বেশি থেকে কম" -> list.sortedByDescending { it.sellingPrice }
                    "স্টক: বেশি থেকে কম" -> list.sortedByDescending { it.quantity }
                    "স্টক: কম থেকে বেশি" -> list.sortedBy { it.quantity }
                    else -> list
                }
            }

            if (state.isLoading && filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = BrandOrange)
                }
            } else if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = TextLight,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "কোনো পণ্য পাওয়া যায়নি",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMuted
                        )
                    }
                }
            } else {
                if (state.isGridView) {
                    // Grid View (2 columns)
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            InventoryGridCard(
                                item = item,
                                onQuickStockIn = { quickStockInItem = item },
                                onAdjustStock = { adjustStockItem = item }
                            )
                        }
                    }
                } else {
                    // List View (Matching mockup)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val isChecked = selectedItemIds.contains(item.id)
                            InventoryListItemCard(
                                item = item,
                                isChecked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) selectedItemIds.add(item.id) else selectedItemIds.remove(item.id)
                                },
                                onQuickStockIn = { quickStockInItem = item },
                                onAdjustStock = { adjustStockItem = item }
                            )
                        }
                    }
                }
            }
        }
    }

    // ─── QUICK STOCK IN DIALOG ───────────────────────────────────────────────
    quickStockInItem?.let { item ->
        var addQtyText by remember { mutableStateOf("10") }
        AlertDialog(
            onDismissRequest = { quickStockInItem = null },
            title = {
                Text(text = "স্টক যোগ করুন: ${item.productName}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = "শাখা: ${item.branchName ?: state.selectedBranchName} | বর্তমান স্টক: ${item.quantity.toInt()} ${item.unit}",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = addQtyText,
                        onValueChange = { addQtyText = it },
                        label = { Text("নতুন যোগ করার পরিমাণ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = addQtyText.toDoubleOrNull() ?: 0.0
                        if (qty > 0) {
                            viewModel.stockIn(item.productId, item.branchId, qty, "Quick restock")
                        }
                        quickStockInItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange)
                ) {
                    Text("যোগ করুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { quickStockInItem = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // ─── ADJUST STOCK DIALOG ─────────────────────────────────────────────────
    adjustStockItem?.let { item ->
        var newQtyText by remember { mutableStateOf(item.quantity.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { adjustStockItem = null },
            title = {
                Text(text = "স্টক সমন্বয় (অডিট)", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(text = "পণ্য: ${item.productName}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "শাখা: ${item.branchName ?: state.selectedBranchName} | বর্তমান স্টক: ${item.quantity.toInt()} ${item.unit}",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newQtyText,
                        onValueChange = { newQtyText = it },
                        label = { Text("সঠিক বর্তমান সংখ্যা") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = newQtyText.toDoubleOrNull() ?: 0.0
                        viewModel.adjustStock(item.productId, item.branchId, qty, "Manual Inventory Audit")
                        adjustStockItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandDarkBrown)
                ) {
                    Text("আপডেট করুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { adjustStockItem = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // ─── SCANNED BARCODE NOT FOUND DIALOG ────────────────────────────────────
    scannedNotFoundBarcode?.let { barcodeVal ->
        AlertDialog(
            onDismissRequest = { scannedNotFoundBarcode = null },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = null,
                        tint = BrandOrange,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("পণ্য পাওয়া যায়নি", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column {
                    Text(
                        text = "স্ক্যানকৃত বারকোড:",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = barcodeVal,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "এই বারকোডের কোনো পণ্য বর্তমান তালিকায় নেই। আপনি কি এই বারকোড দিয়ে নতুন পণ্য যোগ করতে চান?",
                        fontSize = 13.sp,
                        color = TextDark,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val code = barcodeVal
                        scannedNotFoundBarcode = null
                        onNavigateToAddProduct(code)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange)
                ) {
                    Text("নতুন পণ্য যোগ করুন")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { scannedNotFoundBarcode = null }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

// ─── REUSABLE COMPONENTS ─────────────────────────────────────────────────────

@Composable
private fun TopStatMiniCard(
    title: String,
    count: String,
    growth: String,
    growthColor: Color,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Spacer(modifier = Modifier.width(5.dp))

                Text(
                    text = title,
                    fontSize = 10.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = count,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = growth,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = growthColor
            )
        }
    }
}

@Composable
private fun StatusFilterChip(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) BrandBrownBtn else BgCard)
            .border(1.dp, if (isSelected) BrandBrownBtn else BorderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isSelected) Color.White else TextMuted,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else TextDark
        )
    }
}

@Composable
private fun CategoryChip(
    name: String,
    icon: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) BrandOrange else BgCard)
            .border(1.dp, if (isSelected) BrandOrange else BorderColor, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = icon,
            fontSize = 11.sp
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = name,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else TextDark
        )
    }
}

@Composable
private fun InventoryListItemCard(
    item: InventoryItem,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onQuickStockIn: () -> Unit,
    onAdjustStock: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val statusBadgeText = when {
        item.quantity <= 0 -> "⚠️ স্টক শেষ"
        item.quantity <= item.minStock -> "🕒 কম স্টক"
        else -> "🟢 স্টকে আছে"
    }

    val badgeBg = when {
        item.quantity <= 0 -> BadgeRedBg
        item.quantity <= item.minStock -> BadgeAmberBg
        else -> BadgeGreenBg
    }

    val badgeText = when {
        item.quantity <= 0 -> BadgeRedText
        item.quantity <= item.minStock -> BadgeAmberText
        else -> BadgeGreenText
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checkbox
            Checkbox(
                checked = isChecked,
                onCheckedChange = onCheckedChange,
                colors = CheckboxDefaults.colors(
                    checkedColor = BrandOrange,
                    uncheckedColor = TextLight
                ),
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            // Product Icon Squircle Thumbnail
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFF3EB)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null,
                    tint = BrandOrange,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Center: Name, SKU, Category Tag, Price
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.productName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val codeText = buildString {
                    append("SKU: ${item.sku ?: "N/A"}")
                    if (!item.barcode.isNullOrBlank()) {
                        append(" • বারকোড: ${item.barcode}")
                    }
                }
                Text(
                    text = codeText,
                    fontSize = 10.sp,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(2.dp))

                item.categoryName?.let { cat ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFFFF7ED))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = cat,
                            fontSize = 9.sp,
                            color = BrandOrange,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                }

                Text(
                    text = "৳ ${String.format(java.util.Locale.US, "%.2f", item.sellingPrice)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Right: Status badge, Quantity, Branch, Actions
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                // Status Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeBg)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = statusBadgeText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeText
                    )
                }

                // Quantity Text
                Text(
                    text = "${item.quantity.toInt()} ${item.unit}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = badgeText
                )

                // Branch
                Text(
                    text = "📍 ${item.branchName ?: "Main Branch"}",
                    fontSize = 8.sp,
                    color = TextLight
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 3-dots more menu
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More",
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("স্টক ইন / মাল জমা", fontSize = 12.sp) },
                                onClick = {
                                    showMenu = false
                                    onQuickStockIn()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("স্টক সমন্বয় (অডিট)", fontSize = 12.sp) },
                                onClick = {
                                    showMenu = false
                                    onAdjustStock()
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Quick Add Orange "+" Button
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(BrandOrange)
                            .clickable(onClick = onQuickStockIn),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Quick Add",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryGridCard(
    item: InventoryItem,
    onQuickStockIn: () -> Unit,
    onAdjustStock: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFFFF4EC)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null,
                    tint = BrandOrange,
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = item.productName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val gridCodeText = if (!item.barcode.isNullOrBlank()) "${item.sku ?: "SKU"} • ${item.barcode}" else "SKU: ${item.sku ?: "N/A"}"
            Text(
                text = gridCodeText,
                fontSize = 9.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "৳ ${String.format(java.util.Locale.US, "%.2f", item.sellingPrice)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(BrandOrange)
                        .clickable(onClick = onQuickStockIn),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "স্টক: ${item.quantity.toInt()} ${item.unit}",
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (item.quantity <= item.minStock) BadgeAmberText else BadgeGreenText
            )
        }
    }
}
