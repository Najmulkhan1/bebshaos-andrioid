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
}
