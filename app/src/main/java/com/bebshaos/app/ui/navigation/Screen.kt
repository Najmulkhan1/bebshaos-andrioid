package com.bebshaos.app.ui.navigation

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Login : Screen("login")
    data object OrganizationSelect : Screen("organization_select")
    data object Home : Screen("home")
    data object Categories : Screen("categories")
    data object Products : Screen("products?barcode={barcode}") {
        fun createRoute(barcode: String? = null) =
            if (!barcode.isNullOrBlank()) "products?barcode=${java.net.URLEncoder.encode(barcode, "UTF-8")}" else "products"
    }
    data object Inventory : Screen("inventory")
    data object Customers : Screen("customers")
    data object CustomerKhata : Screen("customer_khata/{customerId}/{customerName}") {
        fun createRoute(customerId: String, customerName: String) =
            "customer_khata/$customerId/${java.net.URLEncoder.encode(customerName, "UTF-8")}"
    }
    data object Suppliers : Screen("suppliers")
    data object Purchases : Screen("purchases")
    data object Expenses : Screen("expenses")
    data object Loans : Screen("loans")
    data object HisaberKhata : Screen("hisaber_khata")
    data object Sales : Screen("sales")
    data object Journal : Screen("journal")
    data object Subscription : Screen("subscription")
    data object Team : Screen("team")
    data object Reports : Screen("reports")
    data object TrialBalance : Screen("trial_balance")
    data object Pos : Screen("pos")
    data object Receipt : Screen("receipt?saleId={saleId}") {
        fun createRoute(saleId: String? = null) = if (saleId != null) "receipt?saleId=$saleId" else "receipt"
    }
    data object Branches : Screen("branches")
    data object Sync : Screen("sync")
    data object Notifications : Screen("notifications")

    // Website parity screens
    data object SaleDetail : Screen("sale_detail/{saleId}") {
        fun createRoute(saleId: String) = "sale_detail/$saleId"
    }
    data object PurchaseDetail : Screen("purchase_detail/{purchaseId}") {
        fun createRoute(purchaseId: String) = "purchase_detail/$purchaseId"
    }
    data object SupplierDetail : Screen("supplier_detail/{supplierId}") {
        fun createRoute(supplierId: String) = "supplier_detail/$supplierId"
    }
    data object SupplierArchive : Screen("supplier_archive")
    data object CustomerDetail : Screen("customer_detail/{customerId}/{customerName}") {
        fun createRoute(customerId: String, customerName: String) =
            "customer_detail/$customerId/${java.net.URLEncoder.encode(customerName, "UTF-8")}"
    }
    data object ProductArchive : Screen("product_archive")
    data object StockOperations : Screen("stock_operations")
    data object Expiry : Screen("inventory_expiry")
    data object MetalRates : Screen("metal_rates")
    data object Restaurant : Screen("restaurant")
    data object Kitchen : Screen("kitchen")
    data object Serials : Screen("serials")
    data object Fuel : Screen("fuel")
    /** Without [fromProductId] a new design; with it, more sizes and colors of that product's design. */
    data object Variants : Screen("variants?from={from}") {
        fun createRoute(fromProductId: String?) = if (fromProductId != null) "variants?from=$fromProductId" else "variants"
    }
    data object ExpenseCategories : Screen("expense_categories")
    data object LedgerStatement : Screen("ledger_statement")
    data object ChartOfAccounts : Screen("chart_of_accounts")
    data object Capital : Screen("capital")
    data object FinancialReports : Screen("financial_reports")
    data object OrganizationSettings : Screen("organization_settings")
    data object BarcodeLabels : Screen("barcode_labels")
}
