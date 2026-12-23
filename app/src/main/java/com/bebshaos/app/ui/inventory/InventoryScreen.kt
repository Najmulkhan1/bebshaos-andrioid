package com.bebshaos.app.ui.inventory

import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.BsSpacing
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsTopBar
import com.bebshaos.app.ui.theme.BsType
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.MaterialTheme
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
private val BgCanvas = BsColors.Canvas
private val BgCard = BsColors.Surface
private val BorderColor = BsColors.Border
private val BrandDarkBrown = BsColors.BrandStrong
private val BrandBrownBtn = BsColors.Brand
private val BrandOrange = BsColors.Brand
private val TextDark = BsColors.Ink
private val TextMuted = BsColors.InkMuted
private val TextLight = BsColors.InkDisabled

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
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BsTopBar(
                title = "স্টক",
                subtitle = state.selectedBranchName.takeIf { it.isNotBlank() },
                onBack = onNavigateBack,
                actions = {
                    IconButton(onClick = {
                        isHeaderPinned = !isHeaderPinned
                        prefs.edit().putBoolean("is_inventory_header_pinned", isHeaderPinned).apply()
                        if (isHeaderPinned) {
                            isHeaderVisible = true
                        }
                        val toastMsg = if (isHeaderPinned) {
                            "হেডার পিন করা হয়েছে (স্থায়ী থাকবে)"
                        } else {
                            "হেডার আনপিন করা হয়েছে (নিচে স্ক্রোল করলে সরে যাবে)"
                        }
                        android.widget.Toast.makeText(context, toastMsg, android.widget.Toast.LENGTH_SHORT).show()
                    }) {
                        Icon(
                            imageVector = if (isHeaderPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (isHeaderPinned) "আনপিন করুন" else "পিন করুন",
                            tint = if (isHeaderPinned) BsColors.Brand else BsColors.InkSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = if (isHeaderPinned) 0f else -30f }
                        )
                    }
                    IconButton(onClick = onNavigateToNotifications) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "নোটিফিকেশন",
                            tint = BsColors.InkSecondary
                        )
                    }
                    BsPrimaryButton(
                        text = "নতুন পণ্য",
                        leadingIcon = Icons.Default.Add,
                        onClick = { onNavigateToAddProduct(null) },
                        modifier = Modifier.padding(end = 8.dp).height(40.dp)
                    )
                }
            )

            // Collapsible header: summary, search, filters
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
                Column(
                    modifier = Modifier.padding(horizontal = BsSpacing.screen),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Summary: real counts only
                    BsCard(contentPadding = PaddingValues(vertical = 12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            SummaryCell("মোট পণ্য", state.totalProductCount.toString(), BsColors.Ink, Modifier.weight(1f))
                            SummaryDivider()
                            SummaryCell("কম স্টক", state.lowStockCount.toString(),
                                if (state.lowStockCount > 0) BsColors.Warning else BsColors.Ink, Modifier.weight(1f))
                            SummaryDivider()
                            SummaryCell("স্টক শেষ", state.outOfStockCount.toString(),
                                if (state.outOfStockCount > 0) BsColors.Danger else BsColors.Ink, Modifier.weight(1f))
                        }
                    }

                    // Search + scanner
                    BsTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.onSearchChange(it) },
                        placeholder = "নাম, SKU বা বারকোড দিয়ে খুঁজুন",
                        leadingIcon = Icons.Default.Search,
                        trailing = {
                            IconButton(onClick = {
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
                                                "পণ্য পাওয়া গেছে!",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            }) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = "বারকোড স্ক্যান",
                                    tint = BsColors.InkSecondary
                                )
                            }
                        }
                    )

                    // Stock status filters
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BsChip(
                            label = "সব (${state.totalProductCount})",
                            selected = state.stockFilter == StockFilter.ALL,
                            onClick = { viewModel.setStockFilter(StockFilter.ALL) }
                        )
                        BsChip(
                            label = "স্টকে আছে (${state.inStockCount})",
                            selected = state.stockFilter == StockFilter.IN_STOCK,
                            onClick = { viewModel.setStockFilter(StockFilter.IN_STOCK) }
                        )
                        BsChip(
                            label = "কম স্টক (${state.lowStockCount})",
                            selected = state.stockFilter == StockFilter.LOW_STOCK,
                            onClick = { viewModel.setStockFilter(StockFilter.LOW_STOCK) }
                        )
                        BsChip(
                            label = "স্টক শেষ (${state.outOfStockCount})",
                            selected = state.stockFilter == StockFilter.OUT_OF_STOCK,
                            onClick = { viewModel.setStockFilter(StockFilter.OUT_OF_STOCK) }
                        )
                    }

                    // Categories (only real ones)
                    val catList = if (state.categories.isNotEmpty()) {
                        state.categories.map { it.name }.distinct()
                    } else {
                        state.allProducts.mapNotNull { it.categoryName }.filter { it.isNotBlank() }.distinct()
                    }
                    if (catList.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BsChip(
                                label = "সব ক্যাটাগরি",
                                selected = state.selectedCategory == null,
                                onClick = { viewModel.selectCategory(null) }
                            )
                            catList.forEach { catName ->
                                val isSel = state.selectedCategory == catName
                                BsChip(
                                    label = catName,
                                    selected = isSel,
                                    onClick = { viewModel.selectCategory(if (isSel) null else catName) }
                                )
                            }
                        }
                    }
                }
            }

            // Sort + view mode
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = BsSpacing.screen),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(BsRadius.sm))
                            .clickable { sortMenuExpanded = true }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "সাজানো: ${state.selectedSort}",
                            style = MaterialTheme.typography.labelLarge,
                            color = BsColors.InkSecondary
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = BsColors.InkMuted,
                            modifier = Modifier.size(18.dp)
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
                                text = { Text(sortOption, style = MaterialTheme.typography.bodyMedium) },
                                onClick = {
                                    viewModel.setSort(sortOption)
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(BsRadius.sm))
                        .border(1.dp, BsColors.Border, RoundedCornerShape(BsRadius.sm)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ViewToggleButton(
                        icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                        description = "তালিকা",
                        selected = !state.isGridView,
                        onClick = { if (state.isGridView) viewModel.toggleViewMode() }
                    )
                    ViewToggleButton(
                        icon = Icons.Default.GridView,
                        description = "গ্রিড",
                        selected = state.isGridView,
                        onClick = { if (!state.isGridView) viewModel.toggleViewMode() }
                    )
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
                        contentPadding = PaddingValues(start = BsSpacing.screen, end = BsSpacing.screen, bottom = BsSpacing.lg)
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
                        contentPadding = PaddingValues(start = BsSpacing.screen, end = BsSpacing.screen, bottom = BsSpacing.lg)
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
private fun SummaryCell(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = BsType.AmountLarge,
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = BsColors.InkMuted
        )
    }
}

@Composable
private fun SummaryDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(32.dp)
            .background(BsColors.Border)
    )
}

@Composable
private fun ViewToggleButton(
    icon: ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .background(if (selected) BsColors.BrandSubtle else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (selected) BsColors.Brand else BsColors.InkMuted,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun InventoryItem.stockTone(): BsTone = when {
    quantity <= 0 -> BsTone.Danger
    quantity <= minStock -> BsTone.Warning
    else -> BsTone.Success
}

private fun InventoryItem.stockLabel(): String = when {
    quantity <= 0 -> "স্টক শেষ"
    quantity <= minStock -> "কম স্টক"
    else -> "স্টকে আছে"
}

private fun InventoryItem.stockColor(): Color = when {
    quantity <= 0 -> BsColors.Danger
    quantity <= minStock -> BsColors.Warning
    else -> BsColors.Ink
}

private fun formatQty(q: Double): String =
    if (q % 1.0 == 0.0) q.toLong().toString() else String.format(java.util.Locale.US, "%.2f", q)

@Composable
private fun ItemInitial(name: String, size: androidx.compose.ui.unit.Dp = 44.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(BsRadius.sm))
            .background(BsColors.SurfaceSunken),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().take(1).uppercase().ifBlank { "?" },
            style = MaterialTheme.typography.titleMedium,
            color = BsColors.InkSecondary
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

    BsCard(contentPadding = PaddingValues(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ItemInitial(item.productName)

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.titleSmall,
                    color = BsColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    item.categoryName?.takeIf { it.isNotBlank() },
                    item.sku?.takeIf { it.isNotBlank() }?.let { "SKU $it" },
                    item.barcode?.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = BsColors.InkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "৳ ${String.format(java.util.Locale.US, "%,.2f", item.sellingPrice)}",
                    style = BsType.Amount,
                    color = BsColors.InkSecondary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${formatQty(item.quantity)} ${item.unit}",
                    style = BsType.Amount,
                    color = item.stockColor()
                )
                Spacer(modifier = Modifier.height(4.dp))
                BsBadge(text = item.stockLabel(), tone = item.stockTone())
            }

            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "আরও",
                        tint = BsColors.InkMuted
                    )
                }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("স্টক যোগ করুন", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onQuickStockIn()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("স্টক সমন্বয় (অডিট)", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onAdjustStock()
                        }
                    )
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
    BsCard(contentPadding = PaddingValues(12.dp), onClick = onAdjustStock) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ItemInitial(item.productName, size = 36.dp)
            Spacer(modifier = Modifier.weight(1f))
            BsBadge(text = item.stockLabel(), tone = item.stockTone())
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = item.productName,
            style = MaterialTheme.typography.titleSmall,
            color = BsColors.Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        item.sku?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = "SKU $it",
                style = MaterialTheme.typography.bodySmall,
                color = BsColors.InkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${formatQty(item.quantity)} ${item.unit}",
                    style = BsType.Amount,
                    color = item.stockColor()
                )
                Text(
                    text = "৳ ${String.format(java.util.Locale.US, "%,.2f", item.sellingPrice)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = BsColors.InkMuted
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(BsRadius.sm))
                    .border(1.dp, BsColors.BorderStrong, RoundedCornerShape(BsRadius.sm))
                    .clickable(onClick = onQuickStockIn),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "স্টক যোগ করুন",
                    tint = BsColors.Ink,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
