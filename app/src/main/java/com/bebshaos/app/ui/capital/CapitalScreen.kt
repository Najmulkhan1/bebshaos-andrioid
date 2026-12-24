package com.bebshaos.app.ui.capital

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsRadius
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.ui.components.ChoiceChips
import com.bebshaos.app.ui.components.FormField
import com.bebshaos.app.ui.components.LabelValueRow
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.components.formatIsoDate
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.EmeraldPrimary
import com.bebshaos.app.ui.theme.ErrorRed

@Composable
fun CapitalScreen(viewModel: CapitalViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ManageScaffold(
        title = "মূলধন, সম্পদ ও তহবিল",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage,
        actions = { IconButton(onClick = viewModel::load) { Icon(Icons.Outlined.Refresh, contentDescription = "রিফ্রেশ") } }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading) Text("লোড হচ্ছে...", fontSize = 13.sp)
            state.errorMessage?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
            SectionCard(title = "সম্পদ") {
                LabelValueRow("নগদ ও ব্যাংক", formatTaka(state.cashAndBank))
                LabelValueRow("স্টকের মূল্য", formatTaka(state.inventoryValue))
                LabelValueRow("গ্রাহকের কাছে পাওনা", formatTaka(state.customerDue))
                LabelValueRow("মোট সম্পদ", formatTaka(state.totalAssets), bold = true)
            }
            SectionCard(title = "দায় ও লাভ") {
                LabelValueRow("সাপ্লায়ারের পাওনা", formatTaka(state.supplierDue), valueColor = ErrorRed)
                LabelValueRow(
                    "নিট লাভ (এ পর্যন্ত)",
                    formatTaka(state.netProfit),
                    valueColor = if (state.netProfit.signum() >= 0) EmeraldPrimary else ErrorRed,
                    bold = true
                )
            }
            Button(shape = RoundedCornerShape(BsRadius.control), onClick = viewModel::showFundDialog, modifier = Modifier.fillMaxWidth()) { Text("মূলধন / তহবিল জমা করুন") }

            SectionCard(title = "তহবিল জমার ইতিহাস") {
                if (state.capitalEntries.isEmpty()) Text("এখনো কোনো তহবিল জমা নেই", fontSize = 13.sp)
                state.capitalEntries.forEach { e ->
                    val amount = e.lines.fold(java.math.BigDecimal.ZERO) { acc, l -> acc + l.debit }
                    Row {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.description.orEmpty(), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("${formatIsoDate(e.date)} • ${e.entryNumber}", fontSize = 11.5.sp)
                        }
                        Text(formatTaka(amount), color = EmeraldPrimary)
                    }
                }
            }
        }
    }

    if (state.isFundDialogVisible) {
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) viewModel.dismissFundDialog() },
            title = { Text("তহবিল জমা", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormField(state.fundAmount, viewModel::onFundAmountChange, "টাকার পরিমাণ *", numeric = true)
                    Text("কোথায় জমা হবে", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    ChoiceChips(FundMethod.entries, state.fundMethod, { it.label }, viewModel::onFundMethodChange)
                    Text("টাকা কোথা থেকে এসেছে", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    ChoiceChips(FundSource.entries, state.fundSource, { it.label }, viewModel::onFundSourceChange)
                    FormField(state.fundNote, viewModel::onFundNoteChange, "নোট (ঐচ্ছিক)")
                    state.fundError?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::saveFund, enabled = !state.isSaving) {
                    Text(if (state.isSaving) "সংরক্ষণ হচ্ছে..." else "জমা করুন")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissFundDialog, enabled = !state.isSaving) { Text("বাদ দিন") } }
        )
    }
}
