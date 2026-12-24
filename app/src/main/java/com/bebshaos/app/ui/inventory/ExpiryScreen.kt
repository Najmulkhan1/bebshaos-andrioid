package com.bebshaos.app.ui.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.BatchFilter
import com.bebshaos.app.domain.model.ProductBatch
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsSecondaryButton
import com.bebshaos.app.ui.theme.BsSpacing
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsTopBar
import com.bebshaos.app.ui.theme.BsType
import com.bebshaos.app.util.PharmacyText
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

private fun money(value: Double): String =
    NumberFormat.getNumberInstance(Locale.US).apply { minimumFractionDigits = 2; maximumFractionDigits = 2 }.format(value)

private fun qty(value: Double): String = BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()

/** "৩ দিন আগে শেষ", "আজ শেষ", "১২ দিন বাকি" */
private fun expiryText(batch: ProductBatch): String = when {
    batch.daysToExpiry < 0 -> "${-batch.daysToExpiry} দিন আগে শেষ"
    batch.daysToExpiry == 0 -> "আজ শেষ"
    else -> "${batch.daysToExpiry} দিন বাকি"
}

private fun ProductBatch.tone(): BsTone = when {
    isExpired -> BsTone.Danger
    daysToExpiry <= 90 -> BsTone.Warning
    else -> BsTone.Success
}

@Composable
fun ExpiryScreen(viewModel: ExpiryViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.message, state.errorMessage) {
        val text = state.message ?: state.errorMessage.takeIf { state.writeOffBatch == null }
        if (text != null) {
            snackbar.showSnackbar(text)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = { BsTopBar(title = "মেয়াদ ও ব্যাচ", onBack = onNavigateBack) },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = BsColors.Canvas
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(top = BsSpacing.md),
            verticalArrangement = Arrangement.spacedBy(BsSpacing.md)
        ) {
            state.summary?.let { s ->
                BsCard(
                    modifier = Modifier.padding(horizontal = BsSpacing.screen),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        SummaryCell(
                            title = "মেয়াদ শেষ",
                            count = "${s.expiredCount}টি ব্যাচ",
                            value = "৳${money(s.expiredValue)}",
                            color = if (s.expiredCount > 0) BsColors.Danger else BsColors.Ink,
                            modifier = Modifier.weight(1f)
                        )
                        Box(Modifier.width(1.dp).height(40.dp).background(BsColors.Border))
                        SummaryCell(
                            title = "${s.withinDays} দিনের মধ্যে শেষ",
                            count = "${s.expiringCount}টি ব্যাচ",
                            value = "৳${money(s.expiringValue)}",
                            color = if (s.expiringCount > 0) BsColors.Warning else BsColors.Ink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = BsSpacing.screen),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BatchFilter.entries.forEach { f ->
                    BsChip(label = f.label, selected = state.filter == f, onClick = { viewModel.setFilter(f) })
                }
            }

            BsTextField(
                value = state.search,
                onValueChange = viewModel::onSearchChange,
                placeholder = "পণ্য বা ব্যাচ নম্বর খুঁজুন",
                leadingIcon = Icons.Outlined.Search,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.load() }),
                modifier = Modifier.fillMaxWidth().padding(horizontal = BsSpacing.screen)
            )

            when {
                state.isLoading && state.batches.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = BsColors.Brand)
                }
                state.batches.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        when (state.filter) {
                            BatchFilter.EXPIRED -> "মেয়াদ শেষ হওয়া কোনো ব্যাচ নেই।"
                            BatchFilter.EXPIRING -> "শীঘ্রই মেয়াদ শেষ হবে এমন কোনো ব্যাচ নেই।"
                            BatchFilter.ALL -> "কোনো ব্যাচ নেই। ব্যাচ ট্র্যাক করা পণ্য কিনলে এখানে দেখাবে।"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = BsColors.InkMuted,
                        textAlign = TextAlign.Center
                    )
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = BsSpacing.screen, end = BsSpacing.screen, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.batches, key = { it.id }) { batch ->
                        BatchCard(batch, onWriteOff = { viewModel.openWriteOff(batch) })
                    }
                }
            }
        }
    }

    state.writeOffBatch?.let { batch ->
        AlertDialog(
            onDismissRequest = { if (!state.isWritingOff) viewModel.dismissWriteOff() },
            containerColor = BsColors.Surface,
            title = { Text("ব্যাচ থেকে বাদ দিন", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column {
                        Text(
                            "${batch.productName} · ব্যাচ ${batch.batchNo}",
                            style = MaterialTheme.typography.titleSmall,
                            color = BsColors.Ink
                        )
                        Text(
                            "এই ব্যাচে আছে ${qty(batch.quantity)} ${PharmacyText.baseUnitLabel(batch.unit)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BsColors.InkMuted
                        )
                    }
                    BsTextField(
                        value = state.writeOffQuantity,
                        onValueChange = viewModel::onWriteOffQuantityChange,
                        label = "কতটি বাদ দেবেন",
                        required = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    BsTextField(
                        value = state.writeOffNote,
                        onValueChange = viewModel::onWriteOffNoteChange,
                        label = "কারণ (ঐচ্ছিক)",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "স্টক থেকে কমে যাবে, পরে ফেরত আনা যাবে না।",
                        style = MaterialTheme.typography.bodySmall,
                        color = BsColors.Danger
                    )
                    state.errorMessage?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = BsColors.Danger)
                    }
                }
            },
            confirmButton = {
                BsPrimaryButton(
                    text = if (state.isWritingOff) "বাদ দেওয়া হচ্ছে…" else "বাদ দিন",
                    onClick = viewModel::confirmWriteOff,
                    enabled = !state.isWritingOff,
                    loading = state.isWritingOff,
                    danger = true
                )
            },
            dismissButton = {
                BsTextButton(text = "বাতিল", onClick = viewModel::dismissWriteOff, enabled = !state.isWritingOff)
            }
        )
    }
}

@Composable
private fun SummaryCell(title: String, count: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier.padding(horizontal = 12.dp)) {
        Text(title, style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
        Spacer(Modifier.height(2.dp))
        Text(count, style = BsType.AmountLarge, color = color)
        Text("কেনা দামে $value", style = MaterialTheme.typography.bodySmall, color = BsColors.InkMuted)
    }
}

@Composable
private fun BatchCard(batch: ProductBatch, onWriteOff: () -> Unit) {
    BsCard(contentPadding = PaddingValues(12.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(batch.productName, style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
                Text(
                    listOfNotNull("ব্যাচ ${batch.batchNo}", batch.branchName).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = BsColors.InkMuted
                )
            }
            BsBadge(text = expiryText(batch), tone = batch.tone())
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "মেয়াদ ${batch.expiryDate}",
                    style = MaterialTheme.typography.bodySmall,
                    color = BsColors.InkSecondary
                )
                Text(
                    "${qty(batch.quantity)} ${PharmacyText.baseUnitLabel(batch.unit)} · কেনা দামে ৳${money(batch.stockValue)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = BsColors.InkMuted
                )
            }
            if (batch.quantity > 0) {
                BsSecondaryButton(
                    text = "বাদ দিন",
                    onClick = onWriteOff
                )
            }
        }
    }
}
