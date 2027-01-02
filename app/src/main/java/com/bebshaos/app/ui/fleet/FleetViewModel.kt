package com.bebshaos.app.ui.fleet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.CostRequest
import com.bebshaos.app.data.remote.api.TripRequest
import com.bebshaos.app.data.remote.api.VehicleRequest
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.model.FleetEntries
import com.bebshaos.app.domain.model.FleetLimits
import com.bebshaos.app.domain.model.FleetSummary
import com.bebshaos.app.domain.model.FleetVehicle
import com.bebshaos.app.domain.repository.FleetRepository
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.SalesRepository
import com.bebshaos.app.util.Jewellery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

data class VehicleForm(
    val id: String? = null,
    val type: String = "TRUCK",
    val plate: String = "",
    val model: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val odometer: String = "",
    val nextServiceKm: String = "",
    val fitness: LocalDate? = null,
    val taxToken: LocalDate? = null,
    val insurance: LocalDate? = null,
    val routePermit: LocalDate? = null,
    val note: String = ""
) {
    companion object {
        private fun day(iso: String?) = iso?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
        fun of(v: FleetVehicle) = VehicleForm(
            v.id, v.type, v.plate, v.model.orEmpty(), v.driverName.orEmpty(), v.driverPhone.orEmpty(), v.odometer?.toString().orEmpty(),
            v.nextServiceKm?.toString().orEmpty(), day(v.fitnessExpiry), day(v.taxTokenExpiry), day(v.insuranceExpiry), day(v.routePermitExpiry), v.note.orEmpty()
        )
    }
}

data class TripForm(
    val kind: String = "TRIP",
    val date: LocalDate = LocalDate.now(),
    val from: String = "",
    val to: String = "",
    val amount: String = "",
    /** Null until typed: then the whole fare counts as received. */
    val paid: String? = null,
    val method: String = "CASH",
    val customer: Customer? = null,
    val note: String = "",
    val key: String = UUID.randomUUID().toString()
) {
    val fare: BigDecimal get() = number(amount)
    val received: BigDecimal get() = paid?.let(::number) ?: fare
    val due: BigDecimal get() = fare - received
    val problem: String?
        get() = when {
            fare.signum() <= 0 -> null
            due.signum() < 0 -> "জমা ভাড়ার চেয়ে বেশি"
            due.signum() > 0 && customer == null -> "বাকি কার নামে থাকবে, গ্রাহক বাছুন"
            else -> null
        }
    val canSave: Boolean get() = fare.signum() > 0 && problem == null
}

data class CostForm(
    val type: String = "FUEL",
    val date: LocalDate = LocalDate.now(),
    val amount: String = "",
    val litres: String = "",
    val odometer: String = "",
    val method: String = "CASH",
    val note: String = "",
    val key: String = UUID.randomUUID().toString()
) {
    val canSave: Boolean get() = number(amount).signum() > 0
}

private fun number(text: String): BigDecimal = Jewellery.number(text) ?: BigDecimal.ZERO
private fun whole(text: String): Int? = Jewellery.number(text)?.toInt()
private fun String.orNull() = trim().ifEmpty { null }

data class FleetUiState(
    val vehicles: List<FleetVehicle> = emptyList(),
    val summary: FleetSummary? = null,
    val limits: FleetLimits? = null,
    val customers: List<Customer> = emptyList(),
    val month: YearMonth = YearMonth.now(),
    val selectedId: String? = null,
    val entries: FleetEntries? = null,
    val vehicleForm: VehicleForm? = null,
    val tripForm: TripForm? = null,
    val costForm: CostForm? = null,
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val error: String? = null,
    val message: String? = null
) {
    val selected: FleetVehicle? get() = vehicles.firstOrNull { it.id == selectedId }
    val hasForm: Boolean get() = vehicleForm != null || tripForm != null || costForm != null
}

class FleetViewModel(
    private val repository: FleetRepository,
    private val masterData: MasterDataRepository,
    private val sales: SalesRepository,
    secureStorage: SecureStorage
) : ViewModel() {

    private val orgId = secureStorage.getActiveOrganizationId().orEmpty()
    private val _uiState = MutableStateFlow(FleetUiState())
    val uiState: StateFlow<FleetUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            masterData.observeCustomers(orgId).collect { list ->
                // A customer still waiting to sync has no server id to put a due under
                _uiState.update { s -> s.copy(customers = list.filterNot { it.id.startsWith("cust_client_") }) }
            }
        }
        viewModelScope.launch { masterData.refreshCustomers(orgId) }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val month = _uiState.value.month
        repository.vehicles()
            .onSuccess { list -> _uiState.update { it.copy(vehicles = list, error = null) } }
            .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.message) }; return }
        repository.limits().onSuccess { limits -> _uiState.update { it.copy(limits = limits) } }
        // Staff who may not see costs still get the list of vehicles
        val summary = repository.summary(month).getOrNull()
        _uiState.update { if (it.month == month) it.copy(summary = summary, isLoading = false) else it }
        loadEntries()
    }

    private suspend fun loadEntries() {
        val (id, month) = _uiState.value.let { it.selectedId to it.month }
        if (id == null) return
        repository.entries(id, month)
            .onSuccess { entries -> _uiState.update { if (it.selectedId == id && it.month == month) it.copy(entries = entries) else it } }
            .onFailure { e -> _uiState.update { it.copy(message = e.message) } }
    }

    fun changeMonth(by: Long) {
        val next = _uiState.value.month.plusMonths(by)
        if (next > YearMonth.now()) return
        _uiState.update { it.copy(month = next, summary = null, entries = null) }
        refresh()
    }

    fun select(vehicle: FleetVehicle) {
        _uiState.update { it.copy(selectedId = vehicle.id, entries = null) }
        viewModelScope.launch { loadEntries() }
    }

    /** One step back: form, then vehicle, then list. False when there is nothing left to close. */
    fun back(): Boolean {
        val s = _uiState.value
        when {
            s.hasForm -> if (!s.isWorking) _uiState.update { it.copy(vehicleForm = null, tripForm = null, costForm = null) }
            s.selectedId != null -> _uiState.update { it.copy(selectedId = null, entries = null) }
            else -> return false
        }
        return true
    }

    fun openNewVehicle() = _uiState.update { it.copy(vehicleForm = VehicleForm()) }
    fun openEditVehicle() = _uiState.update { s -> s.copy(vehicleForm = s.selected?.let(VehicleForm::of)) }
    fun openTrip() = _uiState.update { it.copy(tripForm = TripForm()) }
    fun openCost() = _uiState.update { it.copy(costForm = CostForm()) }
    fun editVehicle(form: VehicleForm) = _uiState.update { it.copy(vehicleForm = form) }
    fun editTrip(form: TripForm) = _uiState.update { it.copy(tripForm = form) }
    fun editCost(form: CostForm) = _uiState.update { it.copy(costForm = form) }
    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    fun saveVehicle() {
        val f = _uiState.value.vehicleForm ?: return
        if (f.plate.isBlank()) return
        work("গাড়ি সেভ হয়েছে") {
            val branchId = _uiState.value.vehicles.firstOrNull { it.id == f.id }?.branchId ?: mainBranchId().getOrElse { return@work Result.failure<Unit>(it) }
            repository.saveVehicle(
                f.id,
                VehicleRequest(
                    branchId, f.type, f.plate.trim(), f.model.orNull(), f.driverName.orNull(), f.driverPhone.orNull(), whole(f.odometer),
                    whole(f.nextServiceKm), f.fitness?.toString(), f.taxToken?.toString(), f.insurance?.toString(), f.routePermit?.toString(), f.note.orNull()
                )
            )
        }
    }

    private suspend fun mainBranchId(): Result<String> = sales.getBranches(orgId).mapCatching { list ->
        (list.firstOrNull { it.isDefault } ?: list.firstOrNull())?.id ?: error("কোনো শাখা পাওয়া যায়নি")
    }

    fun saveTrip() {
        val s = _uiState.value
        val f = s.tripForm ?: return
        val vehicleId = s.selectedId ?: return
        if (!f.canSave) return
        work("আয় সেভ হয়েছে") {
            val route = f.kind != "DAILY"
            repository.addTrip(
                TripRequest(
                    vehicleId, f.kind, f.date.toString(), f.fare.toDouble(), f.received.toDouble(), f.method, f.key,
                    f.from.orNull().takeIf { route }, f.to.orNull().takeIf { route }, f.customer?.id, f.note.orNull()
                )
            )
        }
    }

    fun saveCost() {
        val s = _uiState.value
        val f = s.costForm ?: return
        val vehicleId = s.selectedId ?: return
        if (!f.canSave) return
        work("খরচ সেভ হয়েছে") {
            val litres = number(f.litres).takeIf { f.type == "FUEL" && it.signum() > 0 }?.toDouble()
            repository.addCost(CostRequest(vehicleId, f.type, f.date.toString(), number(f.amount).toDouble(), f.method, f.key, litres, whole(f.odometer), f.note.orNull()))
        }
    }

    fun cancelEntry(id: String, isTrip: Boolean) =
        work("হিসাব বাতিল হয়েছে") { if (isTrip) repository.cancelTrip(id) else repository.cancelCost(id) }

    fun toggleArchived() {
        val v = _uiState.value.selected ?: return
        work(if (v.isActive) "গাড়ি বন্ধ করা হয়েছে" else "গাড়ি আবার চালু হয়েছে") { repository.setArchived(v.id, v.isActive) }
    }

    /** Runs one change at a time. The form stays open, with what was typed, when it fails. */
    private fun work(done: String, action: suspend () -> Result<*>) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            action()
                .onSuccess {
                    _uiState.update { it.copy(isWorking = false, message = done, vehicleForm = null, tripForm = null, costForm = null) }
                    load()
                }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, message = e.message) } }
        }
    }

    class Factory(
        private val repository: FleetRepository,
        private val masterData: MasterDataRepository,
        private val sales: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FleetViewModel(repository, masterData, sales, secureStorage) as T
    }
}
