package com.bebshaos.app.ui.shoptype

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.ui.components.FullScreenLoading
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDropdownField
import com.bebshaos.app.ui.theme.BsNotice
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.util.BarcodeScannerHelper

private const val COMMON_SIZES = "S, M, L, XL, XXL"

@Composable
fun VariantsScreen(viewModel: VariantsViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isDone) { if (state.isDone) onNavigateBack() }
    val isNew = state.from == null

    ManageScaffold(if (isNew) "সাইজ ও রংসহ পণ্য" else "আরও সাইজ বা রং", onNavigateBack) { padding ->
        if (state.isLoading) {
            FullScreenLoading()
            return@ManageScaffold
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize().padding(padding).imePadding()
        ) {
            item {
                SectionCard(title = "ডিজাইন") {
                    BsTextField(
                        state.name, { v -> viewModel.change { it.copy(name = v.take(80)) } },
                        label = "পণ্যের নাম", required = true, enabled = isNew, placeholder = "যেমন পাঞ্জাবি ডিজাইন ২৩"
                    )
                    BsDropdownField(
                        state.category, listOf(null) + state.categories, { it?.name ?: "ক্যাটাগরি নেই" },
                        { c -> viewModel.change { it.copy(category = c) } }, label = "ক্যাটাগরি", placeholder = "ক্যাটাগরি নেই"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NumberField(state.cost, { v -> viewModel.change { it.copy(cost = v) } }, "কেনা দাম", Modifier.weight(1f))
                        NumberField(state.price, { v -> viewModel.change { it.copy(price = v) } }, "বিক্রির দাম", Modifier.weight(1f))
                    }
                    BsTextField(state.brand, { v -> viewModel.change { it.copy(brand = v.take(100)) } }, label = "ব্র্যান্ড", placeholder = "ঐচ্ছিক")
                    if (state.branches.size > 1) BsDropdownField(
                        state.branch, state.branches, { it.name }, { b -> viewModel.change { it.copy(branch = b) } }, label = "কোন শাখার স্টক"
                    )
                }
            }
            item {
                SectionCard(title = "সাইজ ও রং") {
                    Text("কমা দিয়ে আলাদা করুন। শুধু সাইজ বা শুধু রং দিলেও চলবে।", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
                    BsTextField(state.sizes, { v -> viewModel.change { it.copy(sizes = v) } }, label = "সাইজ", placeholder = "M, L, XL")
                    BsChip(COMMON_SIZES, selected = state.sizes == COMMON_SIZES, onClick = { viewModel.change { it.copy(sizes = COMMON_SIZES) } })
                    BsTextField(state.colors, { v -> viewModel.change { it.copy(colors = v) } }, label = "রং", placeholder = "লাল, কালো, নীল")
                }
            }
            if (state.rows.size <= VariantsViewModel.MAX) items(state.rows, key = { it.key }) { row ->
                VariantCard(row, state.price) { change -> viewModel.edit(row, change) }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "প্রতিটি সাইজ ও রং আলাদা পণ্য হবে, তাই প্যাকেজের পণ্যের সীমায় প্রতিটি আলাদা গোনা হবে।",
                        style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted
                    )
                    state.error?.let { BsNotice(it, tone = if (state.isCreated) BsTone.Warning else BsTone.Danger) }
                    if (state.isCreated) BsPrimaryButton("ঠিক আছে", onNavigateBack, Modifier.fillMaxWidth())
                    else BsPrimaryButton(
                        "${state.chosen.size}টি পণ্য তৈরি করুন", viewModel::save, Modifier.fillMaxWidth(),
                        enabled = state.chosen.isNotEmpty(), loading = state.isSaving
                    )
                }
            }
        }
    }
}

@Composable
private fun VariantCard(row: VariantRow, designPrice: String, onEdit: ((VariantEdit) -> VariantEdit) -> Unit) {
    val context = LocalContext.current
    BsCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = !row.edit.off, onCheckedChange = { on -> onEdit { it.copy(off = !on) } })
            Text(row.label, style = MaterialTheme.typography.titleMedium, color = if (row.edit.off) BsColors.InkDisabled else BsColors.Ink)
        }
        if (!row.edit.off) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(row.edit.price ?: designPrice, { v -> onEdit { it.copy(price = v) } }, "দাম", Modifier.weight(1f))
                NumberField(row.edit.stock, { v -> onEdit { it.copy(stock = v) } }, "স্টক", Modifier.weight(1f))
            }
            BsTextField(
                row.edit.barcode, { v -> onEdit { it.copy(barcode = v.take(100)) } },
                placeholder = "বারকোড (খালি রাখলে নিজে হবে)",
                trailing = {
                    IconButton(onClick = { BarcodeScannerHelper.scanBarcode(context, onSuccess = { code -> onEdit { it.copy(barcode = code) } }) }) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = "${row.label}: বারকোড স্ক্যান", tint = BsColors.Brand, modifier = Modifier.size(20.dp))
                    }
                }
            )
        }
    }
}
