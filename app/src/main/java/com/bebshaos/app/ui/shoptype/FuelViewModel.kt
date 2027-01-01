package com.bebshaos.app.ui.shoptype

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.model.FuelDip
import com.bebshaos.app.domain.model.FuelDipInput
import com.bebshaos.app.domain.model.FuelLine
import com.bebshaos.app.domain.model.FuelReadingInput
import com.bebshaos.app.domain.model.FuelShift
import com.bebshaos.app.domain.model.FuelStation
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.lines
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.SalesRepository
import com.bebshaos.app.domain.repository.ShopTypeRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.UUID

/** Meter readings and cash typed for the running shift. Maps are keyed by nozzle id. */
data class CloseForm(
    val closing: Map<String, String> = emptyMap(),
    val test: Map<String, String> = emptyMap(),
    val cash: String = "",
    val note: String = ""
)

/** Fuel given on credit. [key] stays the same after a failure, so trying again can't bill twice. */
data class CreditForm(
    val customer: Customer? = null,
    val productId: String? = null,
    val litres: String = "",
    val vehicle: String = "",
    val key: String = UUID.randomUUID().toString()
)

data class FuelUiState(
    val branches: List<Branch> = emptyList(),
    val branch: Branch? = null,
    val station: FuelStation? = null,
    val shifts: List<FuelShift> = emptyList(),
    val dips: List<FuelDip> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val products: List<Product> = emptyList(),
    val attendant: String = "",
    val close: CloseForm = CloseForm(),
    val credit: CreditForm = CreditForm(),
    /** tankId to litres measured. */
    val dipText: Map<String, String> = emptyMap(),
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val error: String? = null,
    val message: String? = null
) {
    val shift: FuelShift? get() = station?.shift
    val isReady: Boolean get() = station?.tanks?.any { it.nozzles.isNotEmpty() } == true

    private fun numbers(text: Map<String, String>) = text.mapNotNull { (id, v) -> typedNumber(v)?.let { id to it } }.toMap()

    val fuelLines: List<FuelLine> get() = shift?.lines(numbers(close.closing), numbers(close.test)).orEmpty()
    val expectedCash: BigDecimal get() = fuelLines.fold(BigDecimal.ZERO) { sum, l -> sum + l.amount }

    /** True when every nozzle has a closing reading that is not below its opening. */
    val readingsComplete: Boolean
        get() = shift?.readings?.all { r -> close.closing[r.nozzleId]?.let { typedNumber(it) }?.let { it >= r.openingLitres } == true } == true

    val creditLine: FuelLine? get() = fuelLines.firstOrNull { it.productId == credit.productId } ?: fuelLines.firstOrNull()
    val creditLitres: BigDecimal? get() = typedNumber(credit.litres)?.takeIf { it.signum() > 0 }
}

class FuelViewModel(
    private val repository: ShopTypeRepository,
    private val masterData: MasterDataRepository,
    private val sales: SalesRepository,
    secureStorage: SecureStorage
) : ViewModel() {

    private val orgId = secureStorage.getActiveOrganizationId().orEmpty()
    private val _uiState = MutableStateFlow(FuelUiState())
    val uiState: StateFlow<FuelUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            masterData.observeCustomers(orgId).collect { list -> _uiState.update { it.copy(customers = list.filter { c -> isOnServer(c.id) }) } }
        }
        viewModelScope.launch {
            masterData.observeProducts(orgId).collect { list ->
                _uiState.update { it.copy(products = list.filter { p -> p.trackStock && isOnServer(p.id) }) }
            }
        }
        viewModelScope.launch { masterData.refreshProducts(orgId) }
        viewModelScope.launch { masterData.refreshCustomers(orgId) }
        reload()
    }

    fun reload() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch { refresh() }
    }

    private suspend fun refresh() {
        if (_uiState.value.branch == null) sales.serverBranches(orgId)
            .onSuccess { list -> _uiState.update { it.copy(branches = list, branch = list.first()) } }
            .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.message) }; return }
        val branch = _uiState.value.branch ?: return
        coroutineScope {
            val station = async { repository.station(branch.id) }
            // Staff may not be allowed to see these; the shift works without them
            val shifts = async { repository.shifts(branch.id).getOrDefault(emptyList()) }
            val dips = async { repository.dips(branch.id).getOrDefault(emptyList()) }
            val result = station.await()
            val past = shifts.await()
            val measured = dips.await()
            _uiState.update {
                if (it.branch?.id != branch.id) return@update it
                result.fold(
                    onSuccess = { s ->
                        val sameShift = s.shift?.id == it.shift?.id
                        it.copy(
                            station = s, shifts = past, dips = measured, isLoading = false, error = null,
                            close = if (sameShift) it.close else CloseForm()
                        )
                    },
                    onFailure = { e -> it.copy(isLoading = false, error = e.message) }
                )
            }
        }
    }

    fun selectBranch(branch: Branch) {
        if (_uiState.value.isWorking) return
        _uiState.update {
            FuelUiState(branches = it.branches, branch = branch, customers = it.customers, products = it.products)
        }
        reload()
    }

    fun change(transform: (FuelUiState) -> FuelUiState) = _uiState.update(transform)

    /** Runs one change, shows its outcome and brings the station up to date, also after a refusal. */
    private fun run(success: String, onSuccess: (FuelUiState) -> FuelUiState = { it }, action: suspend (Branch) -> Result<*>) {
        val branch = _uiState.value.branch ?: return
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val failure = action(branch).exceptionOrNull()
            _uiState.update { if (failure == null) onSuccess(it).copy(message = success) else it.copy(message = failure.message) }
            refresh()
            _uiState.update { it.copy(isWorking = false) }
        }
    }

    fun openShift() {
        val attendant = _uiState.value.attendant.trim().ifBlank { null }
        run("শিফট শুরু হয়েছে", { it.copy(attendant = "") }) { repository.openShift(it.id, attendant) }
    }

    fun closeShift() {
        val state = _uiState.value
        val shift = state.shift ?: return
        if (!state.readingsComplete) return
        val test = state.close.test.filterValues { it.isNotBlank() }
        val cashText = state.close.cash
        val cash = typedNumber(cashText, 2)
        // A mistyped number must not quietly count as nothing
        if (test.values.any { typedNumber(it) == null } || (cashText.isNotBlank() && cash == null)) {
            _uiState.update { it.copy(message = "টেস্টের লিটার ও নগদ টাকা সঠিক সংখ্যায় দিন") }
            return
        }
        val readings = shift.readings.mapNotNull { r ->
            val id = r.nozzleId ?: return@mapNotNull null
            FuelReadingInput(id, typedNumber(state.close.closing.getValue(id))!!.toDouble(), test[id]?.let { typedNumber(it) }?.toDouble() ?: 0.0)
        }
        run("শিফট বন্ধ হয়েছে, বিক্রি উঠেছে") { repository.closeShift(shift.id, readings, cash, state.close.note.trim().ifBlank { null }) }
    }

    fun billOnCredit() {
        val state = _uiState.value
        val form = state.credit
        val line = state.creditLine ?: return
        val customer = form.customer ?: return
        val litres = state.creditLitres ?: return
        run("${customer.name} এর খাতায় উঠেছে", { it.copy(credit = CreditForm(productId = form.productId)) }) { branch ->
            repository.billOnCredit(orgId, branch.id, customer.id, line.productId, litres, line.unitPrice, form.vehicle.trim().ifBlank { null }, form.key)
        }
    }

    fun saveDips() {
        val typed = _uiState.value.dipText.filterValues { it.isNotBlank() }
        if (typed.isEmpty()) return
        if (typed.values.any { typedNumber(it) == null }) {
            _uiState.update { it.copy(message = "ডিপের মাপ সঠিক সংখ্যায় দিন") }
            return
        }
        run("মাপ জমা হয়েছে", { it.copy(dipText = emptyMap()) }) { branch ->
            repository.recordDips(branch.id, typed.map { (id, v) -> FuelDipInput(id, typedNumber(v)!!.toDouble()) })
        }
    }

    fun addTank(name: String, product: Product, capacity: BigDecimal) =
        run("ট্যাংক যোগ হয়েছে") { repository.createTank(it.id, product.id, name.trim(), capacity) }

    fun addNozzle(tankId: String, name: String, meter: BigDecimal) = run("নজল যোগ হয়েছে") { repository.createNozzle(tankId, name.trim(), meter) }
    fun setMeter(nozzleId: String, meter: BigDecimal) = run("মিটার ঠিক করা হয়েছে") { repository.setMeter(nozzleId, meter) }
    fun deleteTank(id: String) = run("ট্যাংক মুছে ফেলা হয়েছে") { repository.deleteTank(id) }
    fun deleteNozzle(id: String) = run("নজল মুছে ফেলা হয়েছে") { repository.deleteNozzle(id) }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val repository: ShopTypeRepository,
        private val masterData: MasterDataRepository,
        private val sales: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FuelViewModel(repository, masterData, sales, secureStorage) as T
    }
}
