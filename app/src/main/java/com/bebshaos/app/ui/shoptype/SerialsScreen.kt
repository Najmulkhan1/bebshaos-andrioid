package com.bebshaos.app.ui.shoptype

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.SerialRecord
import com.bebshaos.app.ui.components.ConfirmActionDialog
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.components.formatIsoDate
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsDropdownField
import com.bebshaos.app.ui.theme.BsSecondaryButton
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.util.BarcodeScannerHelper
import java.time.LocalDate

@Composable
fun SerialsScreen(viewModel: SerialsViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    var deleting by remember { mutableStateOf<SerialRecord?>(null) }

    ManageScaffold(
        "IMEI ও ওয়ারেন্টি", onNavigateBack, state.message, viewModel::consumeMessage,
        actions = { BsTextButton("নম্বর যোগ", viewModel::openForm) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            BsTextField(
                value = state.search,
                onValueChange = viewModel::onSearchChange,
                placeholder = "IMEI / সিরিয়াল নম্বর",
                leadingIcon = Icons.Outlined.Search,
                trailing = {
                    IconButton(onClick = { BarcodeScannerHelper.scanBarcode(context, onSuccess = viewModel::onSearchChange) }) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = "স্ক্যান করুন", tint = BsColors.Brand)
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            ScreenStateBox(
                isLoading = state.isLoading,
                errorMessage = state.error,
                isEmpty = state.rows.isEmpty(),
                emptyMessage = if (state.search.isBlank()) "এখনো কোনো নম্বর নেই। IMEI রাখা পণ্য বিক্রি করলে এখানে আসবে।" else "এই নম্বর পাওয়া যায়নি",
                padding = PaddingValues(0.dp),
                onRetry = viewModel::load
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.rows, key = { it.id }) { row -> SerialCard(row, today) { deleting = row } }
                    state.error?.let { item { Text(it, color = BsColors.Danger, style = MaterialTheme.typography.bodyMedium) } }
                    if (state.hasMore) item { BsSecondaryButton("আরও দেখুন", viewModel::loadMore, Modifier.fillMaxWidth(), loading = state.isLoading) }
                }
            }
        }
    }

    deleting?.let { row ->
        ConfirmActionDialog(
            title = "নম্বর মুছবেন?",
            message = "${row.serialNo} তালিকা থেকে মুছে যাবে। স্টকের সংখ্যা বদলাবে না।",
            confirmLabel = "মুছে ফেলুন",
            onConfirm = { viewModel.delete(row); deleting = null },
            onDismiss = { deleting = null }
        )
    }
    state.form?.let { SerialFormDialog(state, it, viewModel) }
}

@Composable
private fun SerialCard(row: SerialRecord, today: LocalDate, onDelete: () -> Unit) {
    BsCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(row.serialNo, style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace, color = BsColors.Ink)
                Text(row.product.name, style = MaterialTheme.typography.bodyMedium, color = BsColors.InkSecondary)
                row.sale?.let { sale ->
                    Text(
                        listOfNotNull(sale.saleNumber, row.soldAt?.let(::formatIsoDate)).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted
                    )
                    Text(
                        sale.customer?.let { c -> listOfNotNull(c.name, c.phone).joinToString(" · ") } ?: "সাধারণ ক্রেতা",
                        style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                when {
                    row.isInStock -> BsBadge("স্টকে আছে", tone = BsTone.Info)
                    row.warrantyHolds(today) == null -> BsBadge("ওয়ারেন্টি নেই")
                    row.warrantyHolds(today) == true -> BsBadge("ওয়ারেন্টি আছে", tone = BsTone.Success)
                    else -> BsBadge("ওয়ারেন্টি শেষ", tone = BsTone.Danger)
                }
                row.warrantyUntil?.let { Text("${formatIsoDate(it)} পর্যন্ত", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted) }
                if (row.isInStock) IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "${row.serialNo} মুছুন", tint = BsColors.InkMuted, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun SerialFormDialog(state: SerialsUiState, form: SerialForm, viewModel: SerialsViewModel) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = { if (!state.isWorking) viewModel.closeForm() },
        title = { Text("IMEI / সিরিয়াল যোগ করুন") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (state.products.isEmpty()) Text(
                    "আগে পণ্যের ফর্মে \"IMEI / সিরিয়াল নম্বর রাখুন\" চালু করুন।",
                    style = MaterialTheme.typography.bodyMedium, color = BsColors.InkSecondary
                )
                else BsDropdownField(form.product, state.products, { it.name }, { p -> viewModel.changeForm { it.copy(product = p) } }, label = "পণ্য")
                if (state.branches.size > 1) BsDropdownField(form.branch, state.branches, { it.name }, { b -> viewModel.changeForm { it.copy(branch = b) } }, label = "শাখা")
                BsTextField(
                    value = form.text,
                    onValueChange = { text -> viewModel.changeForm { it.copy(text = text) } },
                    label = "নম্বর, প্রতি লাইনে একটি",
                    singleLine = false,
                    minLines = 4,
                    helper = "স্টকের সংখ্যা বদলাবে না, শুধু নম্বর জমা থাকবে। আগে যোগ না করলেও বিক্রির সময় নম্বর দেওয়া যাবে।",
                    trailing = {
                        IconButton(onClick = {
                            BarcodeScannerHelper.scanBarcode(context, onSuccess = { code ->
                                viewModel.changeForm { it.copy(text = (splitSerials(it.text) + code).joinToString("\n")) }
                            })
                        }) { Icon(Icons.Outlined.QrCodeScanner, contentDescription = "স্ক্যান করে যোগ করুন", tint = BsColors.Brand) }
                    }
                )
                form.error?.let { Text(it, color = BsColors.Danger, style = MaterialTheme.typography.bodyMedium) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = viewModel::saveForm,
                enabled = !state.isWorking && form.product != null && form.branch != null && form.numbers.isNotEmpty()
            ) { Text(if (state.isWorking) "অপেক্ষা করুন..." else "${form.numbers.size}টি যোগ করুন") }
        },
        dismissButton = { TextButton(onClick = viewModel::closeForm, enabled = !state.isWorking) { Text("বাদ দিন") } }
    )
}
