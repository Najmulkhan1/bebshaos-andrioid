package com.bebshaos.app.ui.home

import com.bebshaos.app.ui.theme.bsTextFieldColors
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material.icons.outlined.Warehouse
import com.bebshaos.app.BuildConfig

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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.bebshaos.app.domain.model.BusinessMenus
import com.bebshaos.app.domain.model.BusinessTypes
import com.bebshaos.app.ui.theme.BsAvatar
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsHeroFigure
import com.bebshaos.app.ui.theme.BsHeroCard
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

    // From the menu, back goes home first instead of closing the app
    BackHandler(enabled = uiState.currentTab != HomeTab.HOME) { viewModel.selectTab(HomeTab.HOME) }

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
                        isRestaurant = uiState.activeOrganization?.isRestaurant == true,
                        businessType = uiState.activeOrganization?.businessType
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
    Column(modifier = Modifier.background(BsColors.Canvas)) {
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
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "প্রতিষ্ঠান পরিবর্তন",
                    tint = BsColors.InkSecondary,
                    modifier = Modifier.padding(start = 2.dp).size(20.dp)
                )
            }

            IconButton(onClick = onNavigateToSync) {
                Icon(Icons.Outlined.Sync, contentDescription = "অফলাইন সিঙ্ক", tint = BsColors.InkSecondary)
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
                    AccountMenuItem("প্রতিষ্ঠান পরিবর্তন", Icons.Outlined.SwapHoriz) {
                        onShowAccountMenuChange(false); onChangeOrganization()
                    }
                    AccountMenuItem("অফলাইন সিঙ্ক", Icons.Outlined.Sync) {
                        onShowAccountMenuChange(false); onNavigateToSync()
                    }
                    BsDivider()
                    AccountMenuItem("লগআউট", Icons.AutoMirrored.Outlined.Logout) {
                        onShowAccountMenuChange(false); onLogout()
                    }
                    AccountMenuItem("সব ডিভাইস থেকে লগআউট", Icons.AutoMirrored.Outlined.ExitToApp) {
                        onShowAccountMenuChange(false); onLogoutAll()
                    }
                    BsDivider()
                    AccountMenuItem("অ্যাকাউন্ট মুছে ফেলুন", Icons.Outlined.DeleteForever, danger = true) {
                        onShowAccountMenuChange(false); onDeleteAccount()
                    }
                }
            }
        }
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
    val period = uiState.selectedDateFilter
    val showProducts = BusinessMenus.showsProducts(uiState.activeOrganization?.businessType)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = BsSpacing.screen, end = BsSpacing.screen, top = BsSpacing.xs, bottom = BsSpacing.xl),
        verticalArrangement = Arrangement.spacedBy(BsSpacing.lg)
    ) {
        val firstName = uiState.user?.name?.trim()?.takeIf { it.isNotEmpty() }
        Text(
            text = if (firstName != null) "${greeting()}, $firstName" else greeting(),
            style = MaterialTheme.typography.headlineSmall,
            color = BsColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // One dark card carries the day's money: sales large, the rest under it
        BsHeroCard(contentPadding = PaddingValues(BsSpacing.sm)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(BsRadius.control))
                    .background(BsColors.InkSurfaceRaised)
                    .padding(BsSpacing.xs)
            ) {
                DateFilters.forEach { option ->
                    val on = period == option
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(BsRadius.sm))
                            .background(if (on) BsColors.Surface else Color.Transparent)
                            .clickable { onSelectDateFilter(option) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            option,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (on) BsColors.Ink else BsColors.OnInkMuted,
                            maxLines = 1
                        )
                    }
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(BsRadius.control))
                    .clickable(onClick = onNavigateToSales)
                    .padding(start = BsSpacing.md, end = BsSpacing.md, top = BsSpacing.lg, bottom = BsSpacing.sm)
            ) {
                Text(periodLabel(period, "বিক্রি"), style = MaterialTheme.typography.bodyMedium, color = BsColors.OnInkMuted)
                Text(
                    text = uiState.todaySales,
                    style = MaterialTheme.typography.displayMedium,
                    color = BsColors.OnInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (uiState.salesTrend.isNotEmpty()) Text(
                    text = "${uiState.salesTrend} ${comparisonLabel(period)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (trendTone(uiState.salesTrend) == BsTone.Danger) BsColors.OnInkDanger else BsColors.OnInkSuccess
                )
            }
            HorizontalDivider(Modifier.padding(horizontal = BsSpacing.md), color = BsColors.InkSurfaceRaised)
            Row(Modifier.fillMaxWidth().padding(horizontal = BsSpacing.md, vertical = BsSpacing.sm), horizontalArrangement = Arrangement.spacedBy(BsSpacing.md)) {
                BsHeroFigure(
                    if (uiState.isLoss) "নিট ক্ষতি" else "নিট লাভ", uiState.totalProfit, Modifier.weight(1f),
                    valueColor = when {
                        uiState.isLoss -> BsColors.OnInkDanger
                        uiState.totalProfit.any { it in '1'..'9' } -> BsColors.OnInkSuccess
                        else -> BsColors.OnInk
                    },
                    onClick = onNavigateToReports
                )
                BsHeroFigure("খরচ", uiState.todayExpense, Modifier.weight(1f), onClick = onNavigateToExpenses)
                BsHeroFigure("মোট বকেয়া", uiState.outstandingDues, Modifier.weight(1f), onClick = onNavigateToCustomers)
            }
        }

        if (showProducts) BsPrimaryButton(
            text = "নতুন বিক্রি",
            leadingIcon = Icons.Outlined.ShoppingCart,
            onClick = onNavigateToPos,
            modifier = Modifier.fillMaxWidth()
        )

        BsSectionHeader(title = "দ্রুত কাজ", actionLabel = "সব দেখুন", onAction = onOpenMenuTab)
        BsCard(contentPadding = PaddingValues(vertical = BsSpacing.md, horizontal = BsSpacing.xs)) {
            // A restaurant opens its tables and kitchen all day, so they take two of the eight tiles.
            val isRestaurant = uiState.activeOrganization?.isRestaurant == true
            val actions = listOfNotNull(
                if (isRestaurant) Triple("টেবিল", Icons.Outlined.TableRestaurant) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Restaurant.route) } else null,
                if (isRestaurant) Triple("রান্নাঘর", Icons.Outlined.SoupKitchen) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Kitchen.route) } else null,
                if (showProducts) Triple("পণ্য", Icons.Outlined.Inventory2, onNavigateToProducts) else null,
                Triple("গ্রাহক", Icons.Outlined.Group, onNavigateToCustomers),
                if (isRestaurant) null else Triple("সরবরাহকারী", Icons.Outlined.LocalShipping, onNavigateToSuppliers),
                if (isRestaurant) null else Triple("খাতা", Icons.AutoMirrored.Outlined.MenuBook, onNavigateToCustomers),
                Triple("খরচ", Icons.Outlined.AccountBalanceWallet, onNavigateToExpenses),
                Triple("বিক্রির তালিকা", Icons.AutoMirrored.Outlined.ReceiptLong, onNavigateToSales),
                Triple("রিপোর্ট", Icons.Outlined.BarChart, onNavigateToReports),
                Triple("আরো", Icons.Outlined.GridView, onOpenMenuTab)
            )
            actions.chunked(4).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    row.forEach { (label, icon, action) ->
                        QuickActionTile(title = label, icon = icon, onClick = action, modifier = Modifier.weight(1f))
                    }
                    // Keeps tiles the same size when the last row is short
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        BsSegmented(
            options = listOf("সাম্প্রতিক বিক্রি", "আজকের কার্যক্রম"),
            selectedIndex = if (uiState.subView == HomeSubView.OVERVIEW) 0 else 1,
            onSelect = { onSelectSubView(if (it == 0) HomeSubView.OVERVIEW else HomeSubView.ACTIVITIES) }
        )
        BsCard(contentPadding = PaddingValues(vertical = BsSpacing.xs)) {
            if (uiState.subView == HomeSubView.OVERVIEW) {
                if (uiState.recentSales.isEmpty()) EmptyLine("এখনো কোনো বিক্রি হয়নি")
                uiState.recentSales.forEach { sale ->
                    BsListRow(
                        title = if (sale.isWalkIn) "সাধারণ ক্রেতা" else sale.title,
                        subtitle = sale.itemsCountText,
                        leadingIcon = if (sale.isWalkIn) Icons.Outlined.ShoppingBag else Icons.Outlined.Person,
                        trailingText = sale.amountText,
                        trailingCaption = sale.timeText,
                        onClick = onNavigateToSales
                    )
                }
            } else {
                if (uiState.todayActivities.isEmpty()) EmptyLine("আজ এখনো কোনো কার্যক্রম নেই")
                uiState.todayActivities.forEach { activity ->
                    BsListRow(
                        title = activity.title,
                        subtitle = activity.subtitle,
                        leadingIcon = when (activity.type) {
                            ActivityType.SALE -> Icons.Outlined.ShoppingCart
                            ActivityType.CUSTOMER -> Icons.Outlined.Group
                            ActivityType.PRODUCT -> Icons.Outlined.Inventory2
                            ActivityType.EXPENSE -> Icons.Outlined.AccountBalanceWallet
                        },
                        trailingText = activity.amountText,
                        trailingCaption = activity.timeText
                    )
                }
            }
        }
        BsTextButton("সব বিক্রি দেখুন", onNavigateToSales, Modifier.fillMaxWidth())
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
private const val ADVANCED_GROUP = "অ্যাডভান্সড হিসাব"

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
    isRestaurant: Boolean = false,
    businessType: String? = null
) {
    val showProducts = BusinessMenus.showsProducts(businessType)
    val showBarcodes = BusinessMenus.showsBarcodes(businessType)
    val groups: List<Pair<String, List<MenuEntry>>> = listOf(
        "বিক্রি ও পণ্য" to listOfNotNull(
            if (showProducts) MenuEntry("বিক্রি (POS)", "দ্রুত বিক্রি করুন", Icons.Outlined.ShoppingCart, onNavigateToPos) else null,
            if (isRestaurant) MenuEntry("টেবিল ও অর্ডার", "অর্ডার নিন ও বিল করুন", Icons.Outlined.TableRestaurant) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Restaurant.route) } else null,
            if (isRestaurant) MenuEntry("রান্নাঘর", "কী রান্না বাকি দেখুন", Icons.Outlined.SoupKitchen) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Kitchen.route) } else null,
            if (isJewellery) MenuEntry("সোনা-রুপার রেট", "আজকের রেট দিন", Icons.Outlined.Diamond) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.MetalRates.route) } else null,
            MenuEntry("বিক্রির তালিকা", "আগের সব বিক্রি", Icons.AutoMirrored.Outlined.ReceiptLong, onNavigateToSales),
            if (showProducts) MenuEntry(if (isPharmacy) "ওষুধ ও পণ্য" else "পণ্য", "পণ্য যোগ ও সম্পাদনা", Icons.Outlined.Inventory2, onNavigateToProducts) else null,
            if (showProducts) MenuEntry("ক্যাটাগরি", "পণ্যের ধরন সাজান", Icons.Outlined.Category, onNavigateToCategories) else null,
            if (showProducts) MenuEntry("স্টক", "মজুদ ও সমন্বয়", Icons.Outlined.Warehouse, onNavigateToInventory) else null,
            if (isPharmacy) MenuEntry("মেয়াদ ও ব্যাচ", "মেয়াদ শেষ ও শীঘ্রই শেষ হবে", Icons.Outlined.EventBusy) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Expiry.route) } else null,
            MenuEntry("ক্রয়", "পণ্য কেনা ও হিসাব", Icons.Outlined.ShoppingBag, onNavigateToPurchases),
            if (showProducts) MenuEntry("স্টক আউট / ট্রান্সফার", "নষ্ট পণ্য ও শাখা ট্রান্সফার", Icons.Outlined.SwapHoriz) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.StockOperations.route) } else null,
            if (showBarcodes) MenuEntry("বারকোড লেবেল", "লেবেল তৈরি ও প্রিন্ট", Icons.Outlined.QrCode2) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.BarcodeLabels.route) } else null,
            if (showProducts) MenuEntry("পণ্য আর্কাইভ", "আর্কাইভ ও ফেরত আনা", Icons.Outlined.Archive) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.ProductArchive.route) } else null
        ),
        "মানুষ" to listOf(
            MenuEntry("গ্রাহক", "গ্রাহক ও বকেয়া", Icons.Outlined.Group, onNavigateToCustomers),
            MenuEntry("সরবরাহকারী", "সরবরাহকারী ও পাওনা", Icons.Outlined.LocalShipping, onNavigateToSuppliers)
        ),
        "হিসাব" to listOf(
            MenuEntry("হিসাবের খাতা", "বাকি ও নগদ বিক্রি", Icons.AutoMirrored.Outlined.MenuBook, onNavigateToHisaberKhata),
            MenuEntry("কাস্টমার খাতা", "বকেয়া টাকা আদায়", Icons.Outlined.AccountBalanceWallet, onNavigateToCustomers),
            MenuEntry("খরচ", "দৈনন্দিন খরচ", Icons.Outlined.Payments, onNavigateToExpenses),
            MenuEntry("খরচের ক্যাটাগরি", "খরচের খাত", Icons.Outlined.Category) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.ExpenseCategories.route) },
            MenuEntry("লোন ও কিস্তি", "ব্যাংক / ব্যক্তিগত ঋণ", Icons.Outlined.AccountBalance, onNavigateToLoans),
            MenuEntry("মূলধন ও তহবিল", "সম্পদ ও ফান্ড জমা", Icons.Outlined.Savings) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.Capital.route) }
        ),
        "রিপোর্ট" to listOf(
            MenuEntry("রিপোর্ট", "বিক্রি, লাভ, খরচ", Icons.Outlined.BarChart, onNavigateToReports),
            MenuEntry("আর্থিক রিপোর্ট", "লাভ-ক্ষতি, ক্রয়, স্টক", Icons.Outlined.Description) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.FinancialReports.route) }
        ),
        ADVANCED_GROUP to listOf(
            MenuEntry("হিসাবের লেনদেন", "অ্যাকাউন্ট লেজার", Icons.Outlined.Receipt) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.LedgerStatement.route) },
            MenuEntry("হিসাবের তালিকা", "চার্ট অফ অ্যাকাউন্টস", Icons.Outlined.AccountTree) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.ChartOfAccounts.route) },
            MenuEntry("লেনদেন", "সব জার্নাল এন্ট্রি", Icons.Outlined.SwapHoriz, onNavigateToJournal),
            MenuEntry("ট্রায়াল ব্যালেন্স", "হিসাবের মিল যাচাই", Icons.Outlined.PieChart, onNavigateToTrialBalance)
        ),
        "সেটিংস" to listOf(
            MenuEntry("প্রতিষ্ঠানের সেটিংস", "নাম ও তথ্য", Icons.Outlined.Settings) { onNavigateToRoute(com.bebshaos.app.ui.navigation.Screen.OrganizationSettings.route) },
            MenuEntry("শাখা", "শাখা যোগ ও পরিচালনা", Icons.Outlined.Storefront, onNavigateToBranches),
            MenuEntry("টিম ও সদস্য", "কর্মচারী ও ভূমিকা", Icons.Outlined.ManageAccounts, onNavigateToTeam),
            MenuEntry("বিলিং ও প্যাকেজ", "সাবস্ক্রিপশন ও ব্যবহার", Icons.Outlined.CreditCard, onNavigateToSubscription),
            MenuEntry("প্রতিষ্ঠান পরিবর্তন", "অন্য ব্যবসায় যান", Icons.Outlined.SwapHoriz, onChangeOrganization),
            MenuEntry("অফলাইন সিঙ্ক", "জমে থাকা ডেটা পাঠান", Icons.Outlined.Sync, onNavigateToSync),
            MenuEntry("অ্যাপ আপডেট", "ভার্সন ${BuildConfig.VERSION_NAME}", Icons.Outlined.SystemUpdate, onCheckForUpdates)
        )
    )

    // Most shopkeepers never open the ledger pages, so they stay folded until asked for or searched
    var advancedOpen by rememberSaveable { mutableStateOf(false) }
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
            leadingIcon = Icons.Outlined.Search,
            trailing = if (searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "মুছুন", tint = BsColors.InkMuted)
                    }
                }
            } else null
        )

        if (visibleGroups.isEmpty()) {
            EmptyLine("\"$query\" নামে কিছু পাওয়া যায়নি")
        }

        visibleGroups.forEach { (title, entries) ->
            if (title == ADVANCED_GROUP && query.isEmpty()) {
                Spacer(Modifier.height(BsSpacing.md))
                BsCard(contentPadding = PaddingValues(0.dp)) {
                    BsListRow(
                        title = title,
                        subtitle = "লেজার, জার্নাল ও ট্রায়াল ব্যালেন্স",
                        leadingIcon = Icons.Outlined.AccountTree,
                        trailing = {
                            Icon(
                                if (advancedOpen) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                                contentDescription = if (advancedOpen) "বন্ধ করুন" else "খুলুন",
                                tint = BsColors.InkMuted
                            )
                        },
                        onClick = { advancedOpen = !advancedOpen }
                    )
                }
                if (!advancedOpen) return@forEach
            } else Text(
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
        BsIconBadge(icon = icon, size = 48.dp)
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
        icon = { Icon(Icons.Outlined.DeleteForever, contentDescription = null, tint = BsColors.Danger) },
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
                    colors = bsTextFieldColors(),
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
                    colors = bsTextFieldColors(),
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
