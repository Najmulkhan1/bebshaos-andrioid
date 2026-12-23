package com.bebshaos.app.ui.product

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDropdownField
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsType
import com.bebshaos.app.util.BhoriWeight
import com.bebshaos.app.util.Jewellery
import java.math.BigDecimal

private val Decimal = KeyboardOptions(keyboardType = KeyboardType.Decimal)
private val Whole = KeyboardOptions(keyboardType = KeyboardType.Number)
private val NoMetal = "" to "সোনা বা রুপা নয় (নির্দিষ্ট দাম)"

/** Weight as grams or as ভরি-আনা-রতি-পয়েন্ট; typing in one fills the other. */
@Composable
fun WeightInput(grams: String, onGramsChange: (String) -> Unit, modifier: Modifier = Modifier) {
    // What was typed in the small boxes, kept as long as it still matches the gram value
    var typed by remember { mutableStateOf<BhoriWeight?>(null) }
    val current = Jewellery.number(grams) ?: BigDecimal.ZERO
    val shown = typed?.takeIf { Jewellery.bhoriToGrams(it).compareTo(current) == 0 } ?: Jewellery.gramsToBhori(current)

    fun change(next: BhoriWeight) {
        typed = next
        val g = Jewellery.bhoriToGrams(next)
        onGramsChange(if (g.signum() == 0) "" else Jewellery.plain(g))
    }

    @Composable
    fun Part(label: String, value: Int, partModifier: Modifier, set: (Int) -> BhoriWeight) = BsTextField(
        value = if (value == 0) "" else value.toString(),
        onValueChange = { text -> change(set(Jewellery.number(text.filter { it.isDigit() }.take(4))?.toInt() ?: 0)) },
        label = label,
        placeholder = "0",
        keyboardOptions = Whole,
        modifier = partModifier
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Part("ভরি", shown.bhori, Modifier.weight(1f)) { shown.copy(bhori = it) }
            Part("আনা", shown.ana, Modifier.weight(1f)) { shown.copy(ana = it) }
            Part("রতি", shown.roti, Modifier.weight(1f)) { shown.copy(roti = it) }
            Part("পয়েন্ট", shown.point, Modifier.weight(1f)) { shown.copy(point = it) }
        }
        BsTextField(
            value = grams,
            onValueChange = onGramsChange,
            label = "অথবা গ্রাম",
            placeholder = "0.000",
            keyboardOptions = Decimal
        )
    }
}

/** Metal, purity, weight and making charge. Shown for jewellery shops and for any gold/silver product. */
@Composable
fun JewelleryProductSection(
    form: JewelleryForm,
    rates: List<MetalRate>,
    onChange: ((JewelleryForm) -> JewelleryForm) -> Unit,
    modifier: Modifier = Modifier
) {
    BsCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("গহনার তথ্য", style = MaterialTheme.typography.titleMedium, color = BsColors.Ink)
            val metalOptions = Jewellery.metals + NoMetal
            BsDropdownField(
                selected = metalOptions.firstOrNull { it.first == form.metal },
                options = metalOptions,
                optionLabel = { it.second },
                onSelect = { picked -> onChange { it.copy(metal = picked.first) } },
                label = "ধাতু"
            )
            if (form.metal.isBlank()) return@Column

            BsDropdownField(
                selected = Jewellery.purities.firstOrNull { it.first == form.purity },
                options = Jewellery.purities,
                optionLabel = { it.second },
                onSelect = { picked -> onChange { it.copy(purity = picked.first) } },
                label = "ক্যারেট"
            )
            Text("ওজন (পাথর বাদে)", style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
            WeightInput(form.grams, { v -> onChange { it.copy(grams = v) } })
            BsDropdownField(
                selected = Jewellery.makingChargeTypes.firstOrNull { it.first == form.makingChargeType },
                options = Jewellery.makingChargeTypes,
                optionLabel = { it.second },
                onSelect = { picked -> onChange { it.copy(makingChargeType = picked.first) } },
                label = "মজুরির হিসাব"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BsTextField(
                    value = form.makingCharge,
                    onValueChange = { v -> onChange { it.copy(makingCharge = v) } },
                    label = "মজুরি",
                    placeholder = "0",
                    keyboardOptions = Decimal,
                    modifier = Modifier.weight(1f)
                )
                BsTextField(
                    value = form.stonePrice,
                    onValueChange = { v -> onChange { it.copy(stonePrice = v) } },
                    label = "পাথরের দাম (৳)",
                    placeholder = "0",
                    keyboardOptions = Decimal,
                    modifier = Modifier.weight(1f)
                )
            }

            val rate = Jewellery.findRate(rates, form.metal, form.purity)
            val grams = Jewellery.number(form.grams)?.takeIf { it.signum() > 0 }
            when {
                rate == null -> Text(
                    "এই ক্যারেটের রেট দেওয়া নেই। মেনু থেকে \"সোনা-রুপার রেট\" এ গিয়ে রেট দিন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = BsColors.Warning
                )
                grams == null -> Text("ওজন দিলে দাম দেখাবে।", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
                else -> {
                    val price = Jewellery.price(
                        grams, rate.rate, form.makingChargeType,
                        Jewellery.number(form.makingCharge) ?: BigDecimal.ZERO,
                        Jewellery.number(form.stonePrice) ?: BigDecimal.ZERO
                    )
                    Text("বর্তমান দাম ৳ ${price.total.toPlainString()}", style = BsType.Amount, color = BsColors.Ink)
                    Text(
                        "ধাতু ৳${price.metalValue} + মজুরি ৳${price.makingCharge} + পাথর ৳${price.stonePrice}",
                        style = MaterialTheme.typography.bodySmall,
                        color = BsColors.InkMuted
                    )
                }
            }
        }
    }
}
