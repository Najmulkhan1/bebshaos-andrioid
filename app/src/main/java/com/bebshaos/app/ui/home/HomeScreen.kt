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
import androidx.compose.material.icons.filled.SoupKitchen
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TableRestaurant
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Notifications
import com.bebshaos.app.domain.model.BusinessTypes
import com.bebshaos.app.ui.theme.BsAvatar
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDivider
import com.bebshaos.app.ui.theme.BsIconBadge
import com.bebshaos.app.ui.theme.BsListRow
import com.bebshaos.app.ui.theme.BsNotice
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.BsSectionHeader
import com.bebshaos.app.ui.theme.BsSegmented
import com.bebshaos.app.ui.theme.BsSpacing
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTone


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
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoggedOut) {
        if (uiState.isLoggedOut) {
            onLogoutSuccess()
        }
    }

    val avatarInitial = remember(uiState.user?.name) {
        val name = uiState.user?.name?.trim().orEmpty().ifEmpty { uiState.user?.email.orEmpty() }
        if (name.isNotEmpty()) name.first().uppercase() else "?"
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
            .background(BsColors.Canvas),
        containerColor = BsColors.Canvas,
        topBar = {
            val org = uiState.activeOrganization
            HomeTopBar(
                organizationName = org?.name,
                organizationCaption = org?.let { o ->
                    listOfNotNull(
                        BusinessTypes.options.firstOrNull { it.first == o.businessType }?.second,
                        o.roleName?.takeIf { it.isNotBlank() }
                    ).joinToString(" · ").ifEmpty { null }
                },
                avatarInitial = avatarInitial,
                userName = uiState.user?.name?.takeIf { it.isNotBlank() } ?: uiState.user?.email.orEmpty(),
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
                .background(BsColors.Canvas)
        ) {
            when (uiState.currentTab) {
                HomeTab.HOME -> {
                    HomeScreenContent(
                        uiState = uiState,
                        onSelectDateFilter = { viewModel.setDateFilter(it) },
                        onSelectSubView = { viewModel.setSubView(it) },
                        onDismissTips = { viewModel.dismissTips() },
                        onNavigateToPos = onNavigateToPos,
                        onNavigateToProducts = onNavigateToProducts,
                        onNavigateToCustomers = onNavigateToCustomers,
                        onNavigateToSuppliers = onNavigateToSuppliers,
                        onNavigateToExpenses = onNavigateToExpenses,
                        onNavigateToReports = onNavigateToReports,
                        onNavigateToSales = onNavigateToSales,
                        onOpenMenuTab = { viewModel.selectTab(HomeTab.MORE) },
                        onNavigateToRoute = onNavigateToRoute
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
                        onCheckForUpdates = onCheckForUpdates,
                        isPharmacy = uiState.activeOrganization?.isPharmacy == true,
                        isJewellery = uiState.activeOrganization?.isJewellery == true,
                        isRestaurant = uiState.activeOrganization?.isRestaurant == true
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
// TOP BAR: active business (tap to switch), sync, notifications, account menu
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HomeTopBar(
    organizationName: String?,
    organizationCaption: String?,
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
    Column(modifier = Modifier.background(BsColors.Surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 60.dp)
                .padding(start = BsSpacing.sm, end = BsSpacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(BsRadius.sm))
                    .clickable { onChangeOrganization() }
                    .padding(horizontal = BsSpacing.sm, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = organizationName ?: "প্রতিষ্ঠান নির্বাচন করুন",
                        style = MaterialTheme.typography.titleMedium,
                        color = BsColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (organizationCaption != null) {
                        Text(
                            text = organizationCaption,
                            style = MaterialTheme.typography.bodySmall,
                            color = BsColors.InkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "প্রতিষ্ঠান পরিবর্তন",
                    tint = BsColors.InkSecondary,
                    modifier = Modifier.padding(start = 2.dp).size(20.dp)
                )
            }

            IconButton(onClick = onNavigateToSync) {
                Icon(Icons.Default.Sync, contentDescription = "অফলাইন সিঙ্ক", tint = BsColors.InkSecondary)
            }
            IconButton(onClick = onNavigateToNotifications) {
                Icon(Icons.Outlined.Notifications, contentDescription = "নোটিফিকেশন", tint = BsColors.InkSecondary)
            }

            Box(modifier = Modifier.padding(start = BsSpacing.xs, end = BsSpacing.xs)) {
                BsAvatar(initial = avatarInitial, onClick = { onShowAccountMenuChange(true) })

                DropdownMenu(
                    expanded = showAccountMenu,
                    onDismissRequest = { onShowAccountMenuChange(false) }
                ) {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = BsSpacing.lg, vertical = 10.dp)
                            .width(220.dp)
                    ) {
                        Text(
                            text = userName,
                            style = MaterialTheme.typography.titleSmall,
                            color = BsColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (userEmail.isNotBlank()) {
                            Text(
                                text = userEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = BsColors.InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    BsDivider()
                    AccountMenuItem("প্রতিষ্ঠান পরিবর্তন", Icons.Default.SwapHoriz) {
                        onShowAccountMenuChange(false); onChangeOrganization()
                    }
                    AccountMenuItem("অফলাইন সিঙ্ক", Icons.Default.Sync) {
                        onShowAccountMenuChange(false); onNavigateToSync()
                    }
                    BsDivider()
                    AccountMenuItem("লগআউট", Icons.AutoMirrored.Filled.Logout) {
                        onShowAccountMenuChange(false); onLogout()
                    }
                    AccountMenuItem("সব ডিভাইস থেকে লগআউট", Icons.AutoMirrored.Filled.ExitToApp) {
                        onShowAccountMenuChange(false); onLogoutAll()
                    }
                    BsDivider()
                    AccountMenuItem("অ্যাকাউন্ট মুছে ফেলুন", Icons.Default.DeleteForever, danger = true) {
                        onShowAccountMenuChange(false); onDeleteAccount()
                    }
                }
            }
        }
        BsDivider()
    }
}

@Composable
private fun AccountMenuItem(label: String, icon: ImageVector, danger: Boolean = false, onClick: () -> Unit) {
    val tint = if (danger) BsColors.Danger else BsColors.Ink
    DropdownMenuItem(
        text = { Text(label, style = MaterialTheme.typography.bodyMedium, color = tint) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = if (danger) BsColors.Danger else BsColors.InkSecondary, modifier = Modifier.size(20.dp)) },
        onClick = onClick
    )
}

private val DateFilters = listOf("আজ", "গতকাল", "এই সপ্তাহ", "এই মাস")

private fun periodLabel(filter: String, base: String): String = when (filter) {
    "আজ" -> "আজকের $base"
    "গতকাল" -> "গতকালের $base"
    "এই সপ্তাহ" -> "এই সপ্তাহের $base"
    "এই মাস" -> "এই মাসের $base"
    else -> "মোট $base"
}

private fun comparisonLabel(filter: String): String = when (filter) {
    "আজ" -> "গতকালের তুলনায়"
    "গতকাল" -> "আগের দিনের তুলনায়"
    "এই সপ্তাহ" -> "গত সপ্তাহের তুলনায়"
    "এই মাস" -> "গত মাসের তুলনায়"
    else -> "আগের সময়ের তুলনায়"
}

/** "-12%" / "−১২%" → Danger, anything else non-zero → Success, zero → Neutral. */
private fun trendTone(trend: String, higherIsGood: Boolean = true): BsTone {
    val t = trend.trim()
    val isZero = t.trimStart('+', '-', '−').trimEnd('%').all { it == '0' || it == '০' || it == '.' }
    if (t.isEmpty() || isZero) return BsTone.Neutral
    val negative = t.startsWith("-") || t.startsWith("−")
    val good = if (higherIsGood) !negative else negative
    return if (good) BsTone.Success else BsTone.Danger
}

private fun greeting(): String = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "শুভ সকাল"
    in 12..15 -> "শুভ দুপুর"
    in 16..17 -> "শুভ বিকাল"
    else -> "শুভ সন্ধ্যা"
}

// ─────────────────────────────────────────────────────────────────────────────
// HOME CONTENT: overview (figures, quick actions, recent sales) | activity feed
// ─────────────────────────────────────────────────────────────────────────────
@Composable
private fun HomeScreenContent(
    uiState: HomeUiState,
    onSelectDateFilter: (String) -> Unit,
    onSelectSubView: (HomeSubView) -> Unit,
    onDismissTips: () -> Unit,
    onNavigateToPos: () -> Unit,
    onNavigateToProducts: () -> Unit,
    onNavigateToCustomers: () -> Unit,
    onNavigateToSuppliers: () -> Unit,
    onNavigateToExpenses: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToSales: () -> Unit,
    onOpenMenuTab: () -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BsSpacing.screen, vertical = BsSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BsSpacing.lg)
    ) {
        BsSegmented(
            options = listOf("সারসংক্ষেপ", "আজকের কার্যক্রম"),
            selectedIndex = if (uiState.subView == HomeSubView.OVERVIEW) 0 else 1,
            onSelect = { onSelectSubView(if (it == 0) HomeSubView.OVERVIEW else HomeSubView.ACTIVITIES) }
        )

        if (uiState.subView == HomeSubView.OVERVIEW) {
            val firstName = uiState.user?.name?.trim()?.takeIf { it.isNotEmpty() }
            Text(
                text = if (firstName != null) "${greeting()}, $firstName" else greeting(),
                style = MaterialTheme.typography.headlineSmall,
                color = BsColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Period filter: all four options visible, one tap
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(BsSpacing.sm)
            ) {
                DateFilters.forEach { option ->
                    BsChip(
                        label = option,
                        selected = uiState.selectedDateFilter == option,
                        onClick = { onSelectDateFilter(option) }
                    )
                }
            }

            // Headline figure: sales for the period, with the main action under it
            BsCard(onClick = onNavigateToSales) {
                Text(
                    text = periodLabel(uiState.selectedDateFilter, "বিক্রি"),
                    style = MaterialTheme.typography.labelMedium,
                    color = BsColors.InkSecondary
                )
                Spacer(Modifier.height(BsSpacing.xs))
                Text(
                    text = uiState.todaySales,
                    style = MaterialTheme.typography.displaySmall,
                    color = BsColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(BsSpacing.xs))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BsBadge(uiState.salesTrend, tone = trendTone(uiState.salesTrend))
                    Text(comparisonLabel(uiState.selectedDateFilter), style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
                }
                Spacer(Modifier.height(BsSpacing.lg))
                BsPrimaryButton(
                    text = "নতুন বিক্রি",
                    leadingIcon = Icons.Default.ShoppingCart,
                    onClick = onNavigateToPos,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Secondary figures as rows: easier to compare than a grid of tiles
            BsCard(contentPadding = PaddingValues(0.dp)) {
                BsListRow(
                    title = periodLabel(uiState.selectedDateFilter, "খরচ"),
                    leadingIcon = Icons.Default.AccountBalanceWallet,
                    trailingText = uiState.todayExpense,
                    trailing = { BsBadge(uiState.expenseTrend, tone = trendTone(uiState.expenseTrend, higherIsGood = false)) },
                    onClick = onNavigateToExpenses
                )
                BsDivider(inset = 64.dp)
                BsListRow(
                    title = "মোট লাভ",
                    leadingIcon = Icons.AutoMirrored.Filled.TrendingUp,
                    trailingText = uiState.totalProfit,
                    trailingColor = BsColors.Success,
                    trailing = { BsBadge(uiState.profitTrend, tone = trendTone(uiState.profitTrend)) },
                    onClick = onNavigateToReports
                )
                BsDivider(inset = 64.dp)
                BsListRow(
                    title = "গ্রাহকের কাছে বকেয়া",
                    leadingIcon = Icons.Default.Group,
                    trailingText = uiState.outstandingDues,
                    trailingColor = BsColors.Danger,
                    showChevron = true,
                    onClick = onNavigateToCustomers
                )
            }

            BsSectionHeader(title = "দ্রুত কাজ", actionLabel = "সব দেখুন", onAction = onOpenMenuTab)
            BsCard(contentPadding = PaddingValues(vertical = BsSpacing.sm, horizontal = BsSpacing.xs)) {
                // A restaurant opens its tables and kitchen all day, so they take two of the eight tiles.
                val isRestaurant = uiState.activeOrganization?.isRestaurant == true
                val actions = listOfNotNull(
                    if (isRestaurant) Triple("টেবিল", Icons.Default.TableRestaurant) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Restaurant.route) } else null,
                    if (isRestaurant) Triple("রান্নাঘর", Icons.Default.SoupKitchen) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Kitchen.route) } else null,
                    Triple("পণ্য", Icons.Default.Inventory2, onNavigateToProducts),
                    Triple("গ্রাহক", Icons.Default.Group, onNavigateToCustomers),
                    if (isRestaurant) null else Triple("সরবরাহকারী", Icons.Default.LocalShipping, onNavigateToSuppliers),
                    if (isRestaurant) null else Triple("খাতা", Icons.AutoMirrored.Filled.MenuBook, onNavigateToCustomers),
                    Triple("খরচ", Icons.Default.AccountBalanceWallet, onNavigateToExpenses),
                    Triple("বিক্রির তালিকা", Icons.AutoMirrored.Filled.ReceiptLong, onNavigateToSales),
                    Triple("রিপোর্ট", Icons.Default.BarChart, onNavigateToReports),
                    Triple("আরো", Icons.Default.GridView, onOpenMenuTab)
                )
                actions.chunked(4).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        row.forEach { (label, icon, action) ->
                            QuickActionTile(title = label, icon = icon, onClick = action, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            BsSectionHeader(title = "সাম্প্রতিক বিক্রি", actionLabel = "সব দেখুন", onAction = onNavigateToSales)
            BsCard(contentPadding = PaddingValues(0.dp)) {
                if (uiState.recentSales.isEmpty()) {
                    EmptyLine("এখনো কোনো বিক্রি হয়নি")
                } else {
                    uiState.recentSales.forEachIndexed { index, sale ->
                        BsListRow(
                            title = sale.title,
                            subtitle = sale.itemsCountText,
                            leadingIcon = if (sale.isWalkIn) Icons.Default.ShoppingBag else Icons.Default.Person,
                            trailingText = sale.amountText,
                            trailingCaption = sale.timeText,
                            onClick = onNavigateToSales
                        )
                        if (index < uiState.recentSales.lastIndex) BsDivider(inset = 64.dp)
                    }
                }
            }
        } else {
            BsSectionHeader(title = "আজকের কার্যক্রম", actionLabel = "সব দেখুন", onAction = onNavigateToSales)
            BsCard(contentPadding = PaddingValues(0.dp)) {
                if (uiState.todayActivities.isEmpty()) {
                    EmptyLine("আজ এখনো কোনো কার্যক্রম নেই")
                } else {
                    uiState.todayActivities.forEachIndexed { index, activity ->
                        val icon = when (activity.type) {
                            ActivityType.SALE -> Icons.Default.ShoppingCart
                            ActivityType.CUSTOMER -> Icons.Default.Group
                            ActivityType.PRODUCT -> Icons.Default.Inventory2
                            ActivityType.EXPENSE -> Icons.Default.AccountBalanceWallet
                        }
                        BsListRow(
                            title = activity.title,
                            subtitle = activity.subtitle,
                            leadingIcon = icon,
                            trailingText = activity.amountText,
                            trailingCaption = activity.timeText
                        )
                        if (index < uiState.todayActivities.lastIndex) BsDivider(inset = 64.dp)
                    }
                }
            }

            AnimatedVisibility(visible = !uiState.isTipsDismissed, enter = fadeIn(), exit = fadeOut()) {
                BsNotice(
                    title = "পরামর্শ",
                    text = "বকেয়া টাকা নিয়মিত তুললে দোকানে নগদ টাকার টান পড়ে না।",
                    icon = Icons.Outlined.Lightbulb,
                    tone = BsTone.Info,
                    trailing = {
                        IconButton(onClick = onDismissTips, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন", tint = BsColors.InkMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(BsSpacing.sm))
    }
}

@Composable
private fun EmptyLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = BsColors.InkMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = BsSpacing.xl, horizontal = BsSpacing.lg)
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// MENU TAB: every module, grouped, searchable
// ─────────────────────────────────────────────────────────────────────────────
private data class MenuEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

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
    onCheckForUpdates: () -> Unit = {},
    isPharmacy: Boolean = false,
    isJewellery: Boolean = false,
    isRestaurant: Boolean = false
) {
    val groups: List<Pair<String, List<MenuEntry>>> = listOf(
        "বিক্রি ও পণ্য" to listOfNotNull(
            MenuEntry("বিক্রি (POS)", "দ্রুত বিক্রি করুন", Icons.Default.ShoppingCart, onNavigateToPos),
            if (isRestaurant) MenuEntry("টেবিল ও অর্ডার", "অর্ডার নিন ও বিল করুন", Icons.Default.TableRestaurant) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Restaurant.route) } else null,
            if (isRestaurant) MenuEntry("রান্নাঘর", "কী রান্না বাকি দেখুন", Icons.Default.SoupKitchen) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Kitchen.route) } else null,
            if (isJewellery) MenuEntry("সোনা-রুপার রেট", "আজকের রেট দিন", Icons.Default.Diamond) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.MetalRates.route) } else null,
            MenuEntry("বিক্রির তালিকা", "আগের সব বিক্রি", Icons.AutoMirrored.Filled.ReceiptLong, onNavigateToSales),
            MenuEntry(if (isPharmacy) "ওষুধ ও পণ্য" else "পণ্য", "পণ্য যোগ ও সম্পাদনা", Icons.Default.Inventory2, onNavigateToProducts),
            MenuEntry("ক্যাটাগরি", "পণ্যের ধরন সাজান", Icons.Default.Category, onNavigateToCategories),
            MenuEntry("স্টক", "মজুদ ও সমন্বয়", Icons.Default.Warehouse, onNavigateToInventory),
            if (isPharmacy) MenuEntry("মেয়াদ ও ব্যাচ", "মেয়াদ শেষ ও শীঘ্রই শেষ হবে", Icons.Default.EventBusy) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Expiry.route) } else null,
            MenuEntry("ক্রয়", "পণ্য কেনা ও হিসাব", Icons.Default.ShoppingBag, onNavigateToPurchases),
            MenuEntry("স্টক আউট / ট্রান্সফার", "নষ্ট পণ্য ও শাখা ট্রান্সফার", Icons.Default.SwapHoriz) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.StockOperations.route) },
            MenuEntry("বারকোড লেবেল", "লেবেল তৈরি ও প্রিন্ট", Icons.Default.QrCode2) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.BarcodeLabels.route) },
            MenuEntry("পণ্য আর্কাইভ", "আর্কাইভ ও ফেরত আনা", Icons.Default.Archive) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.ProductArchive.route) }
        ),
        "মানুষ" to listOf(
            MenuEntry("গ্রাহক", "গ্রাহক ও বকেয়া", Icons.Default.Group, onNavigateToCustomers),
            MenuEntry("সরবরাহকারী", "সরবরাহকারী ও পাওনা", Icons.Default.LocalShipping, onNavigateToSuppliers)
        ),
        "হিসাব" to listOf(
            MenuEntry("হিসাবের খাতা", "বাকি ও নগদ বিক্রি", Icons.AutoMirrored.Filled.MenuBook, onNavigateToHisaberKhata),
            MenuEntry("কাস্টমার খাতা", "বকেয়া টাকা আদায়", Icons.Default.AccountBalanceWallet, onNavigateToCustomers),
            MenuEntry("খরচ", "দৈনন্দিন খরচ", Icons.Default.Payments, onNavigateToExpenses),
            MenuEntry("খরচের ক্যাটাগরি", "খরচের খাত", Icons.Default.Category) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.ExpenseCategories.route) },
            MenuEntry("লোন ও কিস্তি", "ব্যাংক / ব্যক্তিগত ঋণ", Icons.Default.AccountBalance, onNavigateToLoans),
            MenuEntry("মূলধন ও তহবিল", "সম্পদ ও ফান্ড জমা", Icons.Default.Savings) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Capital.route) },
            MenuEntry("লেনদেন", "সব জার্নাল এন্ট্রি", Icons.Default.SwapHoriz, onNavigateToJournal),
            MenuEntry("হিসাবের লেনদেন", "অ্যাকাউন্ট লেজার", Icons.Default.Receipt) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.LedgerStatement.route) },
            MenuEntry("হিসাবের তালিকা", "চার্ট অফ অ্যাকাউন্টস", Icons.Default.AccountTree) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.ChartOfAccounts.route) }
        ),
        "রিপোর্ট" to listOf(
            MenuEntry("রিপোর্ট", "বিক্রি, লাভ, খরচ", Icons.Default.BarChart, onNavigateToReports),
            MenuEntry("আর্থিক রিপোর্ট", "লাভ-ক্ষতি, ক্রয়, স্টক", Icons.Default.Description) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.FinancialReports.route) },
            MenuEntry("ট্রায়াল ব্যালেন্স", "হিসাবের মিল যাচাই", Icons.Default.PieChart, onNavigateToTrialBalance)
        ),
        "সেটিংস" to listOf(
            MenuEntry("প্রতিষ্ঠানের সেটিংস", "নাম ও তথ্য", Icons.Default.Settings) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.OrganizationSettings.route) },
            MenuEntry("শাখা", "শাখা যোগ ও পরিচালনা", Icons.Default.Storefront, onNavigateToBranches),
            MenuEntry("টিম ও সদস্য", "কর্মচারী ও ভূমিকা", Icons.Default.ManageAccounts, onNavigateToTeam),
            MenuEntry("বিলিং ও প্যাকেজ", "সাবস্ক্রিপশন ও ব্যবহার", Icons.Default.CreditCard, onNavigateToSubscription),
            MenuEntry("প্রতিষ্ঠান পরিবর্তন", "অন্য ব্যবসায় যান", Icons.Default.SwapHoriz, onChangeOrganization),
            MenuEntry("অফলাইন সিঙ্ক", "জমে থাকা ডেটা পাঠান", Icons.Default.Sync, onNavigateToSync),
            MenuEntry("অ্যাপ আপডেট", "ভার্সন ${BuildConfig.VERSION_NAME}", Icons.Default.SystemUpdate, onCheckForUpdates)
        )
    )

    val query = searchQuery.trim()
    val visibleGroups = if (query.isEmpty()) groups else groups.mapNotNull { (title, entries) ->
        val hits = entries.filter { it.title.contains(query, ignoreCase = true) || it.subtitle.contains(query, ignoreCase = true) }
        if (hits.isEmpty()) null else title to hits
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = BsSpacing.screen, vertical = BsSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BsSpacing.sm)
    ) {
        BsTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = "খুঁজুন: পণ্য, গ্রাহক, রিপোর্ট…",
            leadingIcon = Icons.Default.Search,
            trailing = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "মুছুন", tint = BsColors.InkMuted)
                    }
                }
            } else null
        )

        if (visibleGroups.isEmpty()) {
            EmptyLine("\"$query\" নামে কিছু পাওয়া যায়নি")
        }

        visibleGroups.forEach { (title, entries) ->
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = BsColors.InkSecondary,
                modifier = Modifier.padding(top = BsSpacing.md, start = BsSpacing.xs, bottom = BsSpacing.xxs)
            )
            BsCard(contentPadding = PaddingValues(0.dp)) {
                entries.forEachIndexed { i, entry ->
                    BsListRow(
                        title = entry.title,
                        subtitle = entry.subtitle,
                        leadingIcon = entry.icon,
                        showChevron = true,
                        onClick = entry.onClick
                    )
                    if (i < entries.lastIndex) BsDivider(inset = 64.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(BsSpacing.xl))
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(BsRadius.sm))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BsIconBadge(icon = icon, size = 40.dp)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = BsColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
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
        icon = { Icon(Icons.Default.DeleteForever, contentDescription = null, tint = BsColors.Danger) },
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
                    Text(errorMessage, color = BsColors.Danger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password) }, enabled = canDelete) {
                Text(if (isDeleting) "মুছে ফেলা হচ্ছে..." else "অ্যাকাউন্ট মুছুন", color = if (canDelete) BsColors.Danger else BsColors.InkDisabled)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDeleting) { Text("বাদ দিন") }
        }
    )
}
