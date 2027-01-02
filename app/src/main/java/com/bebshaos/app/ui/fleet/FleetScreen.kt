package com.bebshaos.app.ui.fleet

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.Fleet
import com.bebshaos.app.domain.model.FleetEntries
import com.bebshaos.app.domain.model.FleetLimits
import com.bebshaos.app.domain.model.FleetVehicle
import com.bebshaos.app.ui.components.ChoiceChips
import com.bebshaos.app.ui.components.ConfirmActionDialog
import com.bebshaos.app.ui.components.FormField
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDivider
import com.bebshaos.app.ui.theme.BsDropdownField
import com.bebshaos.app.ui.theme.BsHeroCard
import com.bebshaos.app.ui.theme.BsHeroFigure
import com.bebshaos.app.ui.theme.BsListRow
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsSecondaryButton
import com.bebshaos.app.ui.theme.BsSpacing
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsType
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

private val MONTHS = listOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
private fun taka(value: Double?) = formatTaka(BigDecimal.valueOf(value ?: 0.0))
private fun showDay(date: LocalDate) = "%02d-%02d-%d".format(date.dayOfMonth, date.monthValue, date.year)

@Composable
fun FleetScreen(viewModel: FleetViewModel, onNavigateBack: () -> Unit, onUpgrade: () -> Unit = {}) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val back: () -> Unit = { if (!viewModel.back()) onNavigateBack() }
    BackHandler(enabled = state.hasForm || state.selectedId != null, onBack = back)

    val title = when {
        state.vehicleForm != null -> if (state.vehicleForm?.id == null) "নতুন গাড়ি" else "গাড়ির তথ্য"
        state.tripForm != null -> "আয় লিখুন"
        state.costForm != null -> "খরচ লিখুন"
        else -> state.selected?.plate ?: "গাড়ির হিসাব"
    }
    ManageScaffold(
        title = title, onNavigateBack = back, message = state.message, onMessageShown = viewModel::consumeMessage,
        actions = {
            if (!state.hasForm && state.selectedId == null) {
                IconButton(onClick = viewModel::openNewVehicle, enabled = state.limits?.vehicles?.isFull != true) { Icon(Icons.Outlined.Add, contentDescription = "গাড়ি যোগ করুন") }
            }
        }
    ) { padding ->
        val vehicleForm = state.vehicleForm
        val tripForm = state.tripForm
        val costForm = state.costForm
        val selected = state.selected
        when {
            vehicleForm != null -> VehicleFormView(vehicleForm, state.isWorking, padding, viewModel::editVehicle, viewModel::saveVehicle)
            tripForm != null -> TripFormView(tripForm, state, padding, viewModel::editTrip, viewModel::saveTrip)
            costForm != null -> CostFormView(costForm, state.isWorking, padding, viewModel::editCost, viewModel::saveCost)
            selected != null -> VehicleView(selected, state, padding, viewModel, onUpgrade)
            else -> VehicleList(state, padding, viewModel, onUpgrade)
        }
    }
}

@Composable
private fun Page(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(BsSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(BsSpacing.md),
        content = content
    )
}

@Composable
private fun MonthBar(month: YearMonth, onChange: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onChange(-1) }) { Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "আগের মাস") }
        Text("${MONTHS[month.monthValue - 1]} ${month.year}", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        IconButton(onClick = { onChange(1) }, enabled = month < YearMonth.now()) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "পরের মাস")
        }
    }
}

@Composable
private fun ProfitCard(income: Double, cost: Double, profit: Double) {
    BsHeroCard {
        Text("এই মাসের লাভ", style = MaterialTheme.typography.bodySmall, color = BsColors.OnInkMuted)
        Text(taka(profit), style = BsType.AmountLarge, color = BsColors.OnInk)
        Row(Modifier.fillMaxWidth()) {
            BsHeroFigure("আয়", taka(income), Modifier.weight(1f))
            BsHeroFigure("খরচ", taka(cost), Modifier.weight(1f))
        }
    }
}

/** How much of the plan is used, and the way to a bigger one when something has run out. */
@Composable
private fun PlanLimitsCard(limits: FleetLimits, onUpgrade: () -> Unit) {
    val usage = "আপনার প্ল্যানে: চালু গাড়ি ${limits.vehicles} · এই মাসের বিল ${limits.bills}"
    if (!limits.vehicles.isFull && !limits.bills.isFull) {
        Text(usage, style = MaterialTheme.typography.bodySmall, color = BsColors.InkSecondary)
        return
    }
    BsCard(Modifier.fillMaxWidth(), borderColor = BsColors.Warning) {
        Text(usage, style = MaterialTheme.typography.bodySmall, color = BsColors.InkSecondary)
        if (limits.vehicles.isFull) Text("আর গাড়ি যোগ করা যাবে না। কোনো গাড়ি বন্ধ করলে জায়গা খালি হবে।", style = MaterialTheme.typography.bodyMedium)
        if (limits.bills.isFull) Text("এই মাসে আর আয় লেখা যাবে না। খরচ লেখা যাবে।", style = MaterialTheme.typography.bodyMedium)
        BsTextButton("প্ল্যান আপগ্রেড করুন", onUpgrade)
    }
}

@Composable
private fun VehicleList(state: FleetUiState, padding: PaddingValues, viewModel: FleetViewModel, onUpgrade: () -> Unit) {
    if (!state.isLoading && state.error == null && state.vehicles.isEmpty()) {
        Page(padding) {
            BsCard(Modifier.fillMaxWidth()) {
                Text("এখনো কোনো গাড়ি নেই", style = MaterialTheme.typography.titleMedium)
                Text(
                    "ট্রাক, বাস, কার, সিএনজি, যে গাড়িই হোক, যোগ করলে তার আয়-খরচ এখানে দেখাবে।",
                    Modifier.padding(vertical = BsSpacing.sm), color = BsColors.InkSecondary, style = MaterialTheme.typography.bodyMedium
                )
                BsPrimaryButton("গাড়ি যোগ করুন", viewModel::openNewVehicle, Modifier.fillMaxWidth())
            }
        }
        return
    }
    ScreenStateBox(state.isLoading, state.error, state.vehicles.isEmpty(), "কোনো গাড়ি নেই", padding, viewModel::refresh) {
        Page(PaddingValues()) {
            state.limits?.let { PlanLimitsCard(it, onUpgrade) }
            MonthBar(state.month, viewModel::changeMonth)
            state.summary?.let { ProfitCard(it.income, it.cost, it.profit) }
            val alerts = state.vehicles.flatMap { v -> v.alerts().map { v to it } }
            if (alerts.isNotEmpty()) {
                BsCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues()) {
                    alerts.forEachIndexed { i, (vehicle, alert) ->
                        if (i > 0) BsDivider()
                        BsListRow(
                            alert.text, subtitle = vehicle.plate, leadingIcon = Icons.Outlined.WarningAmber,
                            leadingTone = if (alert.late) BsTone.Danger else BsTone.Warning, onClick = { viewModel.select(vehicle) }
                        )
                    }
                }
            }
            BsCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues()) {
                state.vehicles.forEachIndexed { i, v ->
                    val row = state.summary?.vehicles?.firstOrNull { it.vehicleId == v.id }
                    if (i > 0) BsDivider()
                    BsListRow(
                        v.plate,
                        subtitle = listOfNotNull(Fleet.label(Fleet.vehicleTypes, v.type), v.driverName, "বন্ধ".takeIf { !v.isActive }).joinToString(" · "),
                        leadingIcon = Icons.Outlined.LocalShipping,
                        trailingText = state.summary?.let { taka(row?.profit) }, trailingCaption = state.summary?.let { "লাভ" },
                        trailingColor = if ((row?.profit ?: 0.0) < 0) BsColors.Danger else BsColors.Ink,
                        onClick = { viewModel.select(v) }
                    )
                }
            }
        }
    }
}

private data class EntryRow(val id: String, val isTrip: Boolean, val date: String, val title: String, val detail: String, val amount: BigDecimal, val due: BigDecimal)

private fun rows(entries: FleetEntries): List<EntryRow> = (
    entries.trips.map { t ->
        val amount = t.amount.toBigDecimal()
        EntryRow(
            t.id, true, t.tripDate.take(10), listOfNotNull(t.fromPlace, t.toPlace).joinToString(" → ").ifEmpty { Fleet.label(Fleet.tripKinds, t.kind) },
            listOfNotNull(t.customer?.name, t.note).joinToString(" · "), amount, amount - t.paidAmount.toBigDecimal()
        )
    } + entries.costs.map { c ->
        val litres = c.litres?.let { "${it.toBigDecimal().stripTrailingZeros().toPlainString()} লিটার" }
        EntryRow(
            c.id, false, c.costDate.take(10), Fleet.label(Fleet.costTypes, c.type),
            listOfNotNull(litres, c.odometer?.let { "$it কিমি" }, c.expense.note).joinToString(" · "), c.expense.amount.toBigDecimal(), BigDecimal.ZERO
        )
    }
).sortedByDescending { it.date }

@Composable
private fun VehicleView(vehicle: FleetVehicle, state: FleetUiState, padding: PaddingValues, viewModel: FleetViewModel, onUpgrade: () -> Unit) {
    val context = LocalContext.current
    var cancelling by remember { mutableStateOf<EntryRow?>(null) }
    Page(padding) {
        BsCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        listOfNotNull(Fleet.label(Fleet.vehicleTypes, vehicle.type), vehicle.model, vehicle.odometer?.let { "$it কিমি" }).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium, color = BsColors.InkSecondary
                    )
                    vehicle.driverName?.let { Text("ড্রাইভার: $it", style = MaterialTheme.typography.titleSmall) }
                    vehicle.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted) }
                }
                vehicle.driverPhone?.let { phone ->
                    IconButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))) } }) {
                        Icon(Icons.Outlined.Phone, contentDescription = "ড্রাইভারকে কল করুন", tint = BsColors.Brand)
                    }
                }
            }
            vehicle.alerts().forEach {
                Text(it.text, style = MaterialTheme.typography.bodySmall, color = if (it.late) BsColors.Danger else BsColors.Warning)
            }
        }
        val billsFull = state.limits?.bills?.isFull == true
        if (billsFull) state.limits?.let { PlanLimitsCard(it, onUpgrade) }
        if (vehicle.isActive) {
            Row(horizontalArrangement = Arrangement.spacedBy(BsSpacing.sm)) {
                BsPrimaryButton("আয় লিখুন", viewModel::openTrip, Modifier.weight(1f), enabled = !billsFull)
                BsSecondaryButton("খরচ লিখুন", viewModel::openCost, Modifier.weight(1f))
            }
        }
        MonthBar(state.month, viewModel::changeMonth)
        state.summary?.let { s ->
            val row = s.vehicles.firstOrNull { it.vehicleId == vehicle.id }
            ProfitCard(row?.income ?: 0.0, row?.cost ?: 0.0, row?.profit ?: 0.0)
        }
        state.entries?.let { entries ->
            val list = rows(entries)
            if (list.isEmpty()) {
                Text("এই মাসে কোনো হিসাব নেই", Modifier.fillMaxWidth().padding(BsSpacing.lg), color = BsColors.InkMuted, textAlign = TextAlign.Center)
            } else BsCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues()) {
                list.forEachIndexed { i, e ->
                    if (i > 0) BsDivider()
                    BsListRow(
                        e.title, subtitle = listOf(showDay(LocalDate.parse(e.date)), e.detail).filter { it.isNotEmpty() }.joinToString(" · "),
                        trailingText = (if (e.isTrip) "+ " else "− ") + formatTaka(e.amount), trailingColor = if (e.isTrip) BsColors.Success else BsColors.Danger,
                        trailingCaption = if (e.due.signum() > 0) "বাকি রাখা ${formatTaka(e.due)}" else null,
                        trailing = {
                            IconButton(onClick = { cancelling = e }, enabled = !state.isWorking) {
                                Icon(Icons.Outlined.Close, contentDescription = "${e.title}: বাতিল করুন", tint = BsColors.InkMuted)
                            }
                        }
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(BsSpacing.sm)) {
            BsSecondaryButton("তথ্য বদলান", viewModel::openEditVehicle, Modifier.weight(1f))
            BsTextButton(if (vehicle.isActive) "গাড়ি বন্ধ করুন" else "আবার চালু করুন", viewModel::toggleArchived, Modifier.weight(1f), enabled = !state.isWorking)
        }
    }
    cancelling?.let { e ->
        ConfirmActionDialog(
            title = "এই হিসাব বাতিল করবেন?", message = "${e.title}, ${formatTaka(e.amount)}। খাতা ও লাভ-ক্ষতি থেকেও বাদ যাবে।", confirmLabel = "বাতিল করুন",
            onConfirm = {
                cancelling = null
                viewModel.cancelEntry(e.id, e.isTrip)
            },
            onDismiss = { cancelling = null }
        )
    }
}

// ─── Forms ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateField(label: String, date: LocalDate?, onChange: (LocalDate?) -> Unit, clearable: Boolean = false) {
    var open by remember { mutableStateOf(false) }
    BsCard(Modifier.fillMaxWidth(), onClick = { open = true }, contentPadding = PaddingValues(horizontal = BsSpacing.lg, vertical = BsSpacing.sm), borderColor = BsColors.BorderStrong) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodySmall, color = BsColors.InkSecondary)
                Text(date?.let(::showDay) ?: "তারিখ দিন", style = MaterialTheme.typography.bodyLarge, color = if (date == null) BsColors.InkMuted else BsColors.Ink)
            }
            if (clearable && date != null) IconButton(onClick = { onChange(null) }) { Icon(Icons.Outlined.Close, contentDescription = "$label মুছুন") }
            else Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = BsColors.InkMuted)
        }
    }
    if (open) {
        // The picker counts days in UTC
        val picker = rememberDatePickerState(initialSelectedDateMillis = (date ?: LocalDate.now()).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                BsTextButton("ঠিক আছে", {
                    picker.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
                    open = false
                })
            },
            dismissButton = { BsTextButton("না", { open = false }) }
        ) { DatePicker(picker) }
    }
}

@Composable
private fun Choice(label: String, options: List<Pair<String, String>>, value: String, onChange: (String) -> Unit) {
    BsDropdownField(options.firstOrNull { it.first == value }, options, { it.second }, { onChange(it.first) }, Modifier.fillMaxWidth(), label = label)
}

@Composable
private fun VehicleFormView(f: VehicleForm, working: Boolean, padding: PaddingValues, edit: (VehicleForm) -> Unit, save: () -> Unit) = Page(padding) {
    Choice("গাড়ির ধরন", Fleet.vehicleTypes, f.type) { edit(f.copy(type = it)) }
    FormField(f.plate, { edit(f.copy(plate = it.take(40))) }, "গাড়ির নম্বর (ঢাকা মেট্রো-ট ১১-২২৩৩)")
    FormField(f.driverName, { edit(f.copy(driverName = it.take(120))) }, "ড্রাইভারের নাম")
    FormField(f.driverPhone, { edit(f.copy(driverPhone = it.take(30))) }, "ড্রাইভারের ফোন", numeric = true)
    FormField(f.model, { edit(f.copy(model = it.take(80))) }, "মডেল")
    FormField(f.odometer, { edit(f.copy(odometer = it.take(7))) }, "এখন মিটারে কত কিমি", numeric = true)
    FormField(f.nextServiceKm, { edit(f.copy(nextServiceKm = it.take(7))) }, "কত কিমি-তে সার্ভিসিং", numeric = true)
    Text("কাগজের মেয়াদ কবে শেষ", style = MaterialTheme.typography.titleSmall)
    DateField("ফিটনেস", f.fitness, { edit(f.copy(fitness = it)) }, clearable = true)
    DateField("ট্যাক্স টোকেন", f.taxToken, { edit(f.copy(taxToken = it)) }, clearable = true)
    DateField("ইন্স্যুরেন্স", f.insurance, { edit(f.copy(insurance = it)) }, clearable = true)
    DateField("রুট পারমিট", f.routePermit, { edit(f.copy(routePermit = it)) }, clearable = true)
    FormField(f.note, { edit(f.copy(note = it.take(500))) }, "নোট")
    BsPrimaryButton("সেভ করুন", save, Modifier.fillMaxWidth(), enabled = f.plate.isNotBlank(), loading = working)
}

@Composable
private fun TripFormView(f: TripForm, state: FleetUiState, padding: PaddingValues, edit: (TripForm) -> Unit, save: () -> Unit) = Page(padding) {
    ChoiceChips(Fleet.tripKinds, Fleet.tripKinds.firstOrNull { it.first == f.kind }, { it.second }, { edit(f.copy(kind = it.first)) })
    DateField("তারিখ", f.date, { if (it != null) edit(f.copy(date = it)) })
    if (f.kind != "DAILY") {
        FormField(f.from, { edit(f.copy(from = it.take(120))) }, "কোথা থেকে")
        FormField(f.to, { edit(f.copy(to = it.take(120))) }, "কোথায়")
    }
    FormField(f.amount, { edit(f.copy(amount = it)) }, if (f.kind == "DAILY") "জমা কত" else "মোট ভাড়া", numeric = true)
    FormField(f.paid ?: f.amount, { edit(f.copy(paid = it)) }, "এখন কত পেলেন", numeric = true)
    Choice("কীভাবে পেলেন", Fleet.payMethods, f.method) { edit(f.copy(method = it)) }
    BsDropdownField(
        f.customer, state.customers, { c -> c.name + c.phone?.let { " ($it)" }.orEmpty() }, { edit(f.copy(customer = it)) }, Modifier.fillMaxWidth(),
        label = "গ্রাহক (বাকি থাকলে লাগবে)", helper = if (state.customers.isEmpty()) "আগে গ্রাহক তালিকায় নাম যোগ করুন" else null, enabled = state.customers.isNotEmpty()
    )
    FormField(f.note, { edit(f.copy(note = it.take(300))) }, "নোট")
    when {
        f.problem != null -> Text(f.problem!!, color = BsColors.Danger, style = MaterialTheme.typography.bodyMedium)
        f.due.signum() > 0 -> Text("${formatTaka(f.due)} বাকি গ্রাহকের খাতায় যোগ হবে।", color = BsColors.Warning, style = MaterialTheme.typography.bodyMedium)
    }
    BsPrimaryButton("আয় সেভ করুন", save, Modifier.fillMaxWidth(), enabled = f.canSave, loading = state.isWorking)
}

@Composable
private fun CostFormView(f: CostForm, working: Boolean, padding: PaddingValues, edit: (CostForm) -> Unit, save: () -> Unit) = Page(padding) {
    Choice("কিসের খরচ", Fleet.costTypes, f.type) { edit(f.copy(type = it)) }
    DateField("তারিখ", f.date, { if (it != null) edit(f.copy(date = it)) })
    FormField(f.amount, { edit(f.copy(amount = it)) }, "কত টাকা", numeric = true)
    if (f.type == "FUEL") FormField(f.litres, { edit(f.copy(litres = it)) }, "কত লিটার (ঐচ্ছিক)", numeric = true)
    FormField(f.odometer, { edit(f.copy(odometer = it.take(7))) }, "মিটারে কত কিমি (ঐচ্ছিক)", numeric = true)
    Choice("কীভাবে দিলেন", Fleet.payMethods, f.method) { edit(f.copy(method = it)) }
    FormField(f.note, { edit(f.copy(note = it.take(300))) }, "নোট")
    BsPrimaryButton("খরচ সেভ করুন", save, Modifier.fillMaxWidth(), enabled = f.canSave, loading = working)
}
