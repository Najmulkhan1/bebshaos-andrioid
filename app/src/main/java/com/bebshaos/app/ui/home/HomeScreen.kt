package com.bebshaos.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import com.bebshaos.app.BuildConfig

import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.R

import androidx.compose.foundation.layout.statusBarsPadding

// BebshaOS Exact Visual Palette matching design screenshot
private val CanvasBackground = Color(0xFFF9F7F4)
private val CardBackground = Color(0xFFFFFFFF)
private val BrandTerracotta = Color(0xFF8B4513)
private val BrandDarkBrown = Color(0xFF5D2E12)
private val DarkTextColor = Color(0xFF2C1810)
private val MediumTextColor = Color(0xFF5D4E43)
private val MutedTextColor = Color(0xFF8D7B70)
private val BorderSubtle = Color(0xFFECE7E0)

private val BadgeGreenBg = Color(0xFFD1FAE5)
private val BadgeGreenText = Color(0xFF047857)
private val BadgeRedBg = Color(0xFFFEE2E2)
private val BadgeRedText = Color(0xFFDC2626)

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onChangeOrganization: () -> Unit,
    onNavigateToPos: () -> Unit,
    onNavigateToCategories: () -> Unit,
    onNavigateToProducts: () -> Unit,
    onNavigateToCustomers: () -> Unit,
    onNavigateToSuppliers: () -> Unit = {},
    onNavigateToPurchases: () -> Unit = {},
    onNavigateToExpenses: () -> Unit = {},
    onNavigateToLoans: () -> Unit = {},
    onNavigateToHisaberKhata: () -> Unit = {},
    onNavigateToReports: () -> Unit = {},
    onNavigateToTrialBalance: () -> Unit = {},
    onNavigateToSales: () -> Unit = {},
    onNavigateToInventory: () -> Unit = {},
    onNavigateToJournal: () -> Unit = {},
    onNavigateToSubscription: () -> Unit = {},
    onNavigateToTeam: () -> Unit = {},
    onNavigateToBranches: () -> Unit = {},
    onNavigateToSync: () -> Unit,
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToRoute: (String) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    onLogoutSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAccountMenu by remember { mutableStateOf(false) }
    var showDateMenu by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoggedOut) {
        if (uiState.isLoggedOut) {
            onLogoutSuccess()
        }
    }

    val avatarInitial = remember(uiState.user?.name) {
        val name = uiState.user?.name?.trim() ?: "Nazmul"
        if (name.isNotEmpty()) name.first().uppercase() else "N"
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            isDeleting = uiState.isDeletingAccount,
            errorMessage = uiState.deleteAccountError,
            onConfirm = { password -> viewModel.deleteAccount(password) },
            onDismiss = { if (!uiState.isDeletingAccount) showDeleteAccountDialog = false }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasBackground),
        containerColor = CanvasBackground,
        topBar = {
            HomeTopBar(
                avatarInitial = avatarInitial,
                userName = uiState.user?.name ?: "Nazmul",
                userEmail = uiState.user?.email ?: "",
                showAccountMenu = showAccountMenu,
                onShowAccountMenuChange = { showAccountMenu = it },
                onNavigateToSync = onNavigateToSync,
                onNavigateToNotifications = onNavigateToNotifications,
                onChangeOrganization = onChangeOrganization,
                onLogout = { viewModel.logout() },
                onLogoutAll = { viewModel.logoutAll() },
                onDeleteAccount = {
                    viewModel.clearDeleteAccountError()
                    showDeleteAccountDialog = true
                }
            )
        },
        bottomBar = {
            com.bebshaos.app.ui.components.BebshaBottomNavBar(
                currentTab = when (uiState.currentTab) {
                    HomeTab.HOME -> com.bebshaos.app.ui.components.AppNavTab.HOME
                    HomeTab.SALES -> com.bebshaos.app.ui.components.AppNavTab.SALES
                    HomeTab.REPORTS -> com.bebshaos.app.ui.components.AppNavTab.REPORTS
                    HomeTab.MORE -> com.bebshaos.app.ui.components.AppNavTab.MORE
                },
                onTabSelected = { navTab ->
                    when (navTab) {
                        com.bebshaos.app.ui.components.AppNavTab.HOME -> viewModel.selectTab(HomeTab.HOME)
                        com.bebshaos.app.ui.components.AppNavTab.SALES -> onNavigateToPos()
                        com.bebshaos.app.ui.components.AppNavTab.INVENTORY -> onNavigateToInventory()
                        com.bebshaos.app.ui.components.AppNavTab.REPORTS -> onNavigateToReports()
                        com.bebshaos.app.ui.components.AppNavTab.MORE -> viewModel.selectTab(HomeTab.MORE)
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CanvasBackground)
        ) {
            when (uiState.currentTab) {
                HomeTab.HOME -> {
                    HomeScreenContent(
                        uiState = uiState,
                        showDateMenu = showDateMenu,
                        onShowDateMenuChange = { showDateMenu = it },
                        onSelectDateFilter = { viewModel.setDateFilter(it) },
                        onSelectSubView = { viewModel.setSubView(it) },
                        onDismissTips = { viewModel.dismissTips() },
                        onChangeOrganization = onChangeOrganization,
                        onNavigateToPos = onNavigateToPos,
                        onNavigateToProducts = onNavigateToProducts,
                        onNavigateToCustomers = onNavigateToCustomers,
                        onNavigateToSuppliers = onNavigateToSuppliers,
                        onNavigateToExpenses = onNavigateToExpenses,
                        onNavigateToLoans = onNavigateToLoans,
                        onNavigateToHisaberKhata = onNavigateToHisaberKhata,
                        onNavigateToReports = onNavigateToReports,
                        onNavigateToSales = onNavigateToSales,
                        onOpenMenuTab = { viewModel.selectTab(HomeTab.MORE) }
                    )
                }
                HomeTab.MORE -> {
                    MenuScreenContent(
                        searchQuery = uiState.searchQuery,
                        onSearchQueryChange = { viewModel.setSearchQuery(it) },
                        onNavigateToPos = onNavigateToPos,
                        onNavigateToProducts = onNavigateToProducts,
                        onNavigateToCategories = onNavigateToCategories,
                        onNavigateToCustomers = onNavigateToCustomers,
                        onNavigateToSuppliers = onNavigateToSuppliers,
                        onNavigateToPurchases = onNavigateToPurchases,
                        onNavigateToExpenses = onNavigateToExpenses,
                        onNavigateToLoans = onNavigateToLoans,
                        onNavigateToHisaberKhata = onNavigateToHisaberKhata,
                        onNavigateToReports = onNavigateToReports,
                        onNavigateToTrialBalance = onNavigateToTrialBalance,
                        onNavigateToSales = onNavigateToSales,
                        onNavigateToInventory = onNavigateToInventory,
                        onNavigateToJournal = onNavigateToJournal,
                        onChangeOrganization = onChangeOrganization,
                        onNavigateToSubscription = onNavigateToSubscription,
                        onNavigateToTeam = onNavigateToTeam,
                        onNavigateToBranches = onNavigateToBranches,
                        onNavigateToSync = onNavigateToSync,
                        onNavigateToRoute = onNavigateToRoute,
                        onCheckForUpdates = onCheckForUpdates
                    )
                }
                else -> {
                    viewModel.selectTab(HomeTab.HOME)
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// TOP APP BAR (Logo, Tagline, Notification Bell, User Avatar)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HomeTopBar(
    avatarInitial: String,
    userName: String,
    userEmail: String,
    showAccountMenu: Boolean,
    onShowAccountMenuChange: (Boolean) -> Unit,
    onNavigateToSync: () -> Unit,
    onNavigateToNotifications: () -> Unit = {},
    onChangeOrganization: () -> Unit,
    onLogout: () -> Unit,
    onLogoutAll: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(CanvasBackground)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Full BebshaOS Logo & Tagline
        Column(
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.bebshaos_logo),
                contentDescription = "BebshaOS",
                modifier = Modifier
                    .height(38.dp)
                    .aspectRatio(1024f / 341f),
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "আপনার ব্যবসা, আরও সহজে",
                fontSize = 10.5.sp,
                color = MutedTextColor,
                fontWeight = FontWeight.Medium
            )
        }

        // Actions: Bell with unread dot, Avatar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Dedicated Offline Sync Queue Icon Button
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Color(0xFFE8F5E9), shape = CircleShape)
                    .clickable { onNavigateToSync() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = "Sync Queue",
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(20.dp)
                )
            }

            // Notification Bell with red dot
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clickable { onNavigateToNotifications() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = "Notifications",
                    tint = DarkTextColor,
                    modifier = Modifier.size(22.dp)
                )
                // Red badge dot
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Color(0xFFEF4444), shape = CircleShape)
                        .align(Alignment.TopEnd)
                )
            }

            // User Avatar (N circle)
            Box {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFF5D2E12), Color(0xFF3E1C0A))
                            ),
                            shape = CircleShape
                        )
                        .clickable { onShowAccountMenuChange(true) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = avatarInitial,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                DropdownMenu(
                    expanded = showAccountMenu,
                    onDismissRequest = { onShowAccountMenuChange(false) }
                ) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .width(200.dp)
                    ) {
                        Text(
                            text = userName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    HorizontalDivider()

                    DropdownMenuItem(
                        text = { Text("প্রতিষ্ঠান পরিবর্তন", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = BrandTerracotta
                            )
                        },
                        onClick = {
                            onShowAccountMenuChange(false)
                            onChangeOrganization()
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("অফলাইন সিঙ্ক (Sync Queue)", style = MaterialTheme.typography.bodyMedium) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32)
                            )
                        },
                        onClick = {
                            onShowAccountMenuChange(false)
                            onNavigateToSync()
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("লগআউট", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFDC2626)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = Color(0xFFDC2626)
                            )
                        },
                        onClick = {
                            onShowAccountMenuChange(false)
                            onLogout()
                        }
                    )

                    DropdownMenuItem(
                        text = { Text("সব সেশন থেকে লগআউট", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFDC2626)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = null,
                                tint = Color(0xFFDC2626)
                            )
                        },
                        onClick = {
                            onShowAccountMenuChange(false)
                            onLogoutAll()
                        }
                    )

                    HorizontalDivider()

                    DropdownMenuItem(
                        text = { Text("অ্যাকাউন্ট মুছে ফেলুন", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFDC2626)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = null,
                                tint = Color(0xFFDC2626)
                            )
                        },
                        onClick = {
                            onShowAccountMenuChange(false)
                            onDeleteAccount()
                        }
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// HOME SCREEN CONTENT (Screen 1 & Screen 3 tabs/scroll)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HomeScreenContent(
    uiState: HomeUiState,
    showDateMenu: Boolean,
    onShowDateMenuChange: (Boolean) -> Unit,
    onSelectDateFilter: (String) -> Unit,
    onSelectSubView: (HomeSubView) -> Unit,
    onDismissTips: () -> Unit,
    onChangeOrganization: () -> Unit,
    onNavigateToPos: () -> Unit,
    onNavigateToProducts: () -> Unit,
    onNavigateToCustomers: () -> Unit,
    onNavigateToSuppliers: () -> Unit,
    onNavigateToExpenses: () -> Unit,
    onNavigateToLoans: () -> Unit,
    onNavigateToHisaberKhata: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToSales: () -> Unit,
    onOpenMenuTab: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Subtle View Switcher Tabs (সারসংক্ষেপ - Screen 1 | কার্যক্রম ও ব্যানার - Screen 3)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .background(Color(0xFFEFE9E2), shape = RoundedCornerShape(20.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (uiState.subView == HomeSubView.OVERVIEW) Color.White else Color.Transparent)
                    .clickable { onSelectSubView(HomeSubView.OVERVIEW) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "সারসংক্ষেপ (Overview)",
                    fontSize = 12.sp,
                    fontWeight = if (uiState.subView == HomeSubView.OVERVIEW) FontWeight.Bold else FontWeight.Medium,
                    color = if (uiState.subView == HomeSubView.OVERVIEW) BrandTerracotta else MutedTextColor
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (uiState.subView == HomeSubView.ACTIVITIES) Color.White else Color.Transparent)
                    .clickable { onSelectSubView(HomeSubView.ACTIVITIES) }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "আজকের কার্যক্রম ও ব্যানার",
                    fontSize = 12.sp,
                    fontWeight = if (uiState.subView == HomeSubView.ACTIVITIES) FontWeight.Bold else FontWeight.Medium,
                    color = if (uiState.subView == HomeSubView.ACTIVITIES) BrandTerracotta else MutedTextColor
                )
            }
        }

        if (uiState.subView == HomeSubView.OVERVIEW) {
            // ───────────────── SCREEN 1: PRIMARY DASHBOARD ─────────────────

            // Store / Branch selector pill matching Mockup Screen 3
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 1.dp, shape = RoundedCornerShape(14.dp))
                    .border(1.dp, BorderSubtle, shape = RoundedCornerShape(14.dp))
                    .clickable { onChangeOrganization() },
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0xFFFFEDE5), shape = RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = BrandTerracotta,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = uiState.activeOrganization?.name ?: "Nazmul Electronics",
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTextColor
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = MediumTextColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Mirpur, Dhaka",
                                    fontSize = 11.5.sp,
                                    color = MutedTextColor
                                )
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFD1FAE5), shape = RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "প্রধান শাখা",
                                        fontSize = 9.5.sp,
                                        color = Color(0xFF047857),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MutedTextColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Greeting & Date Filter Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "শুভ সকাল,",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MediumTextColor
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = uiState.user?.name ?: "Nazmul",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkTextColor
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "👋", fontSize = 20.sp)
                    }
                    Text(
                        text = "আজকের ব্যবসার সারসংক্ষেপ দেখুন",
                        fontSize = 12.5.sp,
                        color = MutedTextColor
                    )
                }

                // Date Filter Pill [ 📅 আজ ∨ ]
                Box {
                    Row(
                        modifier = Modifier
                            .background(Color.White, shape = RoundedCornerShape(20.dp))
                            .border(1.dp, BorderSubtle, shape = RoundedCornerShape(20.dp))
                            .clickable { onShowDateMenuChange(true) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MediumTextColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = uiState.selectedDateFilter,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DarkTextColor
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = MediumTextColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = showDateMenu,
                        onDismissRequest = { onShowDateMenuChange(false) }
                    ) {
                        listOf("আজ", "গতকাল", "এই সপ্তাহ", "এই মাস").forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option) },
                                onClick = {
                                    onSelectDateFilter(option)
                                    onShowDateMenuChange(false)
                                }
                            )
                        }
                    }
                }
            }

            // 4 Financial Summary Metric Cards (2x2 Grid)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Top Row: আজকের বিক্রি & আজকের খরচ
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 1: আজকের বিক্রি (Rich Terracotta Gradient)
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .shadow(elevation = 3.dp, shape = RoundedCornerShape(16.dp))
                            .clickable { onNavigateToSales() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.verticalGradient(
                                        listOf(Color(0xFF8D4A23), Color(0xFF67320D))
                                    )
                                )
                                .padding(14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .background(Color.White.copy(alpha = 0.2f), shape = RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AccountBalanceWallet,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = when (uiState.selectedDateFilter) {
                                            "আজ" -> "আজকের বিক্রি"
                                            "গতকাল" -> "গতকালের বিক্রি"
                                            "এই সপ্তাহ" -> "সাপ্তাহিক বিক্রি"
                                            "এই মাস" -> "মাসিক বিক্রি"
                                            else -> "মোট বিক্রি"
                                        },
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Text(
                                    text = uiState.todaySales,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when (uiState.selectedDateFilter) {
                                            "আজ" -> "গতকালের তুলনায়"
                                            "গতকাল" -> "পূর্ববর্তী দিনের তুলনায়"
                                            "এই সপ্তাহ" -> "গত সপ্তাহের তুলনায়"
                                            "এই মাস" -> "গত মাসের তুলনায়"
                                            else -> "পূর্ববর্তী সময়ের তুলনায়"
                                        },
                                        color = Color.White.copy(alpha = 0.75f),
                                        fontSize = 9.5.sp
                                    )
                                    Box(
                                        modifier = Modifier
                                            .background(BadgeGreenBg, shape = RoundedCornerShape(10.dp))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = uiState.salesTrend,
                                            color = BadgeGreenText,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Card 2: আজকের খরচ (Crisp White Card)
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp))
                            .border(1.dp, BorderSubtle, shape = RoundedCornerShape(16.dp))
                            .clickable { onNavigateToExpenses() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(Color(0xFFFFEDE5), shape = RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color(0xFFEA580C),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = when (uiState.selectedDateFilter) {
                                        "আজ" -> "আজকের খরচ"
                                        "গতকাল" -> "গতকালের খরচ"
                                        "এই সপ্তাহ" -> "সাপ্তাহিক খরচ"
                                        "এই মাস" -> "মাসিক খরচ"
                                        else -> "মোট খরচ"
                                    },
                                    color = MediumTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Text(
                                text = uiState.todayExpense,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkTextColor
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (uiState.selectedDateFilter) {
                                        "আজ" -> "গতকালের তুলনায়"
                                        "গতকাল" -> "পূর্ববর্তী দিনের তুলনায়"
                                        "এই সপ্তাহ" -> "গত সপ্তাহের তুলনায়"
                                        "এই মাস" -> "গত মাসের তুলনায়"
                                        else -> "পূর্ববর্তী সময়ের তুলনায়"
                                    },
                                    color = MutedTextColor,
                                    fontSize = 9.5.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .background(BadgeRedBg, shape = RoundedCornerShape(10.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                    Text(
                                        text = uiState.expenseTrend,
                                        color = BadgeRedText,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Row: মোট লাভ & বকেয়া টাকা
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 3: মোট লাভ
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp))
                            .border(1.dp, BorderSubtle, shape = RoundedCornerShape(16.dp))
                            .clickable { onNavigateToReports() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(Color(0xFFE8F5E9), shape = RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                        contentDescription = null,
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = "মোট লাভ",
                                    color = MediumTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = uiState.totalProfit,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTextColor
                                )
                                Box(
                                    modifier = Modifier
                                        .background(BadgeGreenBg, shape = RoundedCornerShape(10.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = uiState.profitTrend,
                                        color = BadgeGreenText,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Card 4: বকেয়া টাকা
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp))
                            .border(1.dp, BorderSubtle, shape = RoundedCornerShape(16.dp))
                            .clickable { onNavigateToCustomers() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CardBackground)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(Color(0xFFF3E5F5), shape = RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Group,
                                        contentDescription = null,
                                        tint = Color(0xFF7B1FA2),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = "বকেয়া টাকা",
                                    color = MediumTextColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = uiState.outstandingDues,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTextColor
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MutedTextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Actions Section (দ্রুত কার্যক্রম)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "দ্রুত কার্যক্রম",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkTextColor
                )
                Text(
                    text = "সব দেখুন",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandTerracotta,
                    modifier = Modifier.clickable { onOpenMenuTab() }
                )
            }

            // 4x2 Grid of Quick Actions
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Row 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        title = "বিক্রি (POS)",
                        icon = Icons.Default.ShoppingCart,
                        iconBg = Color(0xFFFFEDE0),
                        iconTint = Color(0xFFE65100),
                        onClick = onNavigateToPos,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "পণ্য",
                        icon = Icons.Default.Inventory2,
                        iconBg = Color(0xFFE8F5E9),
                        iconTint = Color(0xFF2E7D32),
                        onClick = onNavigateToProducts,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "গ্রাহক",
                        icon = Icons.Default.Group,
                        iconBg = Color(0xFFEDE7F6),
                        iconTint = Color(0xFF6A1B9A),
                        onClick = onNavigateToCustomers,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "সরবরাহকারী",
                        icon = Icons.Default.LocalShipping,
                        iconBg = Color(0xFFE1F5FE),
                        iconTint = Color(0xFF0277BD),
                        onClick = onNavigateToSuppliers,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        title = "খাতা",
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        iconBg = Color(0xFFFFF8E1),
                        iconTint = Color(0xFFF57F17),
                        onClick = onNavigateToCustomers,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "খরচ",
                        icon = Icons.Default.AccountBalanceWallet,
                        iconBg = Color(0xFFFCE4EC),
                        iconTint = Color(0xFFC2185B),
                        onClick = onNavigateToExpenses,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "রিপোর্ট",
                        icon = Icons.Default.BarChart,
                        iconBg = Color(0xFFE0F2F1),
                        iconTint = Color(0xFF00897B),
                        onClick = onNavigateToReports,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "আরো",
                        icon = Icons.Default.MoreHoriz,
                        iconBg = Color(0xFFF5F5F5),
                        iconTint = Color(0xFF757575),
                        onClick = onOpenMenuTab,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Recent Sales Section (সাম্প্রতিক বিক্রি)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "সাম্প্রতিক বিক্রি",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkTextColor
                )
                Text(
                    text = "সব দেখুন",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandTerracotta,
                    modifier = Modifier.clickable { onNavigateToSales() }
                )
            }

            // Recent Sales List Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp))
                    .border(1.dp, BorderSubtle, shape = RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (uiState.recentSales.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "কোন সাম্প্রতিক বিক্রি নেই",
                                fontSize = 13.sp,
                                color = MutedTextColor
                            )
                        }
                    } else {
                        uiState.recentSales.forEachIndexed { index, sale ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigateToSales() }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(Color(0xFFF5F3EF), shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (sale.isWalkIn) Icons.Default.ShoppingBag else Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MediumTextColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sale.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTextColor
                                )
                                Text(
                                    text = sale.itemsCountText,
                                    fontSize = 12.sp,
                                    color = MutedTextColor
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = sale.amountText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTextColor
                                )
                                Text(
                                    text = sale.timeText,
                                    fontSize = 11.sp,
                                    color = MutedTextColor
                                )
                            }
                        }

                        if (index < uiState.recentSales.lastIndex) {
                            HorizontalDivider(
                                color = Color(0xFFF3ECE6),
                                thickness = 0.8.dp,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                    }
                }
            }

        } else {
            // ───────────────── SCREEN 3: STORE & ACTIVITY FEED ─────────────────

            // Store Switcher Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp))
                    .border(1.dp, BorderSubtle, shape = RoundedCornerShape(16.dp))
                    .clickable { onChangeOrganization() },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color(0xFFFFEDE5), shape = RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = BrandTerracotta,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = uiState.activeOrganization?.name ?: "Nazmul Electronics",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkTextColor
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MediumTextColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Mirpur, Dhaka",
                                fontSize = 12.sp,
                                color = MutedTextColor
                            )
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFD1FAE5), shape = RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "প্রধান শাখা",
                                    fontSize = 10.sp,
                                    color = Color(0xFF047857),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MutedTextColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Promotional Feature Banner Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.horizontalGradient(
                                listOf(Color(0xFF3B1B0B), Color(0xFF5E2B0E))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text(
                                text = "আপনার ব্যবসা,\nআরও সহজে",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                lineHeight = 22.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "বিক্রি, খরচ, গ্রাহক,\nখাতা — এক অ্যাপে এক জায়গায়।",
                                fontSize = 11.5.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                lineHeight = 15.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .background(Color.White, shape = RoundedCornerShape(20.dp))
                                    .clickable { onNavigateToPos() }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "এখনই ব্যবহার শুরু করুন",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandTerracotta
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = BrandTerracotta,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        Image(
                            painter = painterResource(id = R.drawable.bebshaos_logo),
                            contentDescription = "BebshaOS",
                            modifier = Modifier
                                .height(56.dp)
                                .aspectRatio(1024f / 341f),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
            }

            // Today's Activities Section (আজকের কার্যক্রম)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "আজকের কার্যক্রম",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkTextColor
                )
                Text(
                    text = "সব দেখুন",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandTerracotta,
                    modifier = Modifier.clickable { onNavigateToSales() }
                )
            }

            // Today's Activity Feed Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 1.dp, shape = RoundedCornerShape(16.dp))
                    .border(1.dp, BorderSubtle, shape = RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardBackground)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    if (uiState.todayActivities.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "কোন কার্যক্রমের তথ্য পাওয়া যায়নি",
                                fontSize = 13.sp,
                                color = MutedTextColor
                            )
                        }
                    } else {
                        uiState.todayActivities.forEachIndexed { index, activity ->
                        val (icon, iconBg, iconTint) = when (activity.type) {
                            ActivityType.SALE -> Triple(Icons.Default.ShoppingCart, Color(0xFFE8F5E9), Color(0xFF2E7D32))
                            ActivityType.CUSTOMER -> Triple(Icons.Default.Group, Color(0xFFE1F5FE), Color(0xFF0277BD))
                            ActivityType.PRODUCT -> Triple(Icons.Default.Inventory2, Color(0xFFFFEDE0), Color(0xFFE65100))
                            ActivityType.EXPENSE -> Triple(Icons.Default.AccountBalanceWallet, Color(0xFFFCE4EC), Color(0xFFC2185B))
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(iconBg, shape = CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activity.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkTextColor
                                )
                                Text(
                                    text = activity.subtitle,
                                    fontSize = 12.sp,
                                    color = MutedTextColor
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                if (activity.amountText != null) {
                                    Text(
                                        text = activity.amountText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkTextColor
                                    )
                                }
                                Text(
                                    text = activity.timeText,
                                    fontSize = 11.sp,
                                    color = MutedTextColor
                                )
                            }
                        }

                        if (index < uiState.todayActivities.lastIndex) {
                            HorizontalDivider(
                                color = Color(0xFFF3ECE6),
                                thickness = 0.8.dp,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                    }
                }
            }

            // Tips Card (টিপস)
            AnimatedVisibility(
                visible = !uiState.isTipsDismissed,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEBF5FB))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(Color(0xFFBBDEFB), shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = Color(0xFF1976D2),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "টিপস",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1565C0)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "বকেয়া টাকা নিয়মিত সংগ্রহ করলে আপনার ব্যবসার নগদ প্রবাহ (Cash Flow) ভালো থাকবে।",
                                fontSize = 12.sp,
                                color = Color(0xFF1E3A8A),
                                lineHeight = 16.sp
                            )
                        }

                        IconButton(
                            onClick = onDismissTips,
                            modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// SCREEN 2: ALL MENU SCREEN ("মেনু" Tab / Search Hub)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun MenuScreenContent(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onNavigateToPos: () -> Unit,
    onNavigateToProducts: () -> Unit,
    onNavigateToCategories: () -> Unit,
    onNavigateToCustomers: () -> Unit,
    onNavigateToSuppliers: () -> Unit,
    onNavigateToPurchases: () -> Unit,
    onNavigateToExpenses: () -> Unit,
    onNavigateToLoans: () -> Unit,
    onNavigateToHisaberKhata: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToTrialBalance: () -> Unit,
    onNavigateToSales: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToJournal: () -> Unit,
    onChangeOrganization: () -> Unit,
    onNavigateToSubscription: () -> Unit,
    onNavigateToTeam: () -> Unit,
    onNavigateToBranches: () -> Unit,
    onNavigateToSync: () -> Unit,
    onNavigateToRoute: (String) -> Unit = {},
    onCheckForUpdates: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Search Bar matching Screen 2
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = {
                Text(
                    text = "কিছু খুঁজুন... (যেমন: পণ্য, গ্রাহক, রিপোর্ট)",
                    fontSize = 13.sp,
                    color = MutedTextColor
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MediumTextColor,
                    modifier = Modifier.size(20.dp)
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = BrandTerracotta,
                unfocusedBorderColor = BorderSubtle
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Section 1: মূল কার্যক্রম
        MenuSectionHeader("মূল কার্যক্রম")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuBigTile(
                title = "বিক্রি (POS)",
                subtitle = "দ্রুত বিক্রি করুন",
                icon = Icons.Default.ShoppingCart,
                iconBg = Color(0xFFFFEDE0),
                iconTint = Color(0xFFE65100),
                onClick = onNavigateToPos,
                modifier = Modifier.weight(1f)
            )
            MenuBigTile(
                title = "পণ্য ব্যবস্থাপনা",
                subtitle = "পণ্য যোগ, সম্পাদনা",
                icon = Icons.Default.Inventory2,
                iconBg = Color(0xFFE8F5E9),
                iconTint = Color(0xFF2E7D32),
                onClick = onNavigateToProducts,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuBigTile(
                title = "গ্রাহক ব্যবস্থাপনা",
                subtitle = "গ্রাহক যোগ ও পরিচালনা",
                icon = Icons.Default.Group,
                iconBg = Color(0xFFEDE7F6),
                iconTint = Color(0xFF6A1B9A),
                onClick = onNavigateToCustomers,
                modifier = Modifier.weight(1f)
            )
            MenuBigTile(
                title = "সরবরাহকারী",
                subtitle = "সরবরাহকারী পরিচালনা",
                icon = Icons.Default.LocalShipping,
                iconBg = Color(0xFFE1F5FE),
                iconTint = Color(0xFF0277BD),
                onClick = onNavigateToSuppliers,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuBigTile(
                title = "ইনভেন্টরি (স্টক)",
                subtitle = "মজুদ পণ্য ও সমন্বয়",
                icon = Icons.Default.Inventory2,
                iconBg = Color(0xFFE0F7FA),
                iconTint = Color(0xFF006064),
                onClick = onNavigateToInventory,
                modifier = Modifier.weight(1f)
            )
            MenuBigTile(
                title = "ক্রয় (Purchases)",
                subtitle = "পণ্য ক্রয় ও হিসাব",
                icon = Icons.Default.ShoppingBag,
                iconBg = Color(0xFFF1F8E9),
                iconTint = Color(0xFF33691E),
                onClick = onNavigateToPurchases,
                modifier = Modifier.weight(1f)
            )
        }

        // Section 2: হিসাব ও আর্থিক কার্যক্রম
        MenuSectionHeader("হিসাব ও আর্থিক কার্যক্রম")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuBigTile(
                title = "হিসাবের খাতা",
                subtitle = "বাকি ও নগদ বিক্রি",
                icon = Icons.AutoMirrored.Filled.MenuBook,
                iconBg = Color(0xFFFFF8E1),
                iconTint = Color(0xFFF57F17),
                onClick = onNavigateToHisaberKhata,
                modifier = Modifier.weight(1f)
            )
            MenuBigTile(
                title = "খরচ",
                subtitle = "দৈনন্দিন খরচ যোগ",
                icon = Icons.Default.AccountBalanceWallet,
                iconBg = Color(0xFFFCE4EC),
                iconTint = Color(0xFFC2185B),
                onClick = onNavigateToExpenses,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuBigTile(
                title = "লোন ও কিস্তি",
                subtitle = "ব্যাংক/ব্যক্তিগত ঋণ",
                icon = Icons.Default.AccountBalance,
                iconBg = Color(0xFFEDE7F6),
                iconTint = Color(0xFF5E35B1),
                onClick = onNavigateToLoans,
                modifier = Modifier.weight(1f)
            )
            MenuBigTile(
                title = "কাস্টমার খাতা",
                subtitle = "বকেয়া টাকা সংগ্রহ",
                icon = Icons.Default.AccountBalanceWallet,
                iconBg = Color(0xFFFFF9C4),
                iconTint = Color(0xFFF57F17),
                onClick = onNavigateToCustomers,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuBigTile(
                title = "লেনদেন",
                subtitle = "সব লেনদেন দেখুন",
                icon = Icons.Default.SwapHoriz,
                iconBg = Color(0xFFE8F5E9),
                iconTint = Color(0xFF2E7D32),
                onClick = onNavigateToJournal,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.weight(1f))
        }

        // Section 3: রিপোর্ট ও বিশ্লেষণ
        MenuSectionHeader("রিপোর্ট ও বিশ্লেষণ")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuBigTile(
                title = "রিপোর্ট",
                subtitle = "বিক্রি, লাভ, খরচ",
                icon = Icons.Default.BarChart,
                iconBg = Color(0xFFE0F2F1),
                iconTint = Color(0xFF00897B),
                onClick = onNavigateToReports,
                modifier = Modifier.weight(1f)
            )
            MenuBigTile(
                title = "বিশ্লেষণ",
                subtitle = "বিস্তারিত বিশ্লেষণ",
                icon = Icons.Default.PieChart,
                iconBg = Color(0xFFEDE7F6),
                iconTint = Color(0xFF6A1B9A),
                onClick = onNavigateToTrialBalance,
                modifier = Modifier.weight(1f)
            )
        }

        // Section: হিসাব, স্টক ও টুলস (website parity)
        MenuSectionHeader("হিসাব, স্টক ও টুলস")
        val parityTiles = listOf(
            Triple("আর্থিক রিপোর্ট", "লাভ-ক্ষতি, ক্রয়, খরচ, স্টক", com.bebshaos.app.ui.navigation.Screen.FinancialReports.route) to Icons.Default.BarChart,
            Triple("মূলধন ও তহবিল", "সম্পদ ও ফান্ড জমা", com.bebshaos.app.ui.navigation.Screen.Capital.route) to Icons.Default.AccountBalanceWallet,
            Triple("হিসাবের লেনদেন", "অ্যাকাউন্ট লেজার", com.bebshaos.app.ui.navigation.Screen.LedgerStatement.route) to Icons.Default.SwapHoriz,
            Triple("হিসাবের তালিকা", "চার্ট অফ অ্যাকাউন্টস", com.bebshaos.app.ui.navigation.Screen.ChartOfAccounts.route) to Icons.Default.PieChart,
            Triple("স্টক আউট / ট্রান্সফার", "নষ্ট পণ্য ও শাখা ট্রান্সফার", com.bebshaos.app.ui.navigation.Screen.StockOperations.route) to Icons.Default.Storefront,
            Triple("পণ্য আর্কাইভ", "আর্কাইভ ও রিস্টোর", com.bebshaos.app.ui.navigation.Screen.ProductArchive.route) to Icons.Default.Settings,
            Triple("খরচের ক্যাটাগরি", "নতুন খাত যোগ", com.bebshaos.app.ui.navigation.Screen.ExpenseCategories.route) to Icons.Default.AccountBalanceWallet,
            Triple("বারকোড লেবেল", "লেবেল তৈরি ও প্রিন্ট", com.bebshaos.app.ui.navigation.Screen.BarcodeLabels.route) to Icons.Default.Settings,
            Triple("প্রতিষ্ঠানের সেটিংস", "নাম ও তথ্য", com.bebshaos.app.ui.navigation.Screen.OrganizationSettings.route) to Icons.Default.ManageAccounts
        )
        parityTiles.chunked(2).forEach { rowTiles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowTiles.forEach { (info, icon) ->
                    MenuBigTile(
                        title = info.first,
                        subtitle = info.second,
                        icon = icon,
                        iconBg = Color(0xFFFFF3E0),
                        iconTint = Color(0xFFE65100),
                        onClick = { onNavigateToRoute(info.third) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowTiles.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Section 4: সেটআপ ও অন্যান্য
        MenuSectionHeader("সেটআপ ও অন্যান্য")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuBigTile(
                title = "শাখা সমূহ (Branches)",
                subtitle = "শাখা যোগ ও পরিচালনা",
                icon = Icons.Default.Storefront,
                iconBg = Color(0xFFFFEDE5),
                iconTint = BrandTerracotta,
                onClick = onNavigateToBranches,
                modifier = Modifier.weight(1f)
            )
            MenuBigTile(
                title = "ব্যবসার সেটআপ",
                subtitle = "প্রতিষ্ঠান ও সেটিংস",
                icon = Icons.Default.Settings,
                iconBg = Color(0xFFF5F5F5),
                iconTint = Color(0xFF616161),
                onClick = onChangeOrganization,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuBigTile(
                title = "টিম ও মেম্বার",
                subtitle = "কর্মচারী ও ভূমিকা",
                icon = Icons.Default.ManageAccounts,
                iconBg = Color(0xFFF3E5F5),
                iconTint = Color(0xFF7B1FA2),
                onClick = onNavigateToTeam,
                modifier = Modifier.weight(1f)
            )
            MenuBigTile(
                title = "বিলিং ও কোটা",
                subtitle = "সাবস্ক্রিপশন ও ব্যবহার",
                icon = Icons.Default.AccountBalanceWallet,
                iconBg = Color(0xFFE8EAF6),
                iconTint = Color(0xFF283593),
                onClick = onNavigateToSubscription,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MenuBigTile(
                title = "অফলাইন সিঙ্ক",
                subtitle = "পেন্ডিং ডাটা সিঙ্ক করুন",
                icon = Icons.Default.Sync,
                iconBg = Color(0xFFE8F5E9),
                iconTint = Color(0xFF2E7D32),
                onClick = onNavigateToSync,
                modifier = Modifier.weight(1f)
            )
            MenuBigTile(
                title = "অ্যাপ আপডেট",
                subtitle = "ভার্সন v${BuildConfig.VERSION_NAME}",
                icon = Icons.Default.SystemUpdate,
                iconBg = Color(0xFFFFF3E0),
                iconTint = Color(0xFFE65100),
                onClick = onCheckForUpdates,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun MenuSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = DarkTextColor,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun MenuBigTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .shadow(elevation = 1.dp, shape = RoundedCornerShape(14.dp))
            .border(1.dp, BorderSubtle, shape = RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(iconBg, shape = RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = DarkTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 10.5.sp,
                    color = MutedTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFFBDBDBD),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// QUICK ACTION COMPONENT (4x2 Grid Tiles for Screen 1)
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .shadow(elevation = 1.dp, shape = RoundedCornerShape(14.dp))
            .border(1.dp, BorderSubtle, shape = RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(iconBg, shape = RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = DarkTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}


@Composable
private fun DeleteAccountDialog(
    isDeleting: Boolean,
    errorMessage: String?,
    onConfirm: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmText by remember { mutableStateOf("") }
    val canDelete = confirmText.trim().equals("DELETE", ignoreCase = true) && !isDeleting

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color(0xFFDC2626)) },
        title = { Text("অ্যাকাউন্ট মুছে ফেলবেন?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "আপনার অ্যাকাউন্ট সাথে সাথে বন্ধ হয়ে যাবে এবং আর লগইন করা যাবে না। " +
                        "যেসব ব্যবসার আপনি একমাত্র মালিক, সেগুলোও বন্ধ হয়ে যাবে।\n\n" +
                        "৩০ দিনের মধ্যে support@bebshaos.com এ যোগাযোগ করলে অ্যাকাউন্ট ও সব ডেটা ফেরত পাবেন। " +
                        "৩০ দিন পর সব ডেটা স্থায়ীভাবে মুছে ফেলা হবে।",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("পাসওয়ার্ড") },
                    supportingText = { Text("Google দিয়ে লগইন করলে খালি রাখুন") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isDeleting,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmText,
                    onValueChange = { confirmText = it },
                    label = { Text("নিশ্চিত করতে DELETE লিখুন") },
                    singleLine = true,
                    enabled = !isDeleting,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMessage != null) {
                    Text(errorMessage, color = Color(0xFFDC2626), style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password) }, enabled = canDelete) {
                Text(if (isDeleting) "মুছে ফেলা হচ্ছে..." else "অ্যাকাউন্ট মুছুন", color = if (canDelete) Color(0xFFDC2626) else Color.Gray)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) { Text("বাদ দিন") }
        }
    )
}
