package com.bebshaos.app.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.bebshaos.app.BuildConfig
import com.bebshaos.app.di.AppContainer
import com.bebshaos.app.domain.model.AppUpdateInfo
import com.bebshaos.app.ui.components.FullScreenLoading
import com.bebshaos.app.ui.home.HomeScreen
import com.bebshaos.app.ui.home.HomeViewModel
import com.bebshaos.app.ui.login.LoginScreen
import com.bebshaos.app.ui.login.LoginViewModel
import com.bebshaos.app.ui.organization.OrganizationSelectScreen
import com.bebshaos.app.ui.organization.OrganizationSelectViewModel
import com.bebshaos.app.ui.update.AppUpdateDialog
import kotlinx.coroutines.launch

@Composable
fun BebshaAppNavigation(
    appContainer: AppContainer,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val sessionState by appContainer.authRepository.sessionState.collectAsStateWithLifecycle()
    val activeOrgState by appContainer.authRepository.activeOrganizationState.collectAsStateWithLifecycle()

    var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        val result = appContainer.appUpdateRepository.checkForUpdate()
        val info = result.getOrNull()
        if (info != null && info.isUpdateAvailable) {
            updateInfo = info
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = Modifier.fillMaxSize()
        ) {
        composable(Screen.Splash.route) {
            FullScreenLoading()
            LaunchedEffect(Unit) {
                val restoreResult = appContainer.authRepository.restoreSession()
                val restored = restoreResult.getOrNull()
                if (restored != null) {
                    if (appContainer.authRepository.activeOrganizationState.value != null) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.OrganizationSelect.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                } else {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            }
        }

        composable(Screen.Login.route) {
            val loginViewModel: LoginViewModel = viewModel(
                factory = LoginViewModel.Factory(appContainer.authRepository)
            )
            LoginScreen(
                viewModel = loginViewModel,
                onLoginSuccess = {
                    if (appContainer.authRepository.activeOrganizationState.value != null) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(Screen.OrganizationSelect.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(Screen.OrganizationSelect.route) {
            val orgViewModel: OrganizationSelectViewModel = viewModel(
                factory = OrganizationSelectViewModel.Factory(appContainer.authRepository)
            )
            OrganizationSelectScreen(
                viewModel = orgViewModel,
                onOrganizationSelected = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.OrganizationSelect.route) { inclusive = true }
                    }
                },
                onLoggedOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.OrganizationSelect.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            val homeViewModel: HomeViewModel = viewModel(
                factory = HomeViewModel.Factory(
                    authRepository = appContainer.authRepository,
                    salesRepository = appContainer.salesRepository,
                    financeRepository = appContainer.financeRepository,
                    operationsRepository = appContainer.operationsRepository
                )
            )
            HomeScreen(
                viewModel = homeViewModel,
                onChangeOrganization = {
                    navController.navigate(Screen.OrganizationSelect.route)
                },
                onNavigateToPos = {
                    navController.navigate(Screen.Pos.route)
                },
                onNavigateToCategories = {
                    navController.navigate(Screen.Categories.route)
                },
                onNavigateToProducts = {
                    navController.navigate(Screen.Products.createRoute())
                },
                onNavigateToCustomers = {
                    navController.navigate(Screen.Customers.route)
                },
                onNavigateToSuppliers = {
                    navController.navigate(Screen.Suppliers.route)
                },
                onNavigateToPurchases = {
                    navController.navigate(Screen.Purchases.route)
                },
                onNavigateToExpenses = {
                    navController.navigate(Screen.Expenses.route)
                },
                onNavigateToLoans = {
                    navController.navigate(Screen.Loans.route)
                },
                onNavigateToHisaberKhata = {
                    navController.navigate(Screen.HisaberKhata.route)
                },
                onNavigateToReports = {
                    navController.navigate(Screen.Reports.route)
                },
                onNavigateToTrialBalance = {
                    navController.navigate(Screen.TrialBalance.route)
                },
                onNavigateToSales = {
                    navController.navigate(Screen.Sales.route)
                },
                onNavigateToInventory = {
                    navController.navigate(Screen.Inventory.route)
                },
                onNavigateToJournal = {
                    navController.navigate(Screen.Journal.route)
                },
                onNavigateToSubscription = {
                    navController.navigate(Screen.Subscription.route)
                },
                onNavigateToTeam = {
                    navController.navigate(Screen.Team.route)
                },
                onNavigateToBranches = {
                    navController.navigate(Screen.Branches.route)
                },
                onNavigateToSync = {
                    navController.navigate(Screen.Sync.route)
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                onNavigateToRoute = { route -> navController.navigate(route) },
                onCheckForUpdates = {
                    coroutineScope.launch {
                        Toast.makeText(context, "আপডেট চেক করা হচ্ছে...", Toast.LENGTH_SHORT).show()
                        val result = appContainer.appUpdateRepository.checkForUpdate()
                        result.onSuccess { info ->
                            if (info != null && info.isUpdateAvailable) {
                                updateInfo = info
                            } else {
                                Toast.makeText(
                                    context,
                                    "আপনি সর্বশেষ ভার্সন ব্যবহার করছেন (v${BuildConfig.VERSION_NAME})",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }.onFailure {
                            Toast.makeText(
                                context,
                                "আপডেট তথ্য পাওয়া যায়নি। ইন্টারনেট সংযোগ চেক করুন।",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                },
                onLogoutSuccess = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Pos.route) {
            val posViewModel: com.bebshaos.app.ui.pos.PosViewModel = viewModel(
                factory = com.bebshaos.app.ui.pos.PosViewModel.Factory(
                    masterDataRepository = appContainer.masterDataRepository,
                    salesRepository = appContainer.salesRepository,
                    secureStorage = appContainer.secureStorage,
                    metalRateRepository = appContainer.metalRateRepository
                )
            )
            com.bebshaos.app.ui.pos.PosScreen(
                viewModel = posViewModel,
                onNavigateBack = { navController.popBackStack() },
                onSaleCompleted = { sale ->
                    navController.navigate(Screen.Receipt.createRoute(sale.id))
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToInventory = {
                    navController.navigate(Screen.Inventory.route)
                },
                onNavigateToReports = {
                    navController.navigate(Screen.Reports.route)
                },
                onNavigateToMore = {
                    navController.navigate(Screen.Home.route)
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                }
            )
        }

        composable(
            route = Screen.Receipt.route,
            arguments = listOf(
                androidx.navigation.navArgument("saleId") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val passedSaleId = backStackEntry.arguments?.getString("saleId")
            val posViewModel: com.bebshaos.app.ui.pos.PosViewModel = viewModel(
                factory = com.bebshaos.app.ui.pos.PosViewModel.Factory(
                    masterDataRepository = appContainer.masterDataRepository,
                    salesRepository = appContainer.salesRepository,
                    secureStorage = appContainer.secureStorage,
                    metalRateRepository = appContainer.metalRateRepository
                )
            )
            val completedSale = posViewModel.uiState.value.completedSale
            val receiptViewModel: com.bebshaos.app.ui.receipt.ReceiptViewModel = viewModel(
                key = passedSaleId ?: (completedSale?.id ?: "receipt-vm"),
                factory = com.bebshaos.app.ui.receipt.ReceiptViewModel.Factory(
                    initialSale = completedSale,
                    saleId = passedSaleId,
                    salesRepository = appContainer.salesRepository,
                    printerManager = appContainer.bluetoothPrinterManager,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.receipt.ReceiptScreen(
                viewModel = receiptViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNewSale = {
                    navController.navigate(Screen.Pos.route) {
                        popUpTo(Screen.Home.route)
                    }
                }
            )
        }

        composable(Screen.Categories.route) {
            val categoryViewModel: com.bebshaos.app.ui.category.CategoryViewModel = viewModel(
                factory = com.bebshaos.app.ui.category.CategoryViewModel.Factory(
                    masterDataRepository = appContainer.masterDataRepository,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.category.CategoryListScreen(
                viewModel = categoryViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Products.route,
            arguments = listOf(
                androidx.navigation.navArgument("barcode") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            // Ignore an unfilled "{barcode}" placeholder from a raw route string.
            val passedBarcode = backStackEntry.arguments?.getString("barcode")?.takeUnless { it.startsWith("{") }
            val productViewModel: com.bebshaos.app.ui.product.ProductViewModel = viewModel(
                factory = com.bebshaos.app.ui.product.ProductViewModel.Factory(
                    masterDataRepository = appContainer.masterDataRepository,
                    secureStorage = appContainer.secureStorage,
                    metalRateRepository = appContainer.metalRateRepository
                )
            )
            androidx.compose.runtime.LaunchedEffect(passedBarcode) {
                if (!passedBarcode.isNullOrBlank()) {
                    productViewModel.showAddProductDialog(initialBarcode = passedBarcode)
                }
            }
            com.bebshaos.app.ui.product.ProductListScreen(
                viewModel = productViewModel,
                onOpenVariants = { productId ->
                    productViewModel.dismissAddProductDialog()
                    navController.navigate(Screen.Variants.createRoute(productId))
                },
                onNavigateBack = { navController.popBackStack() },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToPos = {
                    navController.navigate(Screen.Pos.route)
                },
                onNavigateToInventory = {
                    navController.navigate(Screen.Inventory.route)
                },
                onNavigateToReports = {
                    navController.navigate(Screen.Reports.route)
                },
                onNavigateToMore = {
                    navController.navigate(Screen.Home.route)
                }
            )
        }

        composable(Screen.Customers.route) {
            val customerViewModel: com.bebshaos.app.ui.customer.CustomerViewModel = viewModel(
                factory = com.bebshaos.app.ui.customer.CustomerViewModel.Factory(
                    masterDataRepository = appContainer.masterDataRepository,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.customer.CustomerListScreen(
                viewModel = customerViewModel,
                onNavigateBack = { navController.popBackStack() },
                onCustomerClick = { customer ->
                    navController.navigate(Screen.CustomerKhata.createRoute(customer.id, customer.name))
                }
            )
        }

        composable(
            route = Screen.CustomerKhata.route,
            arguments = listOf(
                androidx.navigation.navArgument("customerId") { type = androidx.navigation.NavType.StringType },
                androidx.navigation.navArgument("customerName") { type = androidx.navigation.NavType.StringType }
            )
        ) { backStackEntry ->
            val customerId = backStackEntry.arguments?.getString("customerId") ?: ""
            val customerName = java.net.URLDecoder.decode(backStackEntry.arguments?.getString("customerName") ?: "", "UTF-8")
            val khataViewModel: com.bebshaos.app.ui.khata.KhataViewModel = viewModel(
                factory = com.bebshaos.app.ui.khata.KhataViewModel.Factory(
                    customerId = customerId,
                    customerName = customerName,
                    financeRepository = appContainer.financeRepository,
                    salesRepository = appContainer.salesRepository,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.khata.CustomerKhataScreen(
                viewModel = khataViewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenDetails = { navController.navigate(Screen.CustomerDetail.createRoute(customerId, customerName)) }
            )
        }

        composable(Screen.Suppliers.route) {
            val supplierViewModel: com.bebshaos.app.ui.supplier.SupplierViewModel = viewModel(
                factory = com.bebshaos.app.ui.supplier.SupplierViewModel.Factory(
                    financeRepository = appContainer.financeRepository,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.supplier.SupplierListScreen(
                viewModel = supplierViewModel,
                onNavigateBack = { navController.popBackStack() },
                onSupplierClick = { id -> navController.navigate(Screen.SupplierDetail.createRoute(id)) },
                onOpenArchived = { navController.navigate(Screen.SupplierArchive.route) }
            )
        }

        composable(Screen.Purchases.route) {
            val purchaseViewModel: com.bebshaos.app.ui.purchase.PurchaseViewModel = viewModel(
                factory = com.bebshaos.app.ui.purchase.PurchaseViewModel.Factory(
                    financeRepository = appContainer.financeRepository,
                    masterDataRepository = appContainer.masterDataRepository,
                    salesRepository = appContainer.salesRepository,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.purchase.PurchaseListScreen(
                viewModel = purchaseViewModel,
                onNavigateBack = { navController.popBackStack() },
                onPurchaseClick = { id -> navController.navigate(Screen.PurchaseDetail.createRoute(id)) }
            )
        }

        composable(Screen.Expenses.route) {
            val expenseViewModel: com.bebshaos.app.ui.expense.ExpenseViewModel = viewModel(
                factory = com.bebshaos.app.ui.expense.ExpenseViewModel.Factory(
                    financeRepository = appContainer.financeRepository,
                    salesRepository = appContainer.salesRepository,
                    secureStorage = appContainer.secureStorage,
                    operationsRepository = appContainer.operationsRepository
                )
            )
            com.bebshaos.app.ui.expense.ExpenseListScreen(
                viewModel = expenseViewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenCategories = { navController.navigate(Screen.ExpenseCategories.route) }
            )
        }

        composable(Screen.Reports.route) {
            val reportViewModel: com.bebshaos.app.ui.report.ReportViewModel = viewModel(
                factory = com.bebshaos.app.ui.report.ReportViewModel.Factory(
                    operationsRepository = appContainer.operationsRepository,
                    salesRepository = appContainer.salesRepository,
                    financeApiService = appContainer.financeApiService,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.report.DashboardReportScreen(
                viewModel = reportViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToSales = { navController.navigate(Screen.Sales.route) },
                onNavigateToCustomers = { navController.navigate(Screen.Customers.route) },
                onNavigateToSuppliers = { navController.navigate(Screen.Suppliers.route) },
                onNavigateToExpenses = { navController.navigate(Screen.Expenses.route) },
                onNavigateToFinancialReports = { navController.navigate(Screen.FinancialReports.route) },
                onNavigateToTab = { tab ->
                    when (tab) {
                        com.bebshaos.app.ui.components.AppNavTab.HOME -> {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Home.route) { inclusive = true }
                            }
                        }
                        com.bebshaos.app.ui.components.AppNavTab.SALES -> {
                            navController.navigate(Screen.Pos.route)
                        }
                        com.bebshaos.app.ui.components.AppNavTab.INVENTORY -> {
                            navController.navigate(Screen.Inventory.route)
                        }
                        com.bebshaos.app.ui.components.AppNavTab.REPORTS -> { /* already on reports */ }
                        com.bebshaos.app.ui.components.AppNavTab.MORE -> {
                            navController.navigate(Screen.Home.route)
                        }
                    }
                }
            )
        }

        composable(Screen.TrialBalance.route) {
            val trialBalanceViewModel: com.bebshaos.app.ui.trialbalance.TrialBalanceViewModel = viewModel(
                factory = com.bebshaos.app.ui.trialbalance.TrialBalanceViewModel.Factory(
                    financeRepository = appContainer.financeRepository,
                    salesRepository = appContainer.salesRepository,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.trialbalance.TrialBalanceScreen(
                viewModel = trialBalanceViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Sync.route) {
            val syncViewModel: com.bebshaos.app.ui.sync.SyncViewModel = viewModel(
                factory = com.bebshaos.app.ui.sync.SyncViewModel.Factory(
                    syncRepository = appContainer.syncRepository,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.sync.SyncScreen(
                viewModel = syncViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Sales.route) {
            val salesViewModel: com.bebshaos.app.ui.sales.SalesViewModel = viewModel(
                factory = com.bebshaos.app.ui.sales.SalesViewModel.Factory(
                    salesRepository = appContainer.salesRepository,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.sales.SalesListScreen(
                viewModel = salesViewModel,
                onNavigateBack = { navController.popBackStack() },
                onSaleClick = { sale ->
                    navController.navigate(Screen.SaleDetail.createRoute(sale.id))
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToPos = {
                    navController.navigate(Screen.Pos.route)
                },
                onNavigateToInventory = {
                    navController.navigate(Screen.Inventory.route)
                },
                onNavigateToReports = {
                    navController.navigate(Screen.Reports.route)
                },
                onNavigateToMore = {
                    navController.navigate(Screen.Home.route)
                }
            )
        }

        composable(Screen.Inventory.route) {
            val inventoryViewModel: com.bebshaos.app.ui.inventory.InventoryViewModel = viewModel(
                factory = com.bebshaos.app.ui.inventory.InventoryViewModel.Factory(
                    masterDataRepository = appContainer.masterDataRepository,
                    salesRepository = appContainer.salesRepository,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.inventory.InventoryScreen(
                viewModel = inventoryViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                onNavigateToPos = {
                    navController.navigate(Screen.Pos.route)
                },
                onNavigateToReports = {
                    navController.navigate(Screen.Reports.route)
                },
                onNavigateToMore = {
                    navController.navigate(Screen.Home.route)
                },
                onNavigateToAddProduct = { barcode ->
                    navController.navigate(Screen.Products.createRoute(barcode))
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                }
            )
        }

        composable(Screen.Journal.route) {
            val journalViewModel: com.bebshaos.app.ui.journal.JournalViewModel = viewModel(
                factory = com.bebshaos.app.ui.journal.JournalViewModel.Factory(
                    financeRepository = appContainer.financeRepository,
                    secureStorage = appContainer.secureStorage,
                    operationsRepository = appContainer.operationsRepository
                )
            )
            com.bebshaos.app.ui.journal.JournalScreen(
                viewModel = journalViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Subscription.route) {
            val subViewModel: com.bebshaos.app.ui.subscription.SubscriptionViewModel = viewModel(
                factory = com.bebshaos.app.ui.subscription.SubscriptionViewModel.Factory(
                    operationsRepository = appContainer.operationsRepository,
                    secureStorage = appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.subscription.SubscriptionScreen(
                viewModel = subViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Team.route) {
            val teamViewModel: com.bebshaos.app.ui.team.TeamViewModel = viewModel(
                factory = com.bebshaos.app.ui.team.TeamViewModel.Factory(
                    financeRepository = appContainer.financeRepository,
                    secureStorage = appContainer.secureStorage,
                    operationsRepository = appContainer.operationsRepository
                )
            )
            com.bebshaos.app.ui.team.TeamScreen(
                viewModel = teamViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Branches.route) {
            val branchViewModel: com.bebshaos.app.ui.branch.BranchViewModel = viewModel(
                factory = com.bebshaos.app.ui.branch.BranchViewModel.Factory(
                    salesRepository = appContainer.salesRepository,
                    secureStorage = appContainer.secureStorage,
                    operationsRepository = appContainer.operationsRepository
                )
            )
            com.bebshaos.app.ui.branch.BranchListScreen(
                viewModel = branchViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Notifications.route) {
            val notificationViewModel: com.bebshaos.app.ui.notification.NotificationViewModel = viewModel(
                factory = com.bebshaos.app.ui.notification.NotificationViewModel.provideFactory(
                    repository = appContainer.notificationRepository
                )
            )
            com.bebshaos.app.ui.notification.NotificationScreen(
                viewModel = notificationViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Loans.route) {
            com.bebshaos.app.ui.loans.LoansScreen(
                financeApiService = appContainer.financeApiService,
                secureStorage = appContainer.secureStorage,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.HisaberKhata.route) {
            com.bebshaos.app.ui.khata.HisaberKhataScreen(
                financeApiService = appContainer.financeApiService,
                masterDataApiService = appContainer.masterDataApiService,
                secureStorage = appContainer.secureStorage,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ─── Website parity screens ──────────────────────────────────────────
        composable(
            route = Screen.SaleDetail.route,
            arguments = listOf(androidx.navigation.navArgument("saleId") { type = androidx.navigation.NavType.StringType })
        ) { entry ->
            val saleId = entry.arguments?.getString("saleId").orEmpty()
            val vm: com.bebshaos.app.ui.sales.SaleDetailViewModel = viewModel(
                factory = com.bebshaos.app.ui.sales.SaleDetailViewModel.Factory(saleId, appContainer.operationsRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.sales.SaleDetailScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() },
                onOpenReceipt = { id -> navController.navigate(Screen.Receipt.createRoute(id)) }
            )
        }

        composable(
            route = Screen.PurchaseDetail.route,
            arguments = listOf(androidx.navigation.navArgument("purchaseId") { type = androidx.navigation.NavType.StringType })
        ) { entry ->
            val purchaseId = entry.arguments?.getString("purchaseId").orEmpty()
            val vm: com.bebshaos.app.ui.purchase.PurchaseDetailViewModel = viewModel(
                factory = com.bebshaos.app.ui.purchase.PurchaseDetailViewModel.Factory(purchaseId, appContainer.operationsRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.purchase.PurchaseDetailScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(
            route = Screen.SupplierDetail.route,
            arguments = listOf(androidx.navigation.navArgument("supplierId") { type = androidx.navigation.NavType.StringType })
        ) { entry ->
            val supplierId = entry.arguments?.getString("supplierId").orEmpty()
            val vm: com.bebshaos.app.ui.supplier.SupplierDetailViewModel = viewModel(
                factory = com.bebshaos.app.ui.supplier.SupplierDetailViewModel.Factory(supplierId, appContainer.operationsRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.supplier.SupplierDetailScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() },
                onOpenPurchase = { id -> navController.navigate(Screen.PurchaseDetail.createRoute(id)) }
            )
        }

        composable(Screen.SupplierArchive.route) {
            val vm: com.bebshaos.app.ui.supplier.SupplierArchiveViewModel = viewModel(
                factory = com.bebshaos.app.ui.supplier.SupplierArchiveViewModel.Factory(appContainer.operationsRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.supplier.SupplierArchiveScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() },
                onOpenSupplier = { id -> navController.navigate(Screen.SupplierDetail.createRoute(id)) }
            )
        }

        composable(
            route = Screen.CustomerDetail.route,
            arguments = listOf(
                androidx.navigation.navArgument("customerId") { type = androidx.navigation.NavType.StringType },
                androidx.navigation.navArgument("customerName") { type = androidx.navigation.NavType.StringType }
            )
        ) { entry ->
            val customerId = entry.arguments?.getString("customerId").orEmpty()
            val customerName = java.net.URLDecoder.decode(entry.arguments?.getString("customerName").orEmpty(), "UTF-8")
            val vm: com.bebshaos.app.ui.customer.CustomerDetailViewModel = viewModel(
                factory = com.bebshaos.app.ui.customer.CustomerDetailViewModel.Factory(
                    customerId, customerName, appContainer.operationsRepository, appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.customer.CustomerDetailScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() },
                onOpenKhata = { navController.popBackStack() },
                onOpenSale = { id -> navController.navigate(Screen.SaleDetail.createRoute(id)) }
            )
        }

        composable(Screen.ProductArchive.route) {
            val vm: com.bebshaos.app.ui.product.ProductArchiveViewModel = viewModel(
                factory = com.bebshaos.app.ui.product.ProductArchiveViewModel.Factory(appContainer.operationsRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.product.ProductArchiveScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.Expiry.route) {
            val vm: com.bebshaos.app.ui.inventory.ExpiryViewModel = viewModel(
                factory = com.bebshaos.app.ui.inventory.ExpiryViewModel.Factory(appContainer.operationsRepository)
            )
            com.bebshaos.app.ui.inventory.ExpiryScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.MetalRates.route) {
            val vm: com.bebshaos.app.ui.metalrate.MetalRateViewModel = viewModel(
                factory = com.bebshaos.app.ui.metalrate.MetalRateViewModel.Factory(appContainer.metalRateRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.metalrate.MetalRateScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.Restaurant.route) {
            val vm: com.bebshaos.app.ui.restaurant.RestaurantViewModel = viewModel(
                factory = com.bebshaos.app.ui.restaurant.RestaurantViewModel.Factory(
                    appContainer.restaurantRepository, appContainer.masterDataRepository, appContainer.salesRepository, appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.restaurant.RestaurantScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() },
                onOpenKitchen = { navController.navigate(Screen.Kitchen.route) },
                onOpenProducts = { navController.navigate(Screen.Products.createRoute()) },
                onOpenReceipt = { saleId -> navController.navigate(Screen.Receipt.createRoute(saleId)) }
            )
        }

        composable(Screen.Kitchen.route) {
            val vm: com.bebshaos.app.ui.restaurant.KitchenViewModel = viewModel(
                factory = com.bebshaos.app.ui.restaurant.KitchenViewModel.Factory(
                    appContainer.restaurantRepository, appContainer.salesRepository, appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.restaurant.KitchenScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.Serials.route) {
            val vm: com.bebshaos.app.ui.shoptype.SerialsViewModel = viewModel(
                factory = com.bebshaos.app.ui.shoptype.SerialsViewModel.Factory(
                    appContainer.shopTypeRepository, appContainer.masterDataRepository, appContainer.salesRepository, appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.shoptype.SerialsScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.Fuel.route) {
            val vm: com.bebshaos.app.ui.shoptype.FuelViewModel = viewModel(
                factory = com.bebshaos.app.ui.shoptype.FuelViewModel.Factory(
                    appContainer.shopTypeRepository, appContainer.masterDataRepository, appContainer.salesRepository, appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.shoptype.FuelScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(
            route = Screen.Variants.route,
            arguments = listOf(
                androidx.navigation.navArgument("from") {
                    type = androidx.navigation.NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { entry ->
            val vm: com.bebshaos.app.ui.shoptype.VariantsViewModel = viewModel(
                factory = com.bebshaos.app.ui.shoptype.VariantsViewModel.Factory(
                    entry.arguments?.getString("from")?.takeUnless { it.startsWith("{") },
                    appContainer.shopTypeRepository, appContainer.masterDataRepository, appContainer.salesRepository, appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.shoptype.VariantsScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.StockOperations.route) {
            val vm: com.bebshaos.app.ui.inventory.StockOperationsViewModel = viewModel(
                factory = com.bebshaos.app.ui.inventory.StockOperationsViewModel.Factory(
                    appContainer.operationsRepository, appContainer.masterDataRepository, appContainer.salesRepository, appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.inventory.StockOperationsScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.ExpenseCategories.route) {
            val vm: com.bebshaos.app.ui.expense.ExpenseCategoryViewModel = viewModel(
                factory = com.bebshaos.app.ui.expense.ExpenseCategoryViewModel.Factory(appContainer.operationsRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.expense.ExpenseCategoryScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.LedgerStatement.route) {
            val vm: com.bebshaos.app.ui.ledger.LedgerStatementViewModel = viewModel(
                factory = com.bebshaos.app.ui.ledger.LedgerStatementViewModel.Factory(appContainer.operationsRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.ledger.LedgerStatementScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.ChartOfAccounts.route) {
            val vm: com.bebshaos.app.ui.ledger.ChartOfAccountsViewModel = viewModel(
                factory = com.bebshaos.app.ui.ledger.ChartOfAccountsViewModel.Factory(appContainer.operationsRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.ledger.ChartOfAccountsScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.Capital.route) {
            val vm: com.bebshaos.app.ui.capital.CapitalViewModel = viewModel(
                factory = com.bebshaos.app.ui.capital.CapitalViewModel.Factory(
                    appContainer.operationsRepository, appContainer.financeRepository, appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.capital.CapitalScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.FinancialReports.route) {
            val vm: com.bebshaos.app.ui.report.FinancialReportsViewModel = viewModel(
                factory = com.bebshaos.app.ui.report.FinancialReportsViewModel.Factory(appContainer.operationsRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.report.FinancialReportsScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.OrganizationSettings.route) {
            val vm: com.bebshaos.app.ui.organization.OrganizationSettingsViewModel = viewModel(
                factory = com.bebshaos.app.ui.organization.OrganizationSettingsViewModel.Factory(appContainer.operationsRepository, appContainer.secureStorage)
            )
            com.bebshaos.app.ui.organization.OrganizationSettingsScreen(
                viewModel = vm,
                onNavigateBack = { navController.popBackStack() },
                onChangeOrganization = { navController.navigate(Screen.OrganizationSelect.route) }
            )
        }

        composable(Screen.BarcodeLabels.route) {
            val vm: com.bebshaos.app.ui.barcode.BarcodeLabelViewModel = viewModel(
                factory = com.bebshaos.app.ui.barcode.BarcodeLabelViewModel.Factory(
                    appContainer.masterDataRepository, appContainer.bluetoothPrinterManager, appContainer.secureStorage
                )
            )
            com.bebshaos.app.ui.barcode.BarcodeLabelScreen(viewModel = vm, onNavigateBack = { navController.popBackStack() })
        }
    }

        updateInfo?.let { info ->
            AppUpdateDialog(
                updateInfo = info,
                onDismiss = { updateInfo = null }
            )
        }
    }
}


