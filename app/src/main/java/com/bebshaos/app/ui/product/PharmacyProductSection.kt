package com.bebshaos.app.ui.product

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bebshaos.app.util.PharmacyText
import androidx.compose.material3.MaterialTheme
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsFieldLabel
import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.bsTextFieldColors

private val Border = BsColors.BorderStrong
private val Accent = BsColors.Brand
private val TextPrimary = BsColors.Ink
private val TextMuted = BsColors.InkMuted

/**
 * Pharmacy part of the product form: medicine info, batch tracking, shelf location and packs.
 * Shown for pharmacy accounts, and for any product that already has these fields.
 */
@Composable
fun PharmacyProductSection(
    form: PharmacyForm,
    baseUnit: String,
    sellingPrice: String,
    onChange: ((PharmacyForm) -> PharmacyForm) -> Unit,
    modifier: Modifier = Modifier
) {
    BsCard(modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("ওষুধের তথ্য", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

            LabeledField("জেনেরিক নাম", form.genericName, "যেমন Paracetamol") { v -> onChange { it.copy(genericName = v) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("শক্তি", form.strength, "যেমন 500mg", Modifier.weight(1f)) { v ->
                    onChange { it.copy(strength = v) }
                }
                DosageFormPicker(form.dosageForm, Modifier.weight(1f)) { v -> onChange { it.copy(dosageForm = v) } }
            }
            SwitchRow(
                title = "প্রেসক্রিপশন লাগে (Rx)",
                subtitle = "বিক্রির সময় Rx চিহ্ন দেখাবে",
                checked = form.requiresPrescription
            ) { v -> onChange { it.copy(requiresPrescription = v) } }
            SwitchRow(
                title = "ব্যাচ ও মেয়াদ ট্র্যাক করুন",
                subtitle = "কেনার সময় ব্যাচ নম্বর ও মেয়াদ দিতে হবে; আগে মেয়াদ শেষ হওয়া ব্যাচ আগে বিক্রি হবে",
                checked = form.trackBatch
            ) { v -> onChange { it.copy(trackBatch = v) } }

            HorizontalDivider(color = BsColors.Border)
            Text("কোথায় রাখা আছে (ঐচ্ছিক)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LabeledField("র‍্যাক / তাক", form.rack, "যেমন A বা ৩", Modifier.weight(1f), maxLength = 30) { v ->
                    onChange { it.copy(rack = v) }
                }
                LabeledField("সারি নম্বর", form.shelfRow, "যেমন 2", Modifier.weight(1f), maxLength = 30) { v ->
                    onChange { it.copy(shelfRow = v) }
                }
            }

            HorizontalDivider(color = BsColors.Border)
            Text("প্যাক: বক্স, পাতা, ${PharmacyText.baseUnitLabel(baseUnit)}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
                "স্টক ও দাম সবসময় ${PharmacyText.baseUnitLabel(baseUnit)} হিসেবে থাকে। প্যাক শুধু বলে এক প্যাকে কয়টি ${PharmacyText.baseUnitLabel(baseUnit)}।",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            val price = sellingPrice.toDoubleOrNull()
            form.packs.forEachIndexed { index, row ->
                PackRowEditor(
                    row = row,
                    index = index,
                    unitPrice = price,
                    onRowChange = { updated -> onChange { f -> f.copy(packs = f.packs.toMutableList().also { it[index] = updated }) } },
                    onRemove = { onChange { f -> f.copy(packs = f.packs.filterIndexed { i, _ -> i != index }) } }
                )
            }
            if (form.packs.size < 5) {
                TextButton(onClick = {
                    onChange { f ->
                        val preset = when {
                            f.packs.none { it.name == "পাতা" } -> PackRow(name = "পাতা")
                            f.packs.none { it.name == "বক্স" } -> PackRow(name = "বক্স")
                            else -> PackRow()
                        }
                        f.copy(packs = f.packs + preset)
                    }
                }) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
                    Text(" প্যাক যোগ করুন", style = MaterialTheme.typography.labelLarge, color = Accent)
                }
            }
        }
    }
}

@Composable
private fun PackRowEditor(
    row: PackRow,
    index: Int,
    unitPrice: Double?,
    onRowChange: (PackRow) -> Unit,
    onRemove: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            SmallField(row.name, "নাম (পাতা)", Modifier.weight(1f)) { onRowChange(row.copy(name = it.take(30))) }
            SmallField(
                row.factor,
                if (index == 0) "কয়টি (10)" else "কয়টি (100)",
                Modifier.weight(0.8f),
                keyboardType = KeyboardType.Number
            ) { v -> onRowChange(row.copy(factor = v.filter { it.isDigit() }.take(6))) }
            IconButton(onClick = onRemove) {
                Icon(Icons.Outlined.Close, contentDescription = "প্যাক মুছুন", tint = TextMuted)
            }
        }
        SmallField(row.barcode, "প্যাকের বারকোড (ঐচ্ছিক)", Modifier.fillMaxWidth()) { onRowChange(row.copy(barcode = it.take(100))) }
        val factor = row.factor.toIntOrNull()
        if (factor != null && factor >= 2 && unitPrice != null && unitPrice > 0) {
            val packPrice = java.math.BigDecimal.valueOf(unitPrice * factor).setScale(2, java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString()
            Text("১ ${row.name.ifBlank { "প্যাক" }} = $factor টি · দাম ৳$packPrice", style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
    }
}

@Composable
private fun DosageFormPicker(value: String, modifier: Modifier = Modifier, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        BsFieldLabel("ধরন")
        Box {
            OutlinedTextField(
                value = PharmacyText.dosageFormLabel(value) ?: "",
                onValueChange = {},
                readOnly = true,
                placeholder = { Text("বাছুন", fontSize = 13.sp) },
                trailingIcon = { Icon(Icons.Outlined.ArrowDropDown, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(BsRadius.control),
                colors = bsTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            // Transparent layer so a tap anywhere on the read-only field opens the menu.
            Box(modifier = Modifier.matchParentSize().clickable { expanded = true })
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(text = { Text("কোনোটি না") }, onClick = { onSelect(""); expanded = false })
                PharmacyText.dosageForms.forEach { (key, label) ->
                    DropdownMenuItem(text = { Text(label) }, onClick = { onSelect(key); expanded = false })
                }
            }
        }
    }
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    maxLength: Int = 150,
    onValueChange: (String) -> Unit
) {
    BsTextField(
        value = value,
        onValueChange = { onValueChange(it.take(maxLength)) },
        label = label,
        placeholder = placeholder,
        modifier = modifier
    )
}

@Composable
private fun SmallField(
    value: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, fontSize = 12.sp) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(BsRadius.control),
        colors = bsTextFieldColors(),
        modifier = modifier
    )
}

@Composable
internal fun SwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onCheckedChange)) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
