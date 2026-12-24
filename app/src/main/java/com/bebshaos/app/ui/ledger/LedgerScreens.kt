package com.bebshaos.app.ui.ledger

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsRadius
import androidx.compose.ui.graphics.Color
import com.bebshaos.app.ui.theme.BsColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.ui.components.ChoiceChips
import com.bebshaos.app.ui.components.FormField
import com.bebshaos.app.ui.components.LabelValueRow
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.components.StatusPill
import com.bebshaos.app.ui.components.formatIsoDate
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.EmeraldPrimary
import com.bebshaos.app.ui.theme.ErrorRed

@Composable
fun LedgerStatementScreen(viewModel: LedgerStatementViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ManageScaffold(title = "হিসাবের লেনদেন (লেজার)", onNavigateBack = onNavigateBack) { padding ->
        ScreenStateBox(
            isLoading = state.isLoadingAccounts,
            errorMessage = state.errorMessage,
            isEmpty = state.accounts.isEmpty(),
            emptyMessage = "কোনো হিসাব পাওয়া যায়নি",
            padding = padding,
            onRetry = viewModel::loadAccounts
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    ChoiceChips(
                        options = state.accounts.filter { it.isActive },
                        selected = state.selectedAccount,
                        label = { "${it.code} ${it.name}" },
                        onSelect = { viewModel.selectAccount(it.id) }
                    )
                }
                item {
                    SectionCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FormField(state.dateFrom, viewModel::onDateFromChange, "শুরু (yyyy-mm-dd)", modifier = Modifier.weight(1f))
                            FormField(state.dateTo, viewModel::onDateToChange, "শেষ (yyyy-mm-dd)", modifier = Modifier.weight(1f))
                        }
                        OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = viewModel::applyDateFilter, modifier = Modifier.fillMaxWidth()) { Text("ফিল্টার করুন") }
                    }
                }
                state.balance?.let { b ->
                    item {
                        SectionCard(title = state.selectedAccount?.name) {
                            LabelValueRow("মোট ডেবিট", formatTaka(b.totalDebit))
                            LabelValueRow("মোট ক্রেডিট", formatTaka(b.totalCredit))
                            LabelValueRow("ব্যালান্স", formatTaka(b.balance), bold = true)
                        }
                    }
                }
                if (state.isLoadingStatement && state.lines.isEmpty()) {
                    item { Text("লোড হচ্ছে...") }
                } else if (state.lines.isEmpty()) {
                    item { Text("এই সময়ে কোনো লেনদেন নেই", fontSize = 13.sp) }
                }
                items(state.lines, key = { it.id }) { line ->
                    SectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.description ?: line.entryNumber.orEmpty(), fontWeight = FontWeight.Medium, fontSize = 14.sp)
                                Text("${formatIsoDate(line.date)} • ${line.entryNumber.orEmpty()}", fontSize = 11.5.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (line.debit.signum() > 0) Text("ডে ${formatTaka(line.debit)}", color = EmeraldPrimary, fontSize = 13.sp)
                                if (line.credit.signum() > 0) Text("ক্রে ${formatTaka(line.credit)}", color = ErrorRed, fontSize = 13.sp)
                                Text(formatTaka(line.runningBalance), fontSize = 11.5.sp)
                            }
                        }
                        line.status?.takeIf { it.equals("REVERSED", true) }?.let { StatusPill(it) }
                    }
                }
                if (state.hasMore) {
                    item {
                        OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = viewModel::loadMore, enabled = !state.isLoadingStatement, modifier = Modifier.fillMaxWidth()) {
                            Text(if (state.isLoadingStatement) "লোড হচ্ছে..." else "আরও দেখুন")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChartOfAccountsScreen(viewModel: ChartOfAccountsViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ManageScaffold(
        title = "হিসাবের তালিকা",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage,
        floatingActionButton = {
            FloatingActionButton(containerColor = BsColors.Brand, contentColor = Color.White, onClick = viewModel::showCreateForm) { Icon(Icons.Outlined.Add, contentDescription = "নতুন হিসাব") }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            ChoiceChips(
                options = listOf<AccountTypeOption?>(null) + AccountTypeOption.entries,
                selected = state.typeFilter,
                label = { it?.label ?: "সব" },
                onSelect = viewModel::setTypeFilter,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            ScreenStateBox(
                isLoading = state.isLoading,
                errorMessage = state.errorMessage,
                isEmpty = state.visibleAccounts.isEmpty(),
                emptyMessage = "কোনো হিসাব নেই",
                padding = PaddingValues(0.dp),
                onRetry = viewModel::load
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.visibleAccounts, key = { it.id }) { a ->
                        SectionCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${a.code}  ${a.name}", fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${AccountTypeOption.labelFor(a.type)} • ${accountCategoryLabel(a.category)}" +
                                            if (a.isSystem) " • সিস্টেম" else "",
                                        fontSize = 12.sp
                                    )
                                }
                                TextButton(onClick = { viewModel.showEditForm(a) }) { Text("এডিট") }
                                Switch(checked = a.isActive, onCheckedChange = { viewModel.toggleActive(a) }, enabled = !a.isSystem)
                            }
                        }
                    }
                }
            }
        }
    }

    state.form?.let { form ->
        val isEdit = form.editingId != null
        AlertDialog(
            onDismissRequest = viewModel::dismissForm,
            title = { Text(if (isEdit) "হিসাব এডিট" else "নতুন হিসাব", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!isEdit) FormField(form.code, { viewModel.onFormChange(form.copy(code = it)) }, "কোড * (যেমন 1020)")
                    FormField(form.name, { viewModel.onFormChange(form.copy(name = it)) }, "নাম *")
                    if (!isEdit) {
                        Text("ধরন", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        ChoiceChips(AccountTypeOption.entries, form.type, { it.label }, { viewModel.onFormChange(form.copy(type = it)) })
                        Text("ক্যাটাগরি", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        ChoiceChips(form.type.categories, form.category, ::accountCategoryLabel, { viewModel.onFormChange(form.copy(category = it)) })
                    } else {
                        Text("কোড ও ধরন বদলানো যায় না, কারণ এগুলোর সাথে পুরোনো লেনদেন যুক্ত।", fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::saveForm,
                    enabled = !state.isSaving && form.name.isNotBlank() && (isEdit || form.code.isNotBlank())
                ) { Text(if (state.isSaving) "সংরক্ষণ হচ্ছে..." else "সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissForm) { Text("বাদ দিন") } }
        )
    }
}
