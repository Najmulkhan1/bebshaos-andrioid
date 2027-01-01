package com.bebshaos.app.ui.shoptype

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.FuelNozzle
import com.bebshaos.app.domain.model.FuelShift
import com.bebshaos.app.domain.model.FuelStation
import com.bebshaos.app.domain.model.FuelTank
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.ui.components.ConfirmActionDialog
import com.bebshaos.app.ui.components.LabelValueRow
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDivider
import com.bebshaos.app.ui.theme.BsDropdownField
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsSecondaryButton
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.util.DisplayDates
import java.math.BigDecimal

private fun amountOf(text: String?): BigDecimal = text?.toBigDecimalOrNull() ?: BigDecimal.ZERO

@Composable
fun FuelScreen(viewModel: FuelViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var settingUp by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = settingUp) { settingUp = false }
    val station = state.station

    ManageScaffold(
        title = if (settingUp) "ট্যাংক ও নজল" else "ফুয়েল শিফট",
        onNavigateBack = { if (settingUp) settingUp = false else onNavigateBack() },
        message = state.message,
        onMessageShown = viewModel::consumeMessage,
        // Tanks and meters can't change while a shift runs
        actions = { if (!settingUp && station != null && station.shift == null) BsTextButton("ট্যাংক ও নজল", { settingUp = true }) }
    ) { padding ->
        ScreenStateBox(
            isLoading = state.isLoading,
            errorMessage = state.error,
            isEmpty = station == null,
            emptyMessage = "স্টেশনের তথ্য পাওয়া যায়নি",
            padding = padding,
            onRetry = viewModel::reload
        ) {
            if (station == null) return@ScreenStateBox
            Column(
                modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (settingUp) {
                    SetupSections(state, station, viewModel)
                } else {
                    if (state.branches.size > 1) BsDropdownField(state.branch, state.branches, { it.name }, viewModel::selectBranch, label = "শাখা")
                    state.error?.let { Text(it, color = BsColors.Danger) }
                    val shift = station.shift
                    if (shift == null) OpenShiftSection(state, viewModel) { settingUp = true }
                    else {
                        ShiftSection(state, shift, viewModel)
                        CreditSection(state, viewModel)
                    }
                    if (station.tanks.isNotEmpty()) TankSection(state, station, viewModel)
                    HistorySections(state)
                }
            }
        }
    }
}

@Composable
private fun OpenShiftSection(state: FuelUiState, viewModel: FuelViewModel, onSetup: () -> Unit) = SectionCard(title = "নতুন শিফট") {
    if (!state.isReady) {
        Text("শিফট শুরুর আগে ট্যাংক ও নজল যোগ করুন।", style = MaterialTheme.typography.bodyMedium, color = BsColors.InkSecondary)
        BsPrimaryButton("ট্যাংক ও নজল যোগ করুন", onSetup, Modifier.fillMaxWidth())
        return@SectionCard
    }
    Text("প্রতিটি নজল আগের শেষ রিডিং আর আজকের দাম দিয়ে শুরু হবে।", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
    BsTextField(state.attendant, { v -> viewModel.change { it.copy(attendant = v.take(80)) } }, label = "কর্মীর নাম", placeholder = "ঐচ্ছিক")
    BsPrimaryButton("শিফট শুরু করুন", viewModel::openShift, Modifier.fillMaxWidth(), loading = state.isWorking)
}

@Composable
private fun ShiftSection(state: FuelUiState, shift: FuelShift, viewModel: FuelViewModel) {
    var confirming by remember { mutableStateOf(false) }
    val form = state.close
    fun edit(change: (CloseForm) -> CloseForm) = viewModel.change { it.copy(close = change(it.close)) }

    SectionCard(title = "চলতি শিফট") {
        Text(
            listOfNotNull(shift.attendant, DisplayDates.receiptDateTime(shift.openedAt)).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted
        )
        shift.readings.forEach { r ->
            val id = r.nozzleId ?: return@forEach
            val closing = form.closing[id].orEmpty()
            BsDivider()
            Text("${r.nozzleName} · ${r.productName}", style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
            Text(
                "শুরুর রিডিং ${com.bebshaos.app.util.Jewellery.plain(r.openingLitres)} · ${formatTaka(amountOf(r.unitPrice))} / লিটার",
                style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                NumberField(
                    closing, { v -> edit { it.copy(closing = it.closing + (id to v)) } }, "শেষ রিডিং", Modifier.weight(1.6f), placeholder = "",
                    error = if (typedNumber(closing)?.let { it < r.openingLitres } == true) "শুরুর রিডিংয়ের কম" else null
                )
                NumberField(form.test[id].orEmpty(), { v -> edit { it.copy(test = it.test + (id to v)) } }, "টেস্ট লিটার", Modifier.weight(1f))
            }
        }
        BsDivider()
        state.fuelLines.forEach { line ->
            LabelValueRow(
                "${line.name}: ${litres(line.pumped)}" + if (line.billed.signum() > 0) " (আগে বিল ${litres(line.billed)})" else "",
                formatTaka(line.amount)
            )
        }
        LabelValueRow("নগদ থাকার কথা", formatTaka(state.expectedCash), bold = true)
        NumberField(form.cash, { v -> edit { it.copy(cash = v) } }, "গুনে পাওয়া নগদ", placeholder = "")
        val gap = typedNumber(form.cash, 2)?.minus(state.expectedCash)
        if (state.readingsComplete && gap != null && gap.signum() != 0) {
            LabelValueRow(if (gap.signum() < 0) "কম" else "বেশি", formatTaka(gap.abs()), if (gap.signum() < 0) BsColors.Danger else BsColors.Warning, bold = true)
        }
        BsTextField(form.note, { v -> edit { it.copy(note = v.take(300)) } }, label = "নোট", placeholder = "ঐচ্ছিক")
        BsPrimaryButton("শিফট বন্ধ করুন", { confirming = true }, Modifier.fillMaxWidth(), enabled = state.readingsComplete, loading = state.isWorking)
    }
    if (confirming) AlertDialog(
        onDismissRequest = { confirming = false },
        title = { Text("শিফট বন্ধ করবেন?") },
        text = { Text("${formatTaka(state.expectedCash)} নগদ বিক্রি উঠবে আর স্টক কমবে। বন্ধ করার পর রিডিং বদলানো যাবে না।") },
        confirmButton = { TextButton(onClick = { confirming = false; viewModel.closeShift() }) { Text("বন্ধ করুন") } },
        dismissButton = { TextButton(onClick = { confirming = false }) { Text("না") } }
    )
}

@Composable
private fun CreditSection(state: FuelUiState, viewModel: FuelViewModel) = SectionCard(title = "বাকিতে তেল") {
    val form = state.credit
    fun edit(change: (CreditForm) -> CreditForm) = viewModel.change { it.copy(credit = change(it.credit)) }
    Text("গ্রাহকের খাতায় উঠবে, আর শিফটের নগদ থেকে বাদ যাবে।", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
    BsDropdownField(
        form.customer, state.customers, { c -> listOfNotNull(c.name, c.phone).joinToString(" · ") }, { c -> edit { it.copy(customer = c) } },
        label = "গ্রাহক", placeholder = if (state.customers.isEmpty()) "আগে গ্রাহক যোগ করুন" else "গ্রাহক বাছুন"
    )
    if (state.fuelLines.size > 1) BsDropdownField(state.creditLine, state.fuelLines, { it.name }, { l -> edit { it.copy(productId = l.productId) } }, label = "তেল")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(form.litres, { v -> edit { it.copy(litres = v) } }, "লিটার", Modifier.weight(1f))
        BsTextField(form.vehicle, { v -> edit { it.copy(vehicle = v.take(100)) } }, Modifier.weight(1.4f), label = "গাড়ির নম্বর", placeholder = "ঐচ্ছিক")
    }
    val amount = state.creditLitres?.let { l -> state.creditLine?.unitPrice?.multiply(l) }
    BsSecondaryButton(
        if (amount != null) "${formatTaka(amount)} বাকি লিখুন" else "বাকি লিখুন", viewModel::billOnCredit, Modifier.fillMaxWidth(),
        enabled = amount != null && form.customer != null, loading = state.isWorking
    )
}

@Composable
private fun TankSection(state: FuelUiState, station: FuelStation, viewModel: FuelViewModel) = SectionCard(title = "ট্যাংক ও স্টক") {
    station.tanks.distinctBy { it.productId }.forEach { LabelValueRow("${it.product.name} স্টক", litres(amountOf(it.product.stock)), bold = true) }
    if (station.shift != null) {
        Text("শিফট বন্ধ হলে স্টক কমবে, তখন ডিপ মাপ নেওয়া যাবে।", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
        return@SectionCard
    }
    Text("ডিপ দিয়ে মেপে খাতার স্টকের সাথে মেলান। এক তেলের সব ট্যাংক একসাথে মাপুন।", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
    station.tanks.forEach { tank ->
        NumberField(
            state.dipText[tank.id].orEmpty(), { v -> viewModel.change { it.copy(dipText = it.dipText + (tank.id to v)) } },
            "${tank.name} (${tank.product.name}), ডিপ লিটার", placeholder = "ধরে ${com.bebshaos.app.util.Jewellery.plain(amountOf(tank.capacity))}"
        )
    }
    BsSecondaryButton("মাপ জমা দিন", viewModel::saveDips, Modifier.fillMaxWidth(), enabled = state.dipText.values.any { it.isNotBlank() }, loading = state.isWorking)
}

@Composable
private fun HistorySections(state: FuelUiState) {
    if (state.shifts.isNotEmpty()) SectionCard(title = "আগের শিফট") {
        state.shifts.take(20).forEachIndexed { i, s ->
            if (i > 0) BsDivider()
            LabelValueRow(DisplayDates.receiptDateTime(s.openedAt).orEmpty(), formatTaka(amountOf(s.expectedCash)), bold = true)
            Text(
                s.readings.joinToString(" · ") { "${it.nozzleName}: ${litres(it.litres)}" },
                style = MaterialTheme.typography.bodySmall, color = BsColors.InkSecondary
            )
            val sale = s.sale?.let { it.saleNumber + if (it.status == "CANCELLED") " (বাতিল)" else "" }
            listOfNotNull(s.attendant, sale, s.note).takeIf { it.isNotEmpty() }?.let {
                Text(it.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
            }
            s.cashGap?.let { gap ->
                Text(
                    when { gap.signum() == 0 -> "নগদ মিলেছে"; gap.signum() < 0 -> "${formatTaka(gap.abs())} কম"; else -> "${formatTaka(gap)} বেশি" },
                    style = MaterialTheme.typography.bodySmall, color = if (gap.signum() < 0) BsColors.Danger else BsColors.Success
                )
            }
        }
    }
    if (state.dips.isNotEmpty()) SectionCard(title = "ডিপ মাপের ইতিহাস") {
        state.dips.take(20).forEachIndexed { i, d ->
            if (i > 0) BsDivider()
            val diff = d.difference
            LabelValueRow(
                "${d.productName} · ${DisplayDates.receiptDateTime(d.createdAt)}",
                if (diff.signum() == 0) "মিলেছে" else litres(diff.abs()) + if (diff.signum() < 0) " কম" else " বেশি",
                if (diff.signum() < 0) BsColors.Danger else BsColors.Ink
            )
            Text("মাপে ${litres(amountOf(d.measured))} · খাতায় ${litres(amountOf(d.book))}", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
        }
    }
}

// ─── Tanks and nozzles ───────────────────────────────────────────────────────

@Composable
private fun SetupSections(state: FuelUiState, station: FuelStation, viewModel: FuelViewModel) {
    var removingTank by remember { mutableStateOf<FuelTank?>(null) }
    var removingNozzle by remember { mutableStateOf<FuelNozzle?>(null) }
    var correcting by remember { mutableStateOf<FuelNozzle?>(null) }

    station.tanks.forEach { tank ->
        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tank.name, style = MaterialTheme.typography.titleMedium, color = BsColors.Ink)
                    Text("${tank.product.name} · ধরে ${litres(amountOf(tank.capacity))}", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
                }
                BsTextButton("মুছুন", { removingTank = tank }, enabled = !state.isWorking, danger = true)
            }
            tank.nozzles.forEach { nozzle ->
                BsDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(nozzle.name, style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
                        Text("মিটার ${com.bebshaos.app.util.Jewellery.plain(nozzle.meterNow)}", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
                    }
                    BsTextButton("মিটার ঠিক করুন", { correcting = nozzle }, enabled = !state.isWorking)
                    BsTextButton("মুছুন", { removingNozzle = nozzle }, enabled = !state.isWorking, danger = true)
                }
            }
        }
    }
    AddTankSection(state, viewModel)
    if (station.tanks.isNotEmpty()) AddNozzleSection(state, station.tanks, viewModel)

    removingTank?.let { tank ->
        ConfirmActionDialog(
            "ট্যাংক মুছবেন?", "${tank.name} আর এর সব নজল মুছে যাবে। আগের শিফটের হিসাব থাকবে।", "মুছে ফেলুন",
            onConfirm = { viewModel.deleteTank(tank.id); removingTank = null }, onDismiss = { removingTank = null }
        )
    }
    removingNozzle?.let { nozzle ->
        ConfirmActionDialog(
            "নজল মুছবেন?", "${nozzle.name} মুছে যাবে। আগের শিফটের হিসাব থাকবে।", "মুছে ফেলুন",
            onConfirm = { viewModel.deleteNozzle(nozzle.id); removingNozzle = null }, onDismiss = { removingNozzle = null }
        )
    }
    correcting?.let { nozzle ->
        var text by remember(nozzle.id) { mutableStateOf(com.bebshaos.app.util.Jewellery.plain(nozzle.meterNow)) }
        val meter = typedNumber(text)
        AlertDialog(
            onDismissRequest = { correcting = null },
            title = { Text("${nozzle.name}: মিটার") },
            text = { NumberField(text, { text = it }, "মিটারে এখন কত", helper = "পরের শিফট এই রিডিং থেকে শুরু হবে।") },
            confirmButton = { TextButton(onClick = { viewModel.setMeter(nozzle.id, meter!!); correcting = null }, enabled = meter != null) { Text("ঠিক আছে") } },
            dismissButton = { TextButton(onClick = { correcting = null }) { Text("বাদ দিন") } }
        )
    }
}

@Composable
private fun AddTankSection(state: FuelUiState, viewModel: FuelViewModel) {
    val count = state.station?.tanks?.size ?: 0
    // Empties itself once the new tank arrives
    var name by rememberSaveable(count) { mutableStateOf("") }
    var capacity by rememberSaveable(count) { mutableStateOf("") }
    var product by remember(count) { mutableStateOf<Product?>(null) }
    val litres = typedNumber(capacity)?.takeIf { it.signum() > 0 }
    SectionCard(title = "ট্যাংক যোগ করুন") {
        if (state.products.isEmpty()) Text("আগে অকটেন, ডিজেল ইত্যাদি পণ্য হিসেবে যোগ করুন।", color = BsColors.InkSecondary)
        BsTextField(name, { name = it.take(40) }, label = "ট্যাংকের নাম", placeholder = "যেমন ট্যাংক ১")
        BsDropdownField(product, state.products, { it.name }, { product = it }, label = "কোন তেল")
        NumberField(capacity, { capacity = it }, "কত লিটার ধরে")
        BsSecondaryButton(
            "ট্যাংক যোগ করুন", { viewModel.addTank(name, product!!, litres!!) }, Modifier.fillMaxWidth(),
            enabled = name.isNotBlank() && product != null && litres != null, loading = state.isWorking
        )
    }
}

@Composable
private fun AddNozzleSection(state: FuelUiState, tanks: List<FuelTank>, viewModel: FuelViewModel) {
    val count = tanks.sumOf { it.nozzles.size }
    var name by rememberSaveable(count) { mutableStateOf("") }
    var meterText by rememberSaveable(count) { mutableStateOf("") }
    var tankId by rememberSaveable { mutableStateOf<String?>(null) }
    val tank = tanks.firstOrNull { it.id == tankId } ?: tanks.singleOrNull()
    val meter = typedNumber(meterText)
    SectionCard(title = "নজল যোগ করুন") {
        BsTextField(name, { name = it.take(40) }, label = "নজলের নাম", placeholder = "যেমন নজল ১")
        BsDropdownField(tank, tanks, { "${it.name} (${it.product.name})" }, { tankId = it.id }, label = "কোন ট্যাংকের")
        NumberField(meterText, { meterText = it }, "মিটারে এখন কত")
        BsSecondaryButton(
            "নজল যোগ করুন", { viewModel.addNozzle(tank!!.id, name, meter!!) }, Modifier.fillMaxWidth(),
            enabled = name.isNotBlank() && tank != null && meter != null, loading = state.isWorking
        )
    }
}
