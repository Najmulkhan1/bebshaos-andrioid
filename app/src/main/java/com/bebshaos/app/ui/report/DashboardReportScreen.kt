package com.bebshaos.app.ui.report

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.bebshaos.app.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Store
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.ui.components.AppNavTab
import com.bebshaos.app.ui.components.BebshaBottomNavBar
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.FinanceApiService
import com.bebshaos.app.data.remote.dto.ReportSalesDataDto
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider

// Visual palette matching BebshaOS Executive Dashboard Mockup
private val BgCanvas = Color(0xFFF9F7F4)
private val BgCard = Color(0xFFFFFFFF)
private val BorderColor = Color(0xFFECE7E0)
private val BrandTerracotta = Color(0xFFD97706)
private val BrandOrange = Color(0xFFEA580C)
private val TextDark = Color(0xFF2C1810)
private val TextMuted = Color(0xFF78716C)
private val TextLight = Color(0xFF9CA3AF)
private val GreenGrowth = Color(0xFF16A34A)

@Composable
fun DashboardReportScreen(
    viewModel: ReportViewModel,
    financeApiService: FinanceApiService? = null,
    secureStorage: SecureStorage? = null,
    onNavigateBack: () -> Unit,
    onNavigateToSales: () -> Unit = {},
    onNavigateToProducts: () -> Unit = {},
    onNavigateToCustomers: () -> Unit = {},
    onNavigateToExpenses: () -> Unit = {},
    onNavigateToInventory: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToTab: (AppNavTab) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var branchMenuExpanded by remember { mutableStateOf(false) }

    var detailedSales by remember { mutableStateOf<ReportSalesDataDto?>(null) }
    var salesDetailFilter by remember { mutableStateOf("ALL") } // ALL, CASH, DUE
    val orgId = remember(secureStorage) { secureStorage?.getActiveOrganizationId() ?: "" }

    LaunchedEffect(orgId, state.startDate, state.endDate, state.selectedBranchId, financeApiService) {
        if (financeApiService != null && orgId.isNotBlank()) {
            try {
                val res = financeApiService.getSalesSummaryReport(
                    organizationId = orgId,
                    startDate = state.startDate,
                    endDate = state.endDate,
                    branchId = state.selectedBranchId
                )
                if (res.isSuccessful) {
                    detailedSales = res.body()?.data
                }
            } catch (_: Exception) {}
        }
    }

    Scaffold(
        bottomBar = {
            BebshaBottomNavBar(
                currentTab = AppNavTab.REPORTS,
                onTabSelected = onNavigateToTab
            )
        },
        containerColor = BgCanvas,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ─── 1. TOP APP BAR ──────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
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

                // Notification Bell with red badge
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

                // User Avatar "N"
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

            // ─── 2. SCREEN TITLE & BRANCH SELECTOR ───────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "বিজনেস রিপোর্ট",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "আপনার ব্যবসার সারসংক্ষেপ, বিক্রয়, লাভ ও অন্যান্য পরিসংখ্যান দেখুন।",
                        fontSize = 11.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Branch dropdown pill
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgCard)
                            .border(1.dp, BorderColor, RoundedCornerShape(12.dp))
                            .clickable { branchMenuExpanded = true }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = BrandOrange,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = state.selectedBranchName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = branchMenuExpanded,
                        onDismissRequest = { branchMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Branches") },
                            onClick = {
                                viewModel.onBranchSelected(null)
                                branchMenuExpanded = false
                            }
                        )
                        state.branches.forEach { branch ->
                            DropdownMenuItem(
                                text = { Text(branch.name) },
                                onClick = {
                                    viewModel.onBranchSelected(branch)
                                    branchMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // ─── 3. DATE RANGE & PRESET FILTER ROW ───────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Date range button
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgCard)
                        .border(1.dp, BorderColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DateRange,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = state.dateRangeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TextLight,
                        modifier = Modifier.size(15.dp)
                    )
                }

                // Preset Chips: আজ, ৭ দিন, ৩০ দিন, এই মাস
                listOf("আজ", "৭ দিন", "৩০ দিন", "এই মাস").forEach { preset ->
                    val isSelected = state.selectedPreset == preset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) BrandOrange else BgCard)
                            .border(1.dp, if (isSelected) BrandOrange else BorderColor, RoundedCornerShape(8.dp))
                            .clickable { viewModel.selectPreset(preset) }
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextDark
                        )
                    }
                }

                // Filter icon button
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BgCard)
                        .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                        .clickable { viewModel.loadReport() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FilterAlt,
                        contentDescription = "Filter",
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // ─── 4. 4 KPI SUMMARY CARDS (2x2 Grid) ───────────────────────────
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Top Row: মোট বিক্রয় & মোট পণ্য বিক্রি
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = "মোট বিক্রয়",
                        value = state.totalSalesFormatted,
                        growth = "↑ 12%  গত ৭ দিনের থেকে",
                        icon = Icons.Default.ShoppingCart,
                        iconTint = Color(0xFF059669),
                        iconBg = Color(0xFFD1FAE5),
                        modifier = Modifier.weight(1f)
                    )

                    KpiStatCard(
                        title = "মোট পণ্য বিক্রি",
                        value = state.totalItemsSold,
                        growth = "↑ 8%  গত ৭ দিনের থেকে",
                        icon = Icons.Outlined.Inventory2,
                        iconTint = BrandOrange,
                        iconBg = Color(0xFFFFF4EC),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Bottom Row: মোট লাভ & মোট গ্রাহক
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiStatCard(
                        title = "মোট লাভ",
                        value = state.totalProfitFormatted,
                        growth = "↑ 15%  গত ৭ দিনের থেকে",
                        icon = Icons.Outlined.AccountBalanceWallet,
                        iconTint = Color(0xFFDC2626),
                        iconBg = Color(0xFFFEE2E2),
                        modifier = Modifier.weight(1f)
                    )

                    KpiStatCard(
                        title = "মোট গ্রাহক",
                        value = state.totalCustomersFormatted,
                        growth = "↑ 6%  গত ৭ দিনের থেকে",
                        icon = Icons.Default.People,
                        iconTint = Color(0xFF2563EB),
                        iconBg = Color(0xFFDBEAFE),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ─── 5. SMOOTH LINE GRAPH CARD (বিক্রয় গ্রাফ) ─────────────────────
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = BgCard),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = BrandOrange,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "বিক্রয় গ্রাফ",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }

                        // Filter dropdown pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, BorderColor, RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "বিক্রয় পরিমাণ (৳)",
                                fontSize = 11.sp,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    CurvedSalesLineChart(
                        points = state.graphPoints,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )
                }
            }

            // ─── 6. INTERACTIVE SEGMENTED REPORT SUB-TABS ────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    Pair("বিক্রয়", Icons.Outlined.Leaderboard),
                    Pair("পণ্য", Icons.Outlined.Inventory2),
                    Pair("গ্রাহক", Icons.Outlined.People),
                    Pair("পেমেন্ট", Icons.Outlined.CreditCard),
                    Pair("খরচ", Icons.Outlined.AccountBalanceWallet)
                ).forEach { (tabName, tabIcon) ->
                    val isSelected = state.selectedSubTab == tabName
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) BrandOrange else BgCard)
                            .border(1.dp, if (isSelected) BrandOrange else BorderColor, RoundedCornerShape(10.dp))
                            .clickable { viewModel.selectSubTab(tabName) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tabIcon,
                            contentDescription = null,
                            tint = if (isSelected) Color.White else TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tabName,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextDark,
                            maxLines = 1
                        )
                    }
                }
            }

            // ─── 7. DYNAMIC TAB CONTENT (SWITCHES BASED ON SELECTED SUB-TAB) ─
            when (state.selectedSubTab) {
                "পণ্য" -> {
                    // ── PRODUCT TAB DEDICATED CARDS ──────────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Product Summary Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Outlined.Inventory2, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "পণ্য ও স্টক সারসংক্ষেপ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                SummaryRow("মোট পণ্য সংখ্যা", "${state.totalProductsFormatted} টি")
                                SummaryRow("মোট ক্যাটাগরি", "${state.totalCategoriesFormatted} টি")
                                SummaryRow("মজুদ মূল্য", state.estimatedInventoryFormatted, isBold = true)
                                SummaryRow("লো-স্টক পণ্য", "${state.lowStockCount} টি", isBold = true, valueColor = if (state.lowStockCount > 0) Color.Red else GreenGrowth)
                                SummaryRow("ইন-স্টক রেট", "${state.inStockPercent}%", isBold = true, valueColor = GreenGrowth)
                            }
                        }

                        // Product Stock List Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "📦", fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "ইনভেন্টরি পণ্য তালিকা", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                if (state.realProducts.isNotEmpty()) {
                                    state.realProducts.take(5).forEachIndexed { idx, p ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(0xFFFEF3C7)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(text = "${idx + 1}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BrandTerracotta)
                                            }
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(text = p.name, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(text = p.sku ?: "SKU-N/A", fontSize = 8.sp, color = TextMuted)
                                            }
                                            Text(text = "৳ ${p.sellingPrice.toInt()}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                        }
                                    }
                                } else {
                                    Text(text = "কোনো পণ্য যুক্ত করা হয়নি", fontSize = 11.sp, color = TextMuted, modifier = Modifier.padding(vertical = 8.dp))
                                }
                            }
                        }
                    }

                    // Product Charts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(text = "ক্যাটাগরি শেয়ার", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Spacer(modifier = Modifier.height(8.dp))
                                state.categoryShares.take(4).forEach { cat ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(Color(cat.colorHex)))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = cat.name, fontSize = 9.sp, color = TextDark, modifier = Modifier.weight(1f), maxLines = 1)
                                        Text(text = "${cat.productCount} টি", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                    }
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(text = "স্টক পরিস্থিতি", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Spacer(modifier = Modifier.height(8.dp))
                                SalesTypePieChart(cashPercent = state.inStockPercent, creditPercent = state.lowStockPercent, modifier = Modifier.size(70.dp).align(Alignment.CenterHorizontally))
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(text = "ইন-স্টক: ${state.inStockPercent}%", fontSize = 9.sp, color = BrandOrange)
                                    Text(text = "লো-স্টক: ${state.lowStockPercent}%", fontSize = 9.sp, color = Color(0xFFD97706))
                                }
                            }
                        }
                    }
                }

                "গ্রাহক" -> {
                    // ── CUSTOMER TAB DEDICATED CARDS ─────────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Customer Summary Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Default.People, contentDescription = null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "গ্রাহক সারসংক্ষেপ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                SummaryRow("নিবন্ধিত গ্রাহক", "${state.totalCustomersFormatted} জন")
                                SummaryRow("মোট বকেয়া / বাকি", state.totalReceivablesFormatted, isBold = true, valueColor = Color(0xFFDC2626))
                                SummaryRow("মোট আদায়", state.totalCollectionsFormatted, isBold = true, valueColor = GreenGrowth)
                                SummaryRow("বাকি কাস্টমার", "${state.topCustomers.size} জন")
                            }
                        }

                        // Customer Directory Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "👥", fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "গ্রাহক তালিকা ও বাকি", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                if (state.topCustomers.isNotEmpty()) {
                                    state.topCustomers.forEach { cust ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier.size(16.dp).clip(CircleShape).background(Color(0xFFDBEAFE)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(text = "${cust.rank}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                                            }
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(text = cust.name, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextDark, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(text = cust.phone, fontSize = 8.sp, color = TextMuted)
                                            }
                                            Text(text = cust.dueAmount, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                                        }
                                    }
                                } else {
                                    Text(text = "কোনো গ্রাহক পাওয়া যায়নি", fontSize = 11.sp, color = TextMuted, modifier = Modifier.padding(vertical = 8.dp))
                                }
                            }
                        }
                    }

                    // Customer Dues vs Collections
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(text = "আদায় বনাম বকেয়া", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Spacer(modifier = Modifier.height(8.dp))
                                SalesTypePieChart(cashPercent = state.cashSalesPercent, creditPercent = state.creditSalesPercent, modifier = Modifier.size(70.dp).align(Alignment.CenterHorizontally))
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(text = "আদায়: ${state.cashSalesPercent}%", fontSize = 9.sp, color = BrandOrange)
                                    Text(text = "বকেয়া: ${state.creditSalesPercent}%", fontSize = 9.sp, color = Color(0xFFFED7AA))
                                }
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(text = "গ্রাহক তথ্য ও দ্রুত সেবা", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(text = "গ্রাহক খাতা ম্যানেজ করতে নিচের বাটন প্রেস করুন", fontSize = 10.sp, color = TextMuted)
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(BrandOrange)
                                        .clickable(onClick = onNavigateToCustomers)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(text = "গ্রাহক খাতা দেখুন →", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                "পেমেন্ট" -> {
                    // ── PAYMENT TAB DEDICATED CARDS ──────────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Outlined.CreditCard, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "পেমেন্ট সারসংক্ষেপ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                SummaryRow("মোট আদায়", state.totalCollectionsFormatted, isBold = true, valueColor = GreenGrowth)
                                SummaryRow("মোট বাকি", state.totalReceivablesFormatted, isBold = true, valueColor = Color(0xFFDC2626))
                                SummaryRow("নগদ অংশ", "${state.cashSalesPercent}%")
                                SummaryRow("বাকি অংশ", "${state.creditSalesPercent}%")
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(text = "পেমেন্ট মাধ্যম", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Spacer(modifier = Modifier.height(8.dp))
                                state.paymentMethods.forEach { m ->
                                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(Color(m.colorHex)))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(text = m.name, fontSize = 10.sp, color = TextDark, modifier = Modifier.weight(1f))
                                        Text(text = "${m.percent}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                    }
                                }
                            }
                        }
                    }
                }

                "খরচ" -> {
                    // ── EXPENSE TAB DEDICATED CARDS ──────────────────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(imageVector = Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = "খরচ সারসংক্ষেপ", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                SummaryRow("পরিচালন ব্যয়", "৳ ০")
                                SummaryRow("পণ্য ক্রয় খরচ", state.estimatedInventoryFormatted)
                                SummaryRow("ডিসকাউন্ট ব্যয়", state.discountFormatted)
                                SummaryRow("নিট মার্জিন", state.profitMarginPercent, isBold = true, valueColor = GreenGrowth)
                            }
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(text = "খরচ ম্যানেজমেন্ট", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = "দোকানের সকল খরচ ও ভাউচার যোগ করতে খরচ পাতায় যান।", fontSize = 10.sp, color = TextMuted)
                                Spacer(modifier = Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFDC2626))
                                        .clickable(onClick = onNavigateToExpenses)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(text = "খরচ এন্ট্রি করুন →", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                else -> {
                    // ── DEFAULT: "বিক্রয়" TAB (SALES ANALYTICS) ──────────────
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Card A: বিক্রয় সারসংক্ষেপ (REAL DATA)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Leaderboard,
                                        contentDescription = null,
                                        tint = BrandOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "বিক্রয় সারসংক্ষেপ",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = TextLight,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                SummaryRow("মোট বিক্রয় (৳)", state.totalSalesFormatted)
                                SummaryRow("মোট পণ্য বিক্রি", state.totalItemsSold)
                                SummaryRow("ডিসকাউন্ট", state.discountFormatted)
                                SummaryRow("রিটার্ন", state.returnFormatted)
                                SummaryRow("নেট বিক্রয় (৳)", state.netSalesFormatted, isBold = true)
                                SummaryRow("মোট লাভ (৳)", state.totalProfitFormatted, isBold = true, showInfo = true)
                                SummaryRow("লাভের হার", state.profitMarginPercent, isBold = true, valueColor = GreenGrowth)
                            }
                        }

                        // Card B: Top 5 পণ্য (REAL DATA FROM SALES & PRODUCTS)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "🔥", fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Top ৫ পণ্য",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                if (state.topProducts.isNotEmpty()) {
                                    state.topProducts.forEach { item ->
                                        TopProductRow(item)
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                } else {
                                    Text(
                                        text = "এখনো কোনো পণ্য বিক্রি হয়নি",
                                        fontSize = 11.sp,
                                        color = TextMuted,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Row: Donut Chart & Pie Chart
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Card 1: পেমেন্ট মাধ্যম অনুযায়ী বিক্রয় (Donut Chart)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                        contentDescription = null,
                                        tint = BrandOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "পেমেন্ট মাধ্যম অনুযায়ী বিক্রয়",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PaymentDonutChart(
                                        methods = state.paymentMethods,
                                        totalAmount = state.totalSalesFormatted,
                                        modifier = Modifier.size(80.dp)
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        state.paymentMethods.forEach { method ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(Color(method.colorHex))
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = method.name,
                                                    fontSize = 9.sp,
                                                    color = TextDark,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${method.percent}%",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Card 2: বিক্রয়ের ধরন (Pie Chart: নগদ vs বাকিতে)
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = BgCard),
                            border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                        contentDescription = null,
                                        tint = BrandOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "বিক্রয়ের ধরন",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SalesTypePieChart(
                                        cashPercent = state.cashSalesPercent,
                                        creditPercent = state.creditSalesPercent,
                                        modifier = Modifier.size(76.dp)
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(BrandOrange)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "নগদ বিক্রি",
                                                fontSize = 9.sp,
                                                color = TextDark,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${state.cashSalesPercent}%",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextDark
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(RoundedCornerShape(2.dp))
                                                    .background(Color(0xFFFED7AA))
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "বাকিতে বিক্রি",
                                                fontSize = 9.sp,
                                                color = TextDark,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${state.creditSalesPercent}%",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextDark
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Card 3: বিক্রির বিস্তারিত তালিকা (POS + হিসাবের খাতা)
                        detailedSales?.let { salesData ->
                            Spacer(modifier = Modifier.height(4.dp))
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = BgCard),
                                border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "বিক্রির বিস্তারিত তালিকা (POS ও খাতা)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(Color(0xFFECFDF5), RoundedCornerShape(10.dp))
                                                .padding(8.dp)
                                        ) {
                                            Text("নগদ বিক্রি", fontSize = 10.sp, color = Color(0xFF047857))
                                            Text(
                                                "৳${salesData.summary.totalPaid.toInt()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF065F46)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(Color(0xFFFEF2F2), RoundedCornerShape(10.dp))
                                                .padding(8.dp)
                                        ) {
                                            Text("বাকিতে বিক্রি", fontSize = 10.sp, color = Color(0xFFB91C1C))
                                            Text(
                                                "৳${salesData.summary.totalDue.toInt()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF991B1B)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(Color(0xFFFFF7ED), RoundedCornerShape(10.dp))
                                                .padding(8.dp)
                                        ) {
                                            Text("মোট বিক্রি", fontSize = 10.sp, color = BrandOrange)
                                            Text(
                                                "৳${salesData.summary.totalSales.toInt()}",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextDark
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf("ALL" to "সব", "CASH" to "নগদ", "DUE" to "বাকি").forEach { (k, label) ->
                                            FilterChip(
                                                selected = salesDetailFilter == k,
                                                onClick = { salesDetailFilter = k },
                                                label = { Text(label, fontSize = 11.sp) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = BrandOrange.copy(alpha = 0.15f),
                                                    selectedLabelColor = BrandOrange
                                                )
                                            )
                                        }
                                    }

                                    val filteredDetails = salesData.entries.filter { item ->
                                        when (salesDetailFilter) {
                                            "CASH" -> item.paidAmount > 0.0
                                            "DUE" -> item.dueAmount > 0.0
                                            else -> true
                                        }
                                    }

                                    if (filteredDetails.isEmpty()) {
                                        Text(
                                            "এই ফিল্টারে কোনো বিক্রি পাওয়া যায়নি",
                                            fontSize = 12.sp,
                                            color = TextMuted
                                        )
                                    } else {
                                        filteredDetails.take(30).forEachIndexed { index, item ->
                                            if (index > 0) HorizontalDivider(color = BorderColor)
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${item.reference} (${if (item.source == "POS") "POS" else "খাতা"})",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = TextDark
                                                    )
                                                    Text(
                                                        text = "মোট: ৳${item.totalAmount.toInt()}",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TextDark
                                                    )
                                                }
                                                if (!item.customerName.isNullOrBlank()) {
                                                    Text("কাস্টমার: ${item.customerName}", fontSize = 11.sp, color = TextMuted)
                                                }
                                                if (item.itemsSummary.isNotBlank()) {
                                                    Text("পণ্য: ${item.itemsSummary}", fontSize = 11.sp, color = TextMuted)
                                                }
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Text("নগদ: ৳${item.paidAmount.toInt()}", fontSize = 11.sp, color = Color(0xFF047857))
                                                    Text("বাকি: ৳${item.dueAmount.toInt()}", fontSize = 11.sp, color = Color(0xFFB91C1C))
                                                    Text(item.date.take(10), fontSize = 10.sp, color = TextLight)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

// ─── REUSABLE SUBCOMPONENTS ──────────────────────────────────────────────────

@Composable
private fun KpiStatCard(
    title: String,
    value: String,
    growth: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BgCard),
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column {
                    Text(
                        text = title,
                        fontSize = 11.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = value,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = growth,
                fontSize = 9.sp,
                color = GreenGrowth,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    isBold: Boolean = false,
    showInfo: Boolean = false,
    valueColor: Color = TextDark
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (isBold) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isBold) TextDark else TextMuted
        )
        if (showInfo) {
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = TextLight,
                modifier = Modifier.size(11.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium,
            color = valueColor
        )
    }
}

@Composable
private fun TopProductRow(item: TopProductReportItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(Color(0xFFFEF3C7)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = item.rank.toString(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = BrandTerracotta
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFFFF3EB)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Inventory2,
                contentDescription = null,
                tint = BrandOrange,
                modifier = Modifier.size(14.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.quantity,
                fontSize = 9.sp,
                color = TextMuted
            )
        }

        Text(
            text = item.amount,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
    }
}

// ─── CUSTOM CANVAS CHARTS ────────────────────────────────────────────────────

@Composable
private fun CurvedSalesLineChart(
    points: List<SalesGraphPoint>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Canvas(modifier = Modifier
            .fillMaxWidth()
            .weight(1f)
        ) {
            val width = size.width
            val height = size.height

            val maxAmount = 8.0f
            val gridStep = 4
            for (i in 0..gridStep) {
                val y = height * (i.toFloat() / gridStep)
                drawLine(
                    color = Color(0xFFF3EFE9),
                    start = Offset(26f, y),
                    end = Offset(width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.size < 2) return@Canvas

            val xStep = (width - 34f) / (points.size - 1)
            val coords = points.mapIndexed { index, point ->
                val x = 28f + (index * xStep)
                val clamped = point.amountK.coerceIn(0f, maxAmount)
                val y = height - (clamped / maxAmount * height)
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(coords[0].x, coords[0].y)
                for (i in 0 until coords.size - 1) {
                    val p0 = coords[i]
                    val p1 = coords[i + 1]
                    val controlX = (p0.x + p1.x) / 2
                    cubicTo(controlX, p0.y, controlX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, height)
                lineTo(coords.first().x, height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x4DEA580C), Color(0x05EA580C))
                )
            )

            drawPath(
                path = linePath,
                color = BrandOrange,
                style = Stroke(width = 2.5.dp.toPx())
            )

            coords.forEach { offset ->
                drawCircle(
                    color = Color.White,
                    radius = 4.5.dp.toPx(),
                    center = offset
                )
                drawCircle(
                    color = BrandOrange,
                    radius = 3.dp.toPx(),
                    center = offset
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEach { pt ->
                Text(
                    text = pt.dayLabel,
                    fontSize = 9.sp,
                    color = TextLight,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun PaymentDonutChart(
    methods: List<PaymentMethodBreakdown>,
    totalAmount: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val arcSize = size.minDimension - strokeWidth
            val topLeft = Offset(strokeWidth / 2, strokeWidth / 2)

            var startAngle = -90f
            methods.forEach { method ->
                val sweepAngle = (method.percent / 100f) * 360f
                drawArc(
                    color = Color(method.colorHex),
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = topLeft,
                    size = Size(arcSize, arcSize),
                    style = Stroke(width = strokeWidth)
                )
                startAngle += sweepAngle
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = totalAmount,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark,
                maxLines = 1
            )
            Text(
                text = "মোট বিক্রয়",
                fontSize = 7.sp,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun SalesTypePieChart(
    cashPercent: Int,
    creditPercent: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val arcSize = size.minDimension
            val cashSweep = (cashPercent / 100f) * 360f
            val creditSweep = 360f - cashSweep

            drawArc(
                color = BrandOrange,
                startAngle = -90f,
                sweepAngle = cashSweep,
                useCenter = true,
                size = Size(arcSize, arcSize)
            )

            drawArc(
                color = Color(0xFFFED7AA),
                startAngle = -90f + cashSweep,
                sweepAngle = creditSweep,
                useCenter = true,
                size = Size(arcSize, arcSize)
            )
        }
    }
}
