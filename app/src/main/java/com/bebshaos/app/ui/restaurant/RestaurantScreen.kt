package com.bebshaos.app.ui.restaurant

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeliveryDining
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.TableRestaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.FoodItemStatus
import com.bebshaos.app.domain.model.FoodOrder
import com.bebshaos.app.domain.model.FoodOrderType
import com.bebshaos.app.domain.model.RestaurantTable
import com.bebshaos.app.ui.components.ConfirmActionDialog
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDropdownField
import com.bebshaos.app.ui.theme.BsListRow
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsSecondaryButton
import com.bebshaos.app.ui.theme.BsSectionHeader
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsType

@Composable
fun RestaurantScreen(
    viewModel: RestaurantViewModel,
    onNavigateBack: () -> Unit,
    onOpenKitchen: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenReceipt: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingTables by remember { mutableStateOf(false) }
    var confirmLeave by remember { mutableStateOf(false) }

    RefreshWhileVisible(8_000) { viewModel.refresh() }
    LaunchedEffect(state.paidSaleId) {
        state.paidSaleId?.let {
            viewModel.consumePaidSale()
            onOpenReceipt(it)
        }
    }

    val current = state.current
    val leave = {
        when {
            state.bill != null -> viewModel.closeBill()
            state.draft.isNotEmpty() -> confirmLeave = true
            else -> viewModel.closeOrder()
        }
    }
    BackHandler(enabled = current != null) { leave() }

    ManageScaffold(
        title = when {
            current == null -> "টেবিল ও অর্ডার"
            current.order == null -> current.title
            else -> "${current.title} · #${current.order.orderNumber}"
        },
        onNavigateBack = { if (current != null) leave() else onNavigateBack() },
        message = state.message,
        onMessageShown = viewModel::consumeMessage,
        actions = {
            if (current == null) {
                IconButton(onClick = { editingTables = true }) {
                    Icon(Icons.Outlined.TableRestaurant, contentDescription = "টেবিল সাজান")
                }
                IconButton(onClick = onOpenKitchen) {
                    Icon(Icons.Outlined.SoupKitchen, contentDescription = "রান্নাঘর")
                }
            }
        }
    ) { padding ->
        when {
            current == null -> ScreenStateBox(
                isLoading = state.isLoading,
                errorMessage = state.loadError,
                // Nothing loaded yet; an empty restaurant still shows its buttons
                isEmpty = state.branch == null || (state.isLoading && state.tables.isEmpty()) || (state.loadError != null && state.tables.isEmpty()),
                emptyMessage = "",
                padding = padding,
                onRetry = viewModel::retry
            ) { Floor(state, viewModel, onAddTables = { editingTables = true }) }
            state.bill != null -> BillView(state, viewModel, padding)
            else -> OrderView(state, viewModel, padding, onOpenProducts, onOpenReceipt)
        }
    }

    if (editingTables) TablesDialog(state, viewModel) { editingTables = false }
    if (confirmLeave) ConfirmActionDialog(
        title = "খাবার এখনো রান্নাঘরে যায়নি",
        message = "ফিরে গেলে বাছাই করা খাবার মুছে যাবে।",
        confirmLabel = "ফিরে যান",
        onConfirm = { confirmLeave = false; viewModel.closeOrder() },
        onDismiss = { confirmLeave = false }
    )
}

@Composable
private fun Floor(state: RestaurantUiState, viewModel: RestaurantViewModel, onAddTables: () -> Unit) {
    val now = rememberNow()
    val running = state.orders.filter { it.isOpen && it.type != FoodOrderType.DINE_IN }
    val closed = state.orders.filterNot { it.isOpen }
    val full: (androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan) = { GridItemSpan(maxLineSpan) }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (state.loadError != null) item(span = full) {
            Text(state.loadError, style = MaterialTheme.typography.bodySmall, color = BsColors.Danger)
        }
        if (state.branches.size > 1) item(span = full) {
            BsDropdownField(state.branch, state.branches, { it.name }, viewModel::selectBranch, label = "শাখা")
        }
        item(span = full) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BsPrimaryButton("পার্সেল", { viewModel.startOrder(FoodOrderType.TAKEAWAY) }, Modifier.weight(1f), leadingIcon = Icons.Outlined.ShoppingBag)
                BsPrimaryButton("ডেলিভারি", { viewModel.startOrder(FoodOrderType.DELIVERY) }, Modifier.weight(1f), leadingIcon = Icons.Outlined.DeliveryDining)
            }
        }
        if (state.tables.isEmpty()) item(span = full) {
            BsCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("এখনো কোনো টেবিল নেই", style = MaterialTheme.typography.titleMedium, color = BsColors.Ink)
                    Text("কয়টি টেবিল আছে দিলেই একসাথে তৈরি হয়ে যাবে। শুধু পার্সেল বিক্রি করলে টেবিল লাগবে না।", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
                    BsSecondaryButton("টেবিল যোগ করুন", onAddTables, Modifier.fillMaxWidth())
                }
            }
        }
        state.tables.groupBy { it.area.orEmpty() }.forEach { (area, tables) ->
            if (area.isNotEmpty()) item(span = full, key = "area-$area") { BsSectionHeader(area) }
            items(tables, key = { it.id }) { table -> TableCard(table, now) { viewModel.openTable(table) } }
        }
        if (running.isNotEmpty()) {
            item(span = full) { BsSectionHeader("চলতি পার্সেল ও ডেলিভারি") }
            items(running, span = { GridItemSpan(maxLineSpan) }, key = { it.id }) { OrderRow(it, now) { viewModel.openOrder(it) } }
        }
        if (closed.isNotEmpty()) {
            item(span = full) { BsSectionHeader("আজকের শেষ হওয়া অর্ডার") }
            items(closed, span = { GridItemSpan(maxLineSpan) }, key = { it.id }) { OrderRow(it, now) { viewModel.openOrder(it) } }
        }
    }
}

@Composable
private fun TableCard(table: RestaurantTable, now: Long, onClick: () -> Unit) {
    val order = table.order
    BsCard(
        modifier = Modifier.fillMaxWidth().heightIn(min = 104.dp),
        onClick = onClick,
        contentPadding = PaddingValues(12.dp),
        color = if (order != null) BsColors.BrandSubtle else BsColors.Surface,
        borderColor = if (order != null) BsColors.BrandBorder else BsColors.Border
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(table.name, style = MaterialTheme.typography.titleLarge, color = BsColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("${table.seats} জন", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
        }
        if (order == null) {
            Text("খালি", style = MaterialTheme.typography.bodyMedium, color = BsColors.Success, modifier = Modifier.padding(top = 18.dp))
        } else {
            val ready = order.items.count { it.status == FoodItemStatus.READY }
            if (ready > 0) BsBadge("$ready টি তৈরি", tone = BsTone.Success, modifier = Modifier.padding(top = 4.dp))
            Row(modifier = Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(formatTaka(order.total), style = BsType.Amount, color = BsColors.Ink, modifier = Modifier.weight(1f))
                Text("${minutesSince(order.createdAt, now)} মি.", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
            }
        }
    }
}

@Composable
private fun OrderRow(order: FoodOrder, now: Long, onClick: () -> Unit) {
    BsCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
        BsListRow(
            title = "#${order.orderNumber} ${order.title}",
            subtitle = order.items.joinToString(", ") { "${it.name} × ${it.quantity}" },
            trailingText = formatTaka(order.sale?.totalAmount?.toBigDecimalOrNull() ?: order.total),
            trailingCaption = when (order.status) {
                "PAID" -> "বিল হয়েছে"
                "CANCELLED" -> "বাতিল"
                else -> "${minutesSince(order.createdAt, now)} মিনিট"
            },
            onClick = onClick
        )
    }
}

@Composable
private fun TablesDialog(state: RestaurantUiState, viewModel: RestaurantViewModel, onDismiss: () -> Unit) {
    var count by remember { mutableStateOf("1") }
    var seats by remember { mutableStateOf("4") }
    fun number(text: String) = com.bebshaos.app.util.Jewellery.number(text)?.toInt() ?: 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("টেবিল সাজান") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                val digits = KeyboardOptions(keyboardType = KeyboardType.Number)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BsTextField(count, { count = it.take(2) }, Modifier.weight(1f), label = "কয়টি", keyboardOptions = digits)
                    BsTextField(seats, { seats = it.take(3) }, Modifier.weight(1f), label = "কয়জন বসে", keyboardOptions = digits)
                }
                BsPrimaryButton(
                    "যোগ করুন", { viewModel.addTables(number(count), number(seats).coerceIn(1, 200)) },
                    Modifier.fillMaxWidth(), enabled = number(count) > 0, loading = state.isWorking
                )
                state.tables.forEach { table ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(table.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        if (table.order != null) Text("অর্ডার চলছে", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
                        else IconButton(onClick = { viewModel.deleteTable(table.id) }, enabled = !state.isWorking) {
                            Icon(Icons.Outlined.Delete, contentDescription = "${table.name} মুছুন", tint = BsColors.Danger)
                        }
                    }
                }
            }
        },
        confirmButton = { BsTextButton("শেষ", onDismiss) }
    )
}
