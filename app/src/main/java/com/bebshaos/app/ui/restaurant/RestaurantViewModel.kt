package com.bebshaos.app.ui.restaurant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.model.FoodBill
import com.bebshaos.app.domain.model.FoodOrder
import com.bebshaos.app.domain.model.FoodOrderLine
import com.bebshaos.app.domain.model.FoodOrderType
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.RestaurantTable
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.RestaurantRepository
import com.bebshaos.app.domain.repository.SalesRepository
import com.bebshaos.app.util.Jewellery
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class DraftLine(val product: Product, val quantity: Int, val note: String = "")

/** The order on screen: a table, or a takeaway/delivery. [order] is null until the first round is sent. */
data class OpenOrder(val type: String, val table: RestaurantTable? = null, val order: FoodOrder? = null) {
    val title: String
        get() = order?.title ?: table?.name ?: if (type == FoodOrderType.DELIVERY) "ডেলিভারি" else "পার্সেল"
}

data class BillForm(
    val discount: String = "",
    val vatPercent: String = "",
    val received: String = "",
    val onCredit: Boolean = false,
    val customer: Customer? = null
)

data class RestaurantUiState(
    val branches: List<Branch> = emptyList(),
    val branch: Branch? = null,
    val tables: List<RestaurantTable> = emptyList(),
    val orders: List<FoodOrder> = emptyList(),
    val menu: List<Product> = emptyList(),
    val stock: Map<String, Double> = emptyMap(),
    val customers: List<Customer> = emptyList(),
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val loadError: String? = null,
    val message: String? = null,
    val current: OpenOrder? = null,
    val draft: List<DraftLine> = emptyList(),
    val customerName: String = "",
    val customerPhone: String = "",
    val address: String = "",
    /** Set while the bill is on screen. */
    val bill: BillForm? = null,
    /** The sale just made; the screen opens its receipt once. */
    val paidSaleId: String? = null
) {
    val draftTotal: BigDecimal
        get() = draft.fold(BigDecimal.ZERO) { sum, l -> sum + BigDecimal.valueOf(l.product.sellingPrice) * BigDecimal(l.quantity) }

    val billAmounts: FoodBill?
        get() {
            val form = bill ?: return null
            val order = current?.order ?: return null
            return FoodBill.of(order.total, amount(form.discount), amount(form.vatPercent))
        }

    val billProblem: String?
        get() {
            val form = bill ?: return null
            val amounts = billAmounts ?: return null
            return when {
                amounts.discount > amounts.subtotal -> "ছাড় বিলের চেয়ে বেশি"
                form.onCredit && form.customer == null && paidNow < amounts.total -> "বাকি রাখতে কাস্টমার নির্বাচন করুন"
                !form.onCredit && form.received.isNotBlank() && amount(form.received) < amounts.total ->
                    "টাকা কম আছে। বাকি রাখতে \"বাকিতে\" চালু করুন।"
                else -> null
            }
        }

    /** Credit: what was handed over. Otherwise the whole bill; the cash typed only works out the change. */
    val paidNow: BigDecimal
        get() {
            val total = billAmounts?.total ?: return BigDecimal.ZERO
            return if (bill?.onCredit == true) amount(bill.received).min(total) else total
        }

    /** Out of stock, counting what is already picked. Cooked food never runs out. */
    fun isSoldOut(product: Product): Boolean =
        product.trackStock && (stock[product.id] ?: 0.0) <= (draft.firstOrNull { it.product.id == product.id }?.quantity ?: 0)

    companion object {
        fun amount(text: String): BigDecimal = (Jewellery.number(text) ?: BigDecimal.ZERO).max(BigDecimal.ZERO)
    }
}

class RestaurantViewModel(
    private val repository: RestaurantRepository,
    private val masterData: MasterDataRepository,
    private val sales: SalesRepository,
    secureStorage: SecureStorage
) : ViewModel() {

    private val orgId = secureStorage.getActiveOrganizationId().orEmpty()
    private val _uiState = MutableStateFlow(RestaurantUiState())
    val uiState: StateFlow<RestaurantUiState> = _uiState.asStateFlow()

    /** Goes up with every change made here, so a refresh that started earlier can't bring old data back. */
    private var changes = 0

    init {
        viewModelScope.launch {
            masterData.observeProducts(orgId).collect { products ->
                // A product still waiting to sync has no server id to order it by
                _uiState.update { s -> s.copy(menu = products.filter { it.status == "ACTIVE" && !it.id.startsWith("prod_client_") }) }
            }
        }
        viewModelScope.launch {
            masterData.observeCustomers(orgId).collect { list ->
                _uiState.update { s -> s.copy(customers = list.filterNot { it.id.startsWith("cust_client_") }) }
            }
        }
        viewModelScope.launch { masterData.refreshProducts(orgId) }
        viewModelScope.launch { masterData.refreshCustomers(orgId) }
        loadBranches()
    }

    private fun loadBranches() {
        viewModelScope.launch {
            sales.getBranches(orgId)
                .onSuccess { list ->
                    val branch = list.firstOrNull { it.isDefault } ?: list.firstOrNull()
                    _uiState.update { it.copy(branches = list, branch = branch, isLoading = branch != null, loadError = if (branch == null) "কোনো শাখা পাওয়া যায়নি" else null) }
                    refresh()
                    loadStock()
                }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, loadError = e.message ?: "শাখা আনা যায়নি") } }
        }
    }

    fun retry() {
        _uiState.update { it.copy(isLoading = true, loadError = null) }
        if (_uiState.value.branch == null) loadBranches() else viewModelScope.launch { refresh() }
    }

    fun selectBranch(branch: Branch) {
        changes++
        _uiState.update { it.copy(branch = branch, tables = emptyList(), orders = emptyList(), isLoading = true) }
        viewModelScope.launch { refresh(); loadStock() }
    }

    private suspend fun loadStock() {
        val branch = _uiState.value.branch ?: return
        masterData.getInventory(orgId, null, branch.id).onSuccess { items ->
            _uiState.update { s -> s.copy(stock = items.filter { it.branchId == branch.id }.associate { it.productId to it.quantity }) }
        }
    }

    /** Called every few seconds while the screen is open, to follow the kitchen and other waiters. */
    suspend fun refresh() {
        val branch = _uiState.value.branch ?: return
        val startedAt = changes
        val (tables, orders) = coroutineScope {
            val t = async { repository.tables(branch.id) }
            val o = async { repository.orders(branch.id) }
            t.await() to o.await()
        }
        if (startedAt != changes) return
        val failure = tables.exceptionOrNull() ?: orders.exceptionOrNull()
        if (failure != null) {
            _uiState.update { it.copy(isLoading = false, loadError = failure.message) }
            return
        }
        val freshOrders = orders.getOrThrow()
        _uiState.update { s ->
            s.copy(
                tables = tables.getOrThrow(),
                orders = freshOrders,
                isLoading = false,
                loadError = null,
                current = s.current?.let { open -> open.copy(order = freshOrders.firstOrNull { it.id == open.order?.id } ?: open.order) }
            )
        }
    }

    // ── Tables ──

    /** Adds [count] tables named T1, T2… skipping names already taken. */
    fun addTables(count: Int, seats: Int) {
        val state = _uiState.value
        val branch = state.branch ?: return
        if (count <= 0) return
        val taken = state.tables.map { it.name }.toSet()
        val names = generateSequence(1) { it + 1 }.map { "T$it" }.filterNot { it in taken }.take(count.coerceAtMost(50)).toList()
        work {
            var failure: Throwable? = null
            for (name in names) {
                failure = repository.createTable(branch.id, name, seats).exceptionOrNull()
                if (failure != null) break
            }
            failure?.let { fail(it) }
            changes++
            refresh()
        }
    }

    fun deleteTable(id: String) = work {
        repository.deleteTable(id).onFailure(::fail)
        changes++
        refresh()
    }

    // ── Order ──

    fun openTable(table: RestaurantTable) = open(OpenOrder(FoodOrderType.DINE_IN, table, table.order))
    fun openOrder(order: FoodOrder) = open(OpenOrder(order.type, null, order))
    fun startOrder(type: String) = open(OpenOrder(type))

    private fun open(target: OpenOrder) = _uiState.update {
        it.copy(current = target, draft = emptyList(), customerName = "", customerPhone = "", address = "", bill = null)
    }

    fun closeOrder() = _uiState.update { it.copy(current = null, draft = emptyList(), bill = null) }

    fun onCustomerName(value: String) = _uiState.update { it.copy(customerName = value.take(120)) }
    fun onCustomerPhone(value: String) = _uiState.update { it.copy(customerPhone = value.take(30)) }
    fun onAddress(value: String) = _uiState.update { it.copy(address = value.take(300)) }

    fun changeDraft(product: Product, by: Int) = _uiState.update { s ->
        val line = s.draft.firstOrNull { it.product.id == product.id }
        when {
            by > 0 && (product.sellingPrice <= 0 || s.isSoldOut(product)) -> s
            line == null -> if (by > 0) s.copy(draft = s.draft + DraftLine(product, by)) else s
            else -> s.copy(draft = s.draft.mapNotNull { l ->
                if (l !== line) l else l.copy(quantity = l.quantity + by).takeIf { it.quantity > 0 }
            })
        }
    }

    fun setNote(productId: String, note: String) = _uiState.update { s ->
        s.copy(draft = s.draft.map { if (it.product.id == productId) it.copy(note = note.take(200)) else it })
    }

    fun sendToKitchen() {
        val state = _uiState.value
        val target = state.current ?: return
        val branch = state.branch ?: return
        if (state.draft.isEmpty()) return
        val lines = state.draft.map { FoodOrderLine(it.product.id, it.quantity, it.note.trim().ifEmpty { null }) }
        work {
            val result = target.order?.let { repository.addItems(it.id, lines) } ?: repository.createOrder(
                branch.id, target.type, target.table?.id,
                state.customerName.trim().ifEmpty { null }, state.customerPhone.trim().ifEmpty { null },
                state.address.trim().ifEmpty { null }, lines
            )
            result.onSuccess { saved ->
                _uiState.update { it.copy(draft = emptyList(), message = "রান্নাঘরে পাঠানো হয়েছে") }
                accept(saved)
            }.onFailure(::fail)
        }
    }

    fun setItemStatus(itemId: String, status: String) = onOrder { repository.setItemStatus(it.id, itemId, status) }

    fun moveTable(tableId: String) = onOrder { repository.moveTable(it.id, tableId) }

    fun cancelOrder() {
        val order = _uiState.value.current?.order ?: return
        work { repository.cancelOrder(order.id).onSuccess { closeOrder(); accept(it) }.onFailure(::fail) }
    }

    // ── Bill ──

    fun openBill() = _uiState.update { it.copy(bill = BillForm()) }
    fun closeBill() = _uiState.update { if (it.isWorking) it else it.copy(bill = null) }
    fun onBill(change: (BillForm) -> BillForm) = _uiState.update { s -> s.copy(bill = s.bill?.let(change)) }

    fun pay() {
        val state = _uiState.value
        val order = state.current?.order ?: return
        val form = state.bill ?: return
        val amounts = state.billAmounts ?: return
        if (state.billProblem != null) return
        work {
            repository.checkout(order.id, form.customer?.id.takeIf { form.onCredit }, amounts.discount, amounts.vat, state.paidNow)
                .onSuccess { saved ->
                    accept(saved)
                    _uiState.update { it.copy(current = null, bill = null, paidSaleId = saved.sale?.id) }
                    loadStock()
                }
                .onFailure(::fail)
        }
    }

    fun consumePaidSale() = _uiState.update { it.copy(paidSaleId = null) }
    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    // ── Helpers ──

    private fun onOrder(request: suspend (FoodOrder) -> Result<FoodOrder>) {
        val order = _uiState.value.current?.order ?: return
        work { request(order).onSuccess(::accept).onFailure(::fail) }
    }

    /** One request at a time, so a second tap can't send the same food twice. */
    private fun work(block: suspend () -> Unit) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            try {
                block()
            } finally {
                _uiState.update { it.copy(isWorking = false) }
            }
        }
    }

    private fun fail(error: Throwable) = _uiState.update { it.copy(message = error.message ?: "কাজটি হয়নি") }

    private fun accept(saved: FoodOrder) {
        changes++
        _uiState.update { s ->
            val orders = if (s.orders.any { it.id == saved.id }) s.orders.map { if (it.id == saved.id) saved else it } else listOf(saved) + s.orders
            s.copy(
                orders = orders,
                tables = s.tables.map { t ->
                    when {
                        saved.isOpen && t.id == saved.tableId -> t.copy(order = saved)
                        t.order?.id == saved.id -> t.copy(order = null)
                        else -> t
                    }
                },
                current = s.current?.let { if (it.order == null || it.order.id == saved.id) it.copy(order = saved) else it }
            )
        }
    }

    class Factory(
        private val repository: RestaurantRepository,
        private val masterData: MasterDataRepository,
        private val sales: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RestaurantViewModel(repository, masterData, sales, secureStorage) as T
    }
}
