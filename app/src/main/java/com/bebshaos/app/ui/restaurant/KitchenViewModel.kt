package com.bebshaos.app.ui.restaurant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.FoodItemStatus
import com.bebshaos.app.domain.model.FoodOrder
import com.bebshaos.app.domain.model.FoodOrderItem
import com.bebshaos.app.domain.repository.RestaurantRepository
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** One round of an order, so food added later is a new card with its own waiting time. */
data class KitchenTicket(val order: FoodOrder, val round: Int, val items: List<FoodOrderItem>) {
    val key: String get() = "${order.id}:$round"
    val sentAt: String get() = items.first().createdAt
    val allReady: Boolean get() = items.all { it.status == FoodItemStatus.READY }
}

fun kitchenTickets(orders: List<FoodOrder>): List<KitchenTicket> = orders
    .flatMap { order -> order.items.groupBy { it.round }.map { (round, items) -> KitchenTicket(order, round, items) } }
    .sortedBy { it.sentAt }

fun nextStatus(status: String): String = when (status) {
    FoodItemStatus.NEW -> FoodItemStatus.PREPARING
    FoodItemStatus.PREPARING -> FoodItemStatus.READY
    else -> FoodItemStatus.SERVED
}

data class KitchenUiState(
    val branches: List<Branch> = emptyList(),
    val branch: Branch? = null,
    val tickets: List<KitchenTicket> = emptyList(),
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    /** Goes up when a ticket arrives that wasn't there before; the screen plays a sound. */
    val newTickets: Int = 0
)

class KitchenViewModel(
    private val repository: RestaurantRepository,
    private val sales: SalesRepository,
    secureStorage: SecureStorage
) : ViewModel() {

    private val orgId = secureStorage.getActiveOrganizationId().orEmpty()
    private val _uiState = MutableStateFlow(KitchenUiState())
    val uiState: StateFlow<KitchenUiState> = _uiState.asStateFlow()
    private var seen: Set<String>? = null
    private var changes = 0

    suspend fun refresh() {
        if (_uiState.value.branch == null) sales.getBranches(orgId)
            .onSuccess { list ->
                _uiState.update { it.copy(branches = list, branch = list.firstOrNull { b -> b.isDefault } ?: list.firstOrNull()) }
            }
            .onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.message) }; return }
        val branch = _uiState.value.branch
        if (branch == null) {
            _uiState.update { it.copy(isLoading = false, error = "কোনো শাখা পাওয়া যায়নি") }
            return
        }
        val startedAt = changes
        val result = repository.kitchen(branch.id)
        if (startedAt != changes) return
        result.onSuccess { orders ->
            val tickets = kitchenTickets(orders)
            val keys = tickets.map { it.key }.toSet()
            val arrived = seen?.let { old -> keys.any { it !in old } } ?: false
            seen = seen.orEmpty() + keys
            _uiState.update {
                it.copy(tickets = tickets, isLoading = false, error = null, newTickets = it.newTickets + if (arrived) 1 else 0)
            }
        }.onFailure { e -> _uiState.update { it.copy(isLoading = false, error = e.message) } }
    }

    fun retry() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch { refresh() }
    }

    fun selectBranch(branch: Branch) {
        changes++
        seen = null
        _uiState.update { it.copy(branch = branch, tickets = emptyList(), isLoading = true) }
        viewModelScope.launch { refresh() }
    }

    fun advance(ticket: KitchenTicket, item: FoodOrderItem) = update(ticket, listOf(item), nextStatus(item.status))

    /** Marks the whole card ready, or served when it already is. */
    fun finish(ticket: KitchenTicket) =
        if (ticket.allReady) update(ticket, ticket.items, FoodItemStatus.SERVED)
        else update(ticket, ticket.items.filter { it.status != FoodItemStatus.READY }, FoodItemStatus.READY)

    private fun update(ticket: KitchenTicket, items: List<FoodOrderItem>, status: String) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            for (item in items) {
                val failure = repository.setItemStatus(ticket.order.id, item.id, status).exceptionOrNull() ?: continue
                _uiState.update { it.copy(message = failure.message) }
                break
            }
            changes++
            refresh()
            _uiState.update { it.copy(isWorking = false) }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val repository: RestaurantRepository,
        private val sales: SalesRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = KitchenViewModel(repository, sales, secureStorage) as T
    }
}
