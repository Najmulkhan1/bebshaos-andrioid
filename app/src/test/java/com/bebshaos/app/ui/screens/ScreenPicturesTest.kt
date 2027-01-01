package com.bebshaos.app.ui.screens

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.dto.ReportSalesDataDto
import com.bebshaos.app.data.remote.dto.ReportSalesDetailItemDto
import com.bebshaos.app.data.remote.dto.ReportSalesSummaryInnerDto
import com.bebshaos.app.domain.model.*
import com.bebshaos.app.ui.customer.CustomerListScreen
import com.bebshaos.app.ui.customer.CustomerUiState
import com.bebshaos.app.ui.customer.CustomerViewModel
import com.bebshaos.app.ui.expense.ExpenseListScreen
import com.bebshaos.app.ui.expense.ExpenseUiState
import com.bebshaos.app.ui.expense.ExpenseViewModel
import com.bebshaos.app.ui.home.*
import com.bebshaos.app.ui.inventory.InventoryScreen
import com.bebshaos.app.ui.inventory.InventoryUiState
import com.bebshaos.app.ui.inventory.InventoryViewModel
import com.bebshaos.app.ui.khata.HisaberKhataScreen
import com.bebshaos.app.ui.loans.LoansScreen
import com.bebshaos.app.ui.login.LoginScreen
import com.bebshaos.app.ui.login.LoginUiState
import com.bebshaos.app.ui.login.LoginViewModel
import com.bebshaos.app.ui.notification.NotificationScreen
import com.bebshaos.app.ui.notification.NotificationUiState
import com.bebshaos.app.ui.notification.NotificationViewModel
import com.bebshaos.app.ui.pos.PosScreen
import com.bebshaos.app.ui.pos.PosUiState
import com.bebshaos.app.ui.pos.PosViewModel
import com.bebshaos.app.ui.product.ProductListScreen
import com.bebshaos.app.ui.product.ProductUiState
import com.bebshaos.app.ui.product.ProductViewModel
import com.bebshaos.app.ui.report.*
import com.bebshaos.app.ui.sales.SalesListScreen
import com.bebshaos.app.ui.sales.SalesUiState
import com.bebshaos.app.ui.sales.SalesViewModel
import com.bebshaos.app.ui.shoptype.*
import io.mockk.every
import io.mockk.mockk
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Draws the main screens with sample data: catches layout crashes, and leaves pictures in build/screens. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenPicturesTest {
    private fun bd(v: String) = BigDecimal(v)
    private fun product(id: String, name: String, category: String, price: Double, minStock: Int = 5) =
        Product(id, "o", category, category, name, "SKU-$id", null, null, "pcs", price * .8, price, 0.0, minStock, "ACTIVE")

    private val products = listOf(
        product("1", "মিনিকেট চাল ২৫ কেজি", "চাল-ডাল", 1950.0), product("2", "সয়াবিন তেল ৫ লিটার", "তেল", 885.0),
        product("3", "মসুর ডাল ১ কেজি", "চাল-ডাল", 135.0), product("4", "Lux সাবান", "প্রসাধনী", 60.0), product("5", "চিনি ১ কেজি", "মুদি", 130.0)
    )
    private val stock = mapOf("1" to 42.0, "2" to 4.0, "3" to 0.0, "4" to 120.0, "5" to 18.0)
    private val customer = Customer("c1", "o", null, "C-1", "রহিম উদ্দিন", null, "01700000000", null, null, "মিরপুর", 0.0, 5000.0, null, "ACTIVE")
    private val branch = Branch("b", "o", "প্রধান শাখা", null, true)
    private val sales = listOf("রহিম উদ্দিন" to "3250", null to "885", "করিম স্টোর" to "12400").mapIndexed { i, (name, total) ->
        SaleRecord("s$i", "o", "b", "প্রধান শাখা", name?.let { "c$i" }, name, null, "SALE-00010$i", null, "COMPLETED", "2026-12-24T08:3$i:00.000Z",
            bd(total), BigDecimal.ZERO, BigDecimal.ZERO, bd(total), if (i == 2) bd("10000") else bd(total), if (i == 2) bd("2400") else BigDecimal.ZERO, null,
            listOf(SaleRecordItem("1", products[i].name, null, 2.0, bd("100"), bd("200"), "pcs")))
    }

    private fun home(tab: HomeTab, type: String = BusinessTypes.RETAIL) = mockk<HomeViewModel>(relaxed = true) {
        every { uiState } returns MutableStateFlow(
            HomeUiState(
                user = UserProfile(id = "u", name = "নাজমুল", email = "a@example.test", status = "ACTIVE"),
                activeOrganization = Organization("o", "মায়ের দোয়া স্টোর", "m", "ACTIVE", "OWNER", type), currentTab = tab,
                todaySales = "৳ 48,650", salesTrend = "+12%", todayExpense = "৳ 1,200", totalProfit = "৳ 7,430", outstandingDues = "৳ 1,26,500",
                recentSales = sales.map { RecentSaleItem(it.customerName ?: "", "2 পণ্য", "৳ ${it.totalAmount}", "02:30 PM", it.customerName == null) }
            )
        )
    }

    @Test fun home() = drawScreen("home", 3000) { HomeScreen(home(HomeTab.HOME), onChangeOrganization = {}, onNavigateToPos = {}, onNavigateToProducts = {}, onNavigateToCategories = {}, onNavigateToCustomers = {}, onNavigateToSales = {}, onNavigateToSync = {}, onLogoutSuccess = {}) }
    @Test fun menu() = drawScreen("menu") { HomeScreen(home(HomeTab.MORE, BusinessTypes.RESTAURANT), onChangeOrganization = {}, onNavigateToPos = {}, onNavigateToProducts = {}, onNavigateToCategories = {}, onNavigateToCustomers = {}, onNavigateToSales = {}, onNavigateToSync = {}, onLogoutSuccess = {}) }

    @Test fun report() {
        val end = LocalDate.of(2026, 12, 24)
        val vm = mockk<ReportViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(
                ReportUiState(
                    start = end.minusDays(6), end = end, branches = listOf(branch, branch.copy(id = "b2", name = "উত্তরা")),
                    days = listOf(8200.0, 12400.0, 0.0, 9800.0, 15300.0, 11000.0, 6400.0).mapIndexed { i, v -> DaySales(end.minusDays(6L - i), v) },
                    profit = ProfitLossReport(bd("63100"), bd("54300"), bd("48900"), bd("14200"), bd("22.5"), bd("8800"), emptyList(), emptyList()),
                    sales = ReportSalesDataDto(
                        ReportSalesSummaryInnerDto(63100.0, 60700.0, 2400.0, 0.0, 350.0, 63100.0, 41),
                        entries = listOf(ReportSalesDetailItemDto("1", "", "SALE-000102", "POS", "করিম স্টোর", "মিনিকেট চাল (6 pcs)", 12400.0, 10000.0, 2400.0), ReportSalesDetailItemDto("2", "", "SALE-000101", "POS", null, "সয়াবিন তেল (1 pcs)", 885.0, 885.0, 0.0))
                    )
                )
            )
        }
        drawScreen("report", 3000) { DashboardReportScreen(vm, {}) }
    }

    private fun pos(cart: PosCart) = mockk<PosViewModel>(relaxed = true) {
        every { uiState } returns MutableStateFlow(PosUiState(cart = cart, branches = listOf(branch), selectedBranch = branch, stockMap = stock))
        every { availableProducts } returns MutableStateFlow(products)
        every { availableCustomers } returns MutableStateFlow(listOf(customer))
        every { productSearchQuery } returns MutableStateFlow("")
    }
    @Test fun pos() = drawScreen("pos") { PosScreen(pos(PosCart(listOf(CartItem(products[0], 2, bd("1950"))))), {}, {}) }

    @Test fun products() {
        val vm = mockk<ProductViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(ProductUiState(stockByProductId = stock)); every { products } returns MutableStateFlow(this@ScreenPicturesTest.products)
        }
        drawScreen("products") { ProductListScreen(vm, {}) }
    }

    @Test fun customers() {
        val vm = mockk<CustomerViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(CustomerUiState()); every { customers } returns MutableStateFlow(listOf(customer, customer.copy(id = "c2", name = "করিম স্টোর"))) }
        drawScreen("customers") { CustomerListScreen(vm, {}) }
    }

    @Test fun salesList() {
        val vm = mockk<SalesViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(SalesUiState(sales = sales)) }
        drawScreen("sales") { SalesListScreen(vm, {}, {}) }
    }

    @Test fun inventory() {
        val vm = mockk<InventoryViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(InventoryUiState(allProducts = products, totalProductCount = 5, inStockCount = 3, lowStockCount = 1, outOfStockCount = 1, totalStockQuantity = 184.0)) }
        drawScreen("inventory") { InventoryScreen(vm, {}) }
    }

    @Test fun expenses() {
        val vm = mockk<ExpenseViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(ExpenseUiState(expenses = listOf(ExpenseRecord("e", "EXP-0001", "দোকান ভাড়া", bd("12000"), "CASH", "COMPLETED", null, "ডিসেম্বর", "2026-12-24T08:00:00.000Z"))))
        }
        drawScreen("expenses") { ExpenseListScreen(vm, {}) }
    }

    @Test fun notifications() {
        val vm = mockk<NotificationViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(NotificationUiState(listOf(NotificationItem("1", title = "স্টক কম", message = "সয়াবিন তেল ৫ লিটার: আর ৪ টি আছে"), NotificationItem("2", title = "নতুন বিক্রি", message = "করিম স্টোর ৳12,400", isRead = true)), 1))
        }
        drawScreen("notifications") { NotificationScreen(vm, {}) }
    }

    @Test fun login() {
        val vm = mockk<LoginViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(LoginUiState()) }
        drawScreen("login") { LoginScreen(vm, {}) }
    }

    @Test fun shopMenus() {
        listOf(BusinessTypes.ELECTRONICS, BusinessTypes.CLOTHING, BusinessTypes.FUEL_STATION).forEach { type ->
            drawScreen("menu_$type") { HomeScreen(home(HomeTab.MORE, type), onChangeOrganization = {}, onNavigateToPos = {}, onNavigateToProducts = {}, onNavigateToCategories = {}, onNavigateToCustomers = {}, onNavigateToSales = {}, onNavigateToSync = {}, onLogoutSuccess = {}) }
        }
    }

    private val phone = product("9", "Redmi 13C 6/128", "মোবাইল", 15500.0).copy(trackSerial = true, warrantyMonths = 12)

    @Test fun receiptWithImei() {
        val item = SaleRecordItem("9", phone.name, null, 2.0, bd("15500"), bd("31000"), "pcs", serials = listOf("356938035643809", "356938035643817"), warrantyMonths = 12)
        val vm = mockk<com.bebshaos.app.ui.receipt.ReceiptViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(com.bebshaos.app.ui.receipt.ReceiptUiState(sale = sales[0].copy(items = listOf(item)), organizationName = "মায়ের দোয়া স্টোর"))
        }
        drawScreen("receipt_imei") { com.bebshaos.app.ui.receipt.ReceiptScreen(vm, {}, {}) }
    }

    @Test fun serials() {
        val buyer = SerialSale("s", "SALE-000102", SerialCustomer("রহিম উদ্দিন", "01700000000"))
        val rows = listOf(
            SerialRecord("1", "356938035643809", "SOLD", SerialProduct("9", phone.name), "2026-12-24T08:00:00.000Z", "2999-12-24T00:00:00.000Z", buyer),
            SerialRecord("2", "356938035643817", "SOLD", SerialProduct("9", phone.name), "2025-01-02T08:00:00.000Z", "2026-01-02T00:00:00.000Z", buyer.copy(customer = null)),
            SerialRecord("3", "356938035643825", "IN_STOCK", SerialProduct("9", phone.name))
        )
        val vm = mockk<SerialsViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(SerialsUiState(rows = rows, isLoading = false)) }
        drawScreen("serials") { SerialsScreen(vm) {} }
    }

    @Test fun cartRowWithImei() = drawScreen("cart_imei", 1000) {
        com.bebshaos.app.ui.pos.CartItemWebRow(CartItem(phone, 2, bd("15500"), serials = listOf("356938035643809")), 5, {}, {}, {}, {})
    }

    @Config(sdk = [34], qualifiers = "w360dp-h1300dp-xxhdpi")
    @Test fun variants() {
        val vm = mockk<VariantsViewModel>(relaxed = true) {
            every { uiState } returns MutableStateFlow(VariantsUiState(name = "পাঞ্জাবি ডিজাইন ২৩", cost = "850", price = "1250", sizes = "M, L", colors = "সাদা", edits = mapOf("L|সাদা" to VariantEdit(off = true))))
        }
        drawScreen("variants", 3900) { VariantsScreen(vm) {} }
    }

    @Test fun fuel() {
        val octane = FuelProduct("oct", "অকটেন", "125", "5000")
        val nozzles = listOf(FuelNozzle("n1", "t1", "নজল ১", "1000.5"), FuelNozzle("n2", "t1", "নজল ২", "200"))
        fun reading(n: FuelNozzle, closing: String?) = FuelReading(n.id, n.id, n.name, "oct", "অকটেন", "125", n.meter, closing)
        val open = FuelShift("s1", "OPEN", "করিম", "2026-12-24T04:00:00.000Z", readings = nozzles.map { reading(it, null) }, billed = mapOf("oct" to "10"))
        val past = FuelShift("s0", "CLOSED", "করিম", "2026-12-23T04:00:00.000Z", null, "6250", "6200", null, listOf(reading(nozzles[0], "1050.5")), FuelShiftSale("x", "SALE-000099"))
        val station = FuelStation(listOf(FuelTank("t1", "ট্যাংক ১", "10000", "oct", octane, nozzles)), open)
        val base = FuelUiState(branches = listOf(branch), branch = branch, station = station, shifts = listOf(past), customers = listOf(customer), isLoading = false,
            dips = listOf(FuelDip("d", "অকটেন", "4980", "5000", "2026-12-23T14:00:00.000Z")),
            close = CloseForm(closing = mapOf("n1" to "1050.5", "n2" to "190"), cash = "5000"))
        fun draw(name: String, state: FuelUiState) {
            val vm = mockk<FuelViewModel>(relaxed = true) { every { uiState } returns MutableStateFlow(state) }
            drawScreen(name, 5200) { FuelScreen(vm) {} }
        }
        draw("fuel_shift", base)
        draw("fuel_idle", base.copy(station = station.copy(shift = null)))
    }

    @Test fun loans() = drawScreen("loans") { LoansScreen(mockk(relaxed = true), mockk<SecureStorage>(relaxed = true), {}) }
    @Test fun khata() = drawScreen("khata") { HisaberKhataScreen(mockk(relaxed = true), mockk(relaxed = true), mockk<SecureStorage>(relaxed = true), {}) }
}
