package com.bebshaos.app.ui.supplier

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsRadius
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.bebshaos.app.ui.components.ConfirmActionDialog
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
fun SupplierDetailScreen(
    viewModel: SupplierDetailViewModel,
    onNavigateBack: () -> Unit,
    onOpenPurchase: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val supplier = state.supplier

    ManageScaffold(
        title = supplier?.name ?: "সাপ্লায়ার",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage,
        actions = {
            if (supplier != null && !supplier.isArchived) {
                IconButton(onClick = viewModel::startEditing) { Icon(Icons.Outlined.Edit, contentDescription = "এডিট") }
            }
        }
    ) { padding ->
        ScreenStateBox(
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            isEmpty = supplier == null,
            emptyMessage = "সাপ্লায়ারের তথ্য পাওয়া যায়নি",
            padding = padding,
            onRetry = viewModel::load
        ) {
            if (supplier == null) return@ScreenStateBox
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(supplier.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        StatusPill(supplier.status)
                    }
                    supplier.supplierCode?.let { LabelValueRow("কোড", it) }
                    supplier.phone?.let { LabelValueRow("ফোন", it) }
                    supplier.contactPerson?.let { LabelValueRow("যোগাযোগ", it) }
                    supplier.address?.let { LabelValueRow("ঠিকানা", it) }
                    LabelValueRow(
                        "সাপ্লায়ারের পাওনা",
                        formatTaka(state.khata?.outstanding ?: supplier.openingBalance),
                        valueColor = ErrorRed,
                        bold = true
                    )
                }

                SectionCard(title = "ক্রয়ের ইতিহাস") {
                    if (state.purchases.isEmpty()) Text("কোনো ক্রয় নেই", fontSize = 13.sp)
                    state.purchases.forEach { p ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onOpenPurchase(p.id) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.purchaseNumber, fontWeight = FontWeight.SemiBold)
                                Text(formatIsoDate(p.createdAt), fontSize = 12.sp)
                            }
                            Text(formatTaka(p.total))
                        }
                    }
                }

                state.khata?.let { khata ->
                    SectionCard(title = "সাপ্লায়ারের খাতা") {
                        if (khata.lines.isEmpty()) Text("কোনো লেনদেন নেই", fontSize = 13.sp)
                        khata.lines.take(30).forEach { line ->
                            Row {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(line.description ?: line.entryNumber.orEmpty(), fontSize = 13.sp)
                                    Text(formatIsoDate(line.date), fontSize = 11.5.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    if (line.credit.signum() > 0) Text("+ ${formatTaka(line.credit)}", color = ErrorRed, fontSize = 13.sp)
                                    if (line.debit.signum() > 0) Text("- ${formatTaka(line.debit)}", color = EmeraldPrimary, fontSize = 13.sp)
                                    Text(formatTaka(line.runningBalance), fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }

                Button(
                    shape = RoundedCornerShape(BsRadius.control),
                    onClick = viewModel::showArchiveDialog,
                    enabled = !state.isWorking,
                    colors = ButtonDefaults.buttonColors(containerColor = if (supplier.isArchived) EmeraldPrimary else ErrorRed),
                    modifier = Modifier.fillMaxWidth()
                ) { Text(if (supplier.isArchived) "আবার সক্রিয় করুন" else "আর্কাইভ করুন") }
            }
        }
    }

    if (state.isArchiveDialogVisible && supplier != null) {
        ConfirmActionDialog(
            title = if (supplier.isArchived) "সাপ্লায়ার সক্রিয় করবেন?" else "সাপ্লায়ার আর্কাইভ করবেন?",
            message = if (supplier.isArchived) {
                "সাপ্লায়ার আবার তালিকায় ফিরে আসবে।"
            } else {
                "আর্কাইভ করলে নতুন ক্রয়ে এই সাপ্লায়ার দেখাবে না। পুরোনো হিসাব থেকে যাবে, পরে আবার সক্রিয় করা যাবে।"
            },
            confirmLabel = if (supplier.isArchived) "সক্রিয় করুন" else "আর্কাইভ করুন",
            isWorking = state.isWorking,
            onConfirm = { viewModel.toggleArchive() },
            onDismiss = viewModel::dismissArchiveDialog
        )
    }

    state.editForm?.let { form ->
        AlertDialog(
            onDismissRequest = viewModel::cancelEditing,
            title = { Text("সাপ্লায়ার এডিট", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FormField(form.name, { viewModel.onEditFormChange(form.copy(name = it)) }, "নাম *")
                    FormField(form.phone, { viewModel.onEditFormChange(form.copy(phone = it)) }, "ফোন")
                    FormField(form.email, { viewModel.onEditFormChange(form.copy(email = it)) }, "ইমেইল")
                    FormField(form.contactPerson, { viewModel.onEditFormChange(form.copy(contactPerson = it)) }, "যোগাযোগের ব্যক্তি")
                    FormField(form.address, { viewModel.onEditFormChange(form.copy(address = it)) }, "ঠিকানা")
                    FormField(form.notes, { viewModel.onEditFormChange(form.copy(notes = it)) }, "নোট", singleLine = false)
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::saveEdits, enabled = !state.isWorking && form.name.isNotBlank()) {
                    Text(if (state.isWorking) "সংরক্ষণ হচ্ছে..." else "সংরক্ষণ")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelEditing) { Text("বাদ দিন") } }
        )
    }
}
