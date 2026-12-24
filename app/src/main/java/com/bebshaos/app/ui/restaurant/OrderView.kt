package com.bebshaos.app.ui.restaurant

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.bebshaos.app.domain.model.FoodItemStatus
import com.bebshaos.app.domain.model.FoodOrder
import com.bebshaos.app.domain.model.FoodOrderItem
import com.bebshaos.app.domain.model.FoodOrderType
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.ui.components.ConfirmActionDialog
import com.bebshaos.app.ui.components.LabelValueRow
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.product.SwitchRow
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDivider
import com.bebshaos.app.ui.theme.BsDropdownField
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsSecondaryButton
import com.bebshaos.app.ui.theme.BsSegmented
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsType
import java.math.BigDecimal

@Composable
internal fun OrderView(
    state: RestaurantUiState,
    viewModel: RestaurantViewModel,
    padding: PaddingValues,
    onOpenProducts: () -> Unit,
    onOpenReceipt: (String) -> Unit
) {
    val target = state.current ?: return
    val order = target.order
    val open = order == null || order.isOpen
    // A running order opens on what was ordered, a new one on the menu
    var tab by remember(target.table?.id, target.type) { mutableIntStateOf(if (order == null) 0 else 1) }

    Column(modifier = Modifier.fillMaxSize().padding(padding).imePadding()) {
        if (open) BsSegmented(
            options = listOf("মেনু", "অর্ডার (${(order?.items?.count { it.status != FoodItemStatus.CANCELLED } ?: 0) + state.draft.size})"),
            selectedIndex = tab,
            onSelect = { tab = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            if (open && tab == 0) Menu(state, viewModel, onOpenProducts)
            else OrderDetails(state, viewModel, order, onOpenReceipt)
        }
        if (state.draft.isNotEmpty()) {
            BsPrimaryButton(
                "রান্নাঘরে পাঠান · ${formatTaka(state.draftTotal)}",
                { viewModel.sendToKitchen(); tab = 1 },
                Modifier.fillMaxWidth().padding(16.dp),
                loading = state.isWorking,
                leadingIcon = Icons.Outlined.SoupKitchen
            )
        }
    }
}

@Composable
private fun Menu(state: RestaurantUiState, viewModel: RestaurantViewModel, onOpenProducts: () -> Unit) {
    var search by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<String?>(null) }
    val categories = remember(state.menu) { state.menu.mapNotNull { it.categoryName }.distinct().sorted() }
    val shown = remember(state.menu, search, category) {
        state.menu.filter { (category == null || it.categoryName == category) && it.name.contains(search.trim(), ignoreCase = true) }
    }

    Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BsTextField(search, { search = it }, placeholder = "খাবারের নাম খুঁজুন…", leadingIcon = Icons.Outlined.Search)
        if (categories.isNotEmpty()) Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BsChip("সব", selected = category == null, onClick = { category = null })
            categories.forEach { BsChip(it, selected = category == it, onClick = { category = it }) }
        }
    }
    if (state.menu.isEmpty()) {
        Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("মেনুতে এখনো কোনো খাবার নেই।", color = BsColors.InkMuted)
            BsSecondaryButton("খাবার যোগ করুন", onOpenProducts)
        }
        return
    }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(shown, key = { it.id }) { product ->
            MenuRow(product, state.draft.firstOrNull { it.product.id == product.id }?.quantity ?: 0, state.isSoldOut(product)) { by ->
                viewModel.changeDraft(product, by)
            }
        }
        if (shown.isEmpty()) item { Text("কোনো খাবার পাওয়া যায়নি", color = BsColors.InkMuted) }
    }
}

@Composable
private fun MenuRow(product: Product, picked: Int, soldOut: Boolean, onChange: (Int) -> Unit) {
    val sellable = product.sellingPrice > 0 && !soldOut
    BsCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = if (sellable) ({ onChange(1) }) else null,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        borderColor = if (picked > 0) BsColors.Brand else BsColors.Border
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).padding(vertical = 4.dp)) {
                Text(product.name, style = MaterialTheme.typography.titleSmall, color = if (sellable || picked > 0) BsColors.Ink else BsColors.InkDisabled)
                Text(
                    when {
                        product.sellingPrice <= 0 -> "দাম দেওয়া নেই"
                        soldOut -> "${formatTaka(BigDecimal.valueOf(product.sellingPrice))} · স্টক নেই"
                        else -> formatTaka(BigDecimal.valueOf(product.sellingPrice))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = BsColors.InkMuted
                )
            }
            Quantity(product.name, picked, canAdd = sellable, onChange = onChange)
        }
    }
}

@Composable
private fun Quantity(name: String, quantity: Int, canAdd: Boolean, onChange: (Int) -> Unit) {
    if (quantity > 0) {
        IconButton(onClick = { onChange(-1) }) { Icon(Icons.Outlined.Remove, contentDescription = "$name কমান", tint = BsColors.Brand) }
        Text("$quantity", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 24.dp))
    }
    IconButton(onClick = { onChange(1) }, enabled = canAdd) {
        Icon(Icons.Outlined.Add, contentDescription = "$name যোগ করুন", tint = if (canAdd) BsColors.Brand else BsColors.InkDisabled)
    }
}

@Composable
private fun OrderDetails(state: RestaurantUiState, viewModel: RestaurantViewModel, order: FoodOrder?, onOpenReceipt: (String) -> Unit) {
    var cancelItem by remember { mutableStateOf<FoodOrderItem?>(null) }
    var cancelOrder by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (order == null && state.current?.type != FoodOrderType.DINE_IN) {
            BsTextField(state.customerName, viewModel::onCustomerName, label = "কাস্টমারের নাম")
            BsTextField(state.customerPhone, viewModel::onCustomerPhone, label = "ফোন", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
            if (state.current?.type == FoodOrderType.DELIVERY) BsTextField(state.address, viewModel::onAddress, label = "ঠিকানা")
        }
        val contact = listOfNotNull(order?.customerPhone, order?.address).joinToString(" · ")
        if (contact.isNotEmpty()) Text(contact, style = MaterialTheme.typography.bodyMedium, color = BsColors.InkSecondary)

        if (state.draft.isNotEmpty()) BsCard(modifier = Modifier.fillMaxWidth(), color = BsColors.BrandSubtle, borderColor = BsColors.BrandBorder) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("নতুন, এখনো পাঠানো হয়নি", style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
                state.draft.forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(line.product.name, modifier = Modifier.weight(1f), color = BsColors.Ink)
                        Quantity(line.product.name, line.quantity, canAdd = !state.isSoldOut(line.product)) { viewModel.changeDraft(line.product, it) }
                    }
                    BsTextField(line.note, { viewModel.setNote(line.product.id, it) }, placeholder = "রান্নাঘরের জন্য কথা: ঝাল কম…")
                }
            }
        } else if (order == null) {
            Text("মেনু থেকে খাবার বাছুন", color = BsColors.InkMuted)
        }

        if (order != null) {
            BsCard(modifier = Modifier.fillMaxWidth()) {
                order.items.forEachIndexed { index, item ->
                    if (index > 0) BsDivider()
                    SentItem(item, order.isOpen, !state.isWorking, onServed = { viewModel.setItemStatus(item.id, FoodItemStatus.SERVED) }, onCancel = { cancelItem = item })
                }
                BsDivider()
                Row(modifier = Modifier.padding(top = 10.dp)) {
                    Text(if (order.sale != null) "বিল হয়েছে" else "মোট", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(formatTaka(order.sale?.totalAmount?.toBigDecimalOrNull() ?: order.total), style = BsType.Amount, color = BsColors.Ink)
                }
            }
            order.sale?.let { sale -> BsPrimaryButton("রসিদ দেখুন ও প্রিন্ট করুন", { onOpenReceipt(sale.id) }, Modifier.fillMaxWidth()) }
            if (order.isOpen) {
                BsPrimaryButton(
                    "বিল করুন", viewModel::openBill, Modifier.fillMaxWidth(),
                    enabled = state.draft.isEmpty() && order.total.signum() > 0 && !state.isWorking
                )
                if (state.draft.isNotEmpty()) Text("আগে নতুন খাবার রান্নাঘরে পাঠান বা বাদ দিন।", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
                val free = state.tables.filter { it.order == null }
                if (order.type == FoodOrderType.DINE_IN && free.isNotEmpty()) BsDropdownField(
                    selected = null, options = free, optionLabel = { it.name }, onSelect = { viewModel.moveTable(it.id) },
                    placeholder = "অন্য টেবিলে নিন…", enabled = !state.isWorking
                )
                BsTextButton("অর্ডার বাতিল", { cancelOrder = true }, danger = true, enabled = !state.isWorking)
            }
        }
    }

    cancelItem?.let { item ->
        ConfirmActionDialog(
            title = "${item.name} বাতিল করবেন?", message = "বিলে আর ধরা হবে না।", confirmLabel = "বাতিল করুন",
            onConfirm = { cancelItem = null; viewModel.setItemStatus(item.id, FoodItemStatus.CANCELLED) },
            onDismiss = { cancelItem = null }
        )
    }
    if (cancelOrder) ConfirmActionDialog(
        title = "পুরো অর্ডার বাতিল করবেন?", message = "কোনো বিল হবে না, টেবিল খালি হয়ে যাবে।", confirmLabel = "অর্ডার বাতিল",
        onConfirm = { cancelOrder = false; viewModel.cancelOrder() },
        onDismiss = { cancelOrder = false }
    )
}

@Composable
private fun SentItem(item: FoodOrderItem, open: Boolean, enabled: Boolean, onServed: () -> Unit, onCancel: () -> Unit) {
    val cancelled = item.status == FoodItemStatus.CANCELLED
    val (label, tone) = itemStatusBadge(item.status)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                "${item.name} × ${item.quantity}",
                style = MaterialTheme.typography.titleSmall,
                color = if (cancelled) BsColors.InkDisabled else BsColors.Ink,
                textDecoration = if (cancelled) TextDecoration.LineThrough else null
            )
            item.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted) }
            BsBadge(label, tone = tone)
        }
        Text(formatTaka(item.total), style = MaterialTheme.typography.bodyMedium, color = if (cancelled) BsColors.InkDisabled else BsColors.Ink)
        if (!cancelled && item.status != FoodItemStatus.SERVED) IconButton(onClick = onServed, enabled = enabled) {
            Icon(Icons.Outlined.Check, contentDescription = "${item.name} দেওয়া হয়েছে", tint = BsColors.Success)
        }
        if (!cancelled && open) IconButton(onClick = onCancel, enabled = enabled) {
            Icon(Icons.Outlined.Close, contentDescription = "${item.name} বাতিল", tint = BsColors.Danger)
        }
    }
}

@Composable
internal fun BillView(state: RestaurantUiState, viewModel: RestaurantViewModel, padding: PaddingValues) {
    val form = state.bill ?: return
    val bill = state.billAmounts ?: return
    val order = state.current?.order ?: return
    val number = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    val cash = RestaurantUiState.amount(form.received)

    Column(
        modifier = Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BsCard(modifier = Modifier.fillMaxWidth()) {
            order.items.filter { it.status != FoodItemStatus.CANCELLED }.groupBy { it.productId }.values.forEach { same ->
                LabelValueRow("${same.first().name} × ${same.sumOf { it.quantity }}", formatTaka(same.fold(BigDecimal.ZERO) { sum, i -> sum + i.total }))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BsTextField(form.discount, { v -> viewModel.onBill { it.copy(discount = v) } }, Modifier.weight(1f), label = "ছাড় (৳)", placeholder = "0", keyboardOptions = number)
            BsTextField(form.vatPercent, { v -> viewModel.onBill { it.copy(vatPercent = v) } }, Modifier.weight(1f), label = "ভ্যাট %", placeholder = "0", keyboardOptions = number)
        }
        BsCard(modifier = Modifier.fillMaxWidth()) {
            LabelValueRow("মোট খাবার", formatTaka(bill.subtotal))
            if (bill.discount.signum() > 0) LabelValueRow("ছাড়", "− ${formatTaka(bill.discount)}")
            if (bill.vat.signum() > 0) LabelValueRow("ভ্যাট", formatTaka(bill.vat))
            LabelValueRow("সর্বমোট", formatTaka(bill.total), bold = true)
        }
        BsTextField(
            form.received, { v -> viewModel.onBill { it.copy(received = v) } },
            label = if (form.onCredit) "এখন কত দিলেন" else "কত টাকা দিলেন (ঐচ্ছিক)", prefix = "৳ ", placeholder = "0", keyboardOptions = number
        )
        if (!form.onCredit && cash > bill.total) Text("ফেরত দিন: ${formatTaka(cash - bill.total)}", style = MaterialTheme.typography.titleMedium, color = BsColors.Success)
        if (form.onCredit && state.paidNow < bill.total) Text("বাকি থাকবে: ${formatTaka(bill.total - state.paidNow)}", style = MaterialTheme.typography.titleMedium, color = BsColors.Danger)
        SwitchRow("বাকিতে", "বাকি টাকা কাস্টমারের খাতায় উঠবে", form.onCredit) { on -> viewModel.onBill { it.copy(onCredit = on) } }
        if (form.onCredit) BsDropdownField(
            selected = form.customer, options = state.customers,
            optionLabel = { c -> listOfNotNull(c.name, c.phone).joinToString(" · ") },
            onSelect = { c -> viewModel.onBill { it.copy(customer = c) } }, label = "কাস্টমার"
        )
        state.billProblem?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = BsColors.Danger) }
        BsPrimaryButton("টাকা নিয়েছি", viewModel::pay, Modifier.fillMaxWidth(), enabled = state.billProblem == null, loading = state.isWorking)
    }
}
