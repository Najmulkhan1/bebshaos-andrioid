package com.bebshaos.app.ui.metalrate

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.ui.product.WeightInput
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDivider
import com.bebshaos.app.ui.theme.BsDropdownField
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsSegmented
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTopBar
import com.bebshaos.app.ui.theme.BsType
import com.bebshaos.app.util.Jewellery
import java.math.BigDecimal
import java.math.RoundingMode

@Composable
fun MetalRateScreen(viewModel: MetalRateViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = { BsTopBar(title = "সোনা-রুপার রেট", onBack = onNavigateBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = BsColors.Canvas
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BsCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("আজকের রেট", style = MaterialTheme.typography.titleMedium, color = BsColors.Ink)
                    val stale = Jewellery.isStale(state.rates)
                    Text(
                        when {
                            state.isLoading && state.rates.isEmpty() -> "রেট আনা হচ্ছে…"
                            state.rates.isEmpty() -> "যে ক্যারেট বিক্রি করেন শুধু সেগুলোর রেট দিন।"
                            stale -> "আজ এখনো রেট সেভ করা হয়নি। রেট না বদলালেও একবার সেভ করুন।"
                            else -> "আজকের রেট সেভ করা আছে।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (stale && state.rates.isNotEmpty()) BsColors.Warning else BsColors.InkMuted
                    )
                    BsSegmented(
                        options = listOf("প্রতি ভরি", "প্রতি গ্রাম"),
                        selectedIndex = if (state.perGram) 1 else 0,
                        onSelect = { viewModel.setPerGram(it == 1) }
                    )
                    Jewellery.metals.forEach { (metal, metalLabel) ->
                        Text(metalLabel, style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
                        Jewellery.purities.forEach { (purity, purityLabel) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    purityLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BsColors.InkSecondary,
                                    modifier = Modifier.width(96.dp)
                                )
                                BsTextField(
                                    value = state.textFor(metal, purity),
                                    onValueChange = { viewModel.onRateChange(metal, purity, it) },
                                    placeholder = "0",
                                    prefix = "৳ ",
                                    enabled = !state.isSaving,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    Text(
                        "বাজুসের ঘোষিত রেটে ভ্যাট ধরা থাকে। ওই রেট দিলে বিলে আলাদা ভ্যাট যোগ করবেন না।",
                        style = MaterialTheme.typography.bodySmall,
                        color = BsColors.InkMuted
                    )
                    BsPrimaryButton(
                        text = "রেট সেভ করুন",
                        onClick = viewModel::save,
                        loading = state.isSaving,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (state.rates.isNotEmpty()) {
                RateCalculator(state.rates)
                WeightPriceTable(state.rates)
            }
        }
    }
}

/** What a weight is worth, for a sale or for buying old gold. Nothing is saved. */
@Composable
private fun RateCalculator(rates: List<MetalRate>) {
    var picked by remember { mutableStateOf<Pair<String, String>?>(null) }
    var grams by remember { mutableStateOf("") }
    var deduction by remember { mutableStateOf("") }
    val rate = rates.firstOrNull { (it.metal to it.purity) == picked } ?: rates.first()
    val percent = (Jewellery.number(deduction) ?: BigDecimal.ZERO).max(BigDecimal.ZERO).min(BigDecimal(100))
    val value = Jewellery.price(
        Jewellery.number(grams) ?: BigDecimal.ZERO, rate.rate, null, BigDecimal.ZERO, BigDecimal.ZERO
    ).metalValue
    val result = value.multiply(BigDecimal(100).subtract(percent)).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)

    BsCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("দাম হিসাব", style = MaterialTheme.typography.titleMedium, color = BsColors.Ink)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "বিক্রি" to 0,
                    "পুরাতন বদল (−৯%)" to Jewellery.OLD_GOLD_EXCHANGE_PERCENT,
                    "পুরাতন কেনা (−১৫%)" to Jewellery.OLD_GOLD_BUY_PERCENT
                ).forEach { (label, value) ->
                    BsChip(
                        label = label,
                        selected = percent.compareTo(BigDecimal(value)) == 0,
                        onClick = { deduction = if (value == 0) "" else value.toString() }
                    )
                }
            }
            BsDropdownField(
                selected = rate,
                options = rates,
                optionLabel = { Jewellery.metalLabel(it.metal, it.purity) },
                onSelect = { picked = it.metal to it.purity },
                label = "ক্যারেট"
            )
            WeightInput(grams, { grams = it })
            BsTextField(
                value = deduction,
                onValueChange = { deduction = it },
                label = "কর্তন % (পুরাতন সোনা)",
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (percent.signum() > 0) "${Jewellery.plain(percent)}% কর্তনের পর" else "মজুরি ছাড়া দাম",
                    style = MaterialTheme.typography.bodyMedium,
                    color = BsColors.InkMuted,
                    modifier = Modifier.weight(1f)
                )
                Text("৳ ${result.toPlainString()}", style = BsType.Amount, color = BsColors.Ink)
            }
            if (percent.signum() > 0) {
                Text(
                    "সোনায় বাজুসের নিয়ম (২২ নভেম্বর ২০২৬ থেকে): বদলে ৯%, কেনায় ১৫% বাদ। মজুরি ও পাথরের দাম ধরা যাবে না। নিয়ম বদলালে ঘরে নতুন % লিখুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = BsColors.InkMuted
                )
            }
        }
    }
}

/** What 1 point, roti, ana… costs at the chosen rate. */
@Composable
private fun WeightPriceTable(rates: List<MetalRate>) {
    var picked by remember { mutableStateOf<Pair<String, String>?>(null) }
    val rate = rates.firstOrNull { (it.metal to it.purity) == picked } ?: rates.first()
    BsCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("কোন ওজনের কত দাম", style = MaterialTheme.typography.titleMedium, color = BsColors.Ink)
            Text(
                "১ ভরি = ১৬ আনা = ৯৬ রতি = ৯৬০ পয়েন্ট = ১১.৬৬৪ গ্রাম। দাম মজুরি ছাড়া।",
                style = MaterialTheme.typography.bodySmall,
                color = BsColors.InkMuted
            )
            BsDropdownField(
                selected = rate,
                options = rates,
                optionLabel = { Jewellery.metalLabel(it.metal, it.purity) },
                onSelect = { picked = it.metal to it.purity },
                label = "ক্যারেট"
            )
            val rows = Jewellery.weightSteps.map { (points, name, equals) ->
                Triple(name, equals, Jewellery.pointsPrice(points, rate.rate))
            } + Triple("১ গ্রাম", "", Jewellery.price(BigDecimal.ONE, rate.rate, null, BigDecimal.ZERO, BigDecimal.ZERO).metalValue)
            rows.forEach { (name, equals, price) ->
                BsDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
                        if (equals.isNotEmpty()) {
                            Text("= $equals", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
                        }
                    }
                    Text("৳ ${price.toPlainString()}", style = BsType.Amount, color = BsColors.Ink)
                }
            }
        }
    }
}
