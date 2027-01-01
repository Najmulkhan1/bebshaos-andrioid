package com.bebshaos.app.ui.sales

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsRadius
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.ui.components.ChoiceChips
import com.bebshaos.app.ui.components.ChoiceChipsMulti
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.components.ConfirmActionDialog
import com.bebshaos.app.ui.components.FormField
import com.bebshaos.app.ui.components.LabelValueRow
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.components.StatusPill
import com.bebshaos.app.ui.components.formatIsoDate
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.ErrorRed

@Composable
fun SaleDetailScreen(
    viewModel: SaleDetailViewModel,
    onNavigateBack: () -> Unit,
    onOpenReceipt: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sale = state.sale

    ManageScaffold(
        title = sale?.saleNumber ?: "বিক্রির বিস্তারিত",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        ScreenStateBox(
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            isEmpty = sale == null,
            emptyMessage = "বিক্রির তথ্য পাওয়া যায়নি",
            padding = padding,
            onRetry = viewModel::load
        ) {
            if (sale == null) return@ScreenStateBox
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(sale.saleNumber, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        StatusPill(sale.status)
                    }
                    LabelValueRow("তারিখ", formatIsoDate(sale.createdAt))
                    LabelValueRow("গ্রাহক", sale.customerName ?: "সাধারণ ক্রেতা")
                    sale.branchName?.let { LabelValueRow("শাখা", it) }
                    HorizontalDivider()
                    LabelValueRow("মোট", formatTaka(sale.totalAmount), bold = true)
                    LabelValueRow("পরিশোধ", formatTaka(sale.paidAmount))
                    LabelValueRow("বাকি", formatTaka(sale.dueAmount), valueColor = if (sale.dueAmount.signum() > 0) ErrorRed else androidx.compose.ui.graphics.Color.Unspecified)
                }

                SectionCard(title = "পণ্য") {
                    sale.lines.forEach { line ->
                        Column {
                            Text(line.productName, fontWeight = FontWeight.SemiBold)
                            Row {
                                Text(
                                    "${line.quantity} × ${formatTaka(line.unitPrice)}" +
                                        if (line.returnedQuantity > 0) "  (ফেরত ${line.returnedQuantity})" else "",
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(formatTaka(line.lineTotal), fontWeight = FontWeight.Medium)
                            }
                            if (line.serials.isNotEmpty()) Text("IMEI/SN: ${line.serials.joinToString(", ")}", fontSize = 12.sp, color = BsColors.InkMuted)
                        }
                    }
                }

                OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = { onOpenReceipt(sale.id) }, modifier = Modifier.fillMaxWidth()) {
                    Text("রসিদ দেখুন / প্রিন্ট")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        shape = RoundedCornerShape(BsRadius.control),
                        onClick = viewModel::showReturnDialog,
                        enabled = sale.isReturnable && !state.isWorking,
                        modifier = Modifier.weight(1f)
                    ) { Text("পণ্য ফেরত") }
                    Button(
                        shape = RoundedCornerShape(BsRadius.control),
                        onClick = viewModel::showCancelDialog,
                        enabled = sale.isCancellable && !state.isWorking,
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                        modifier = Modifier.weight(1f)
                    ) { Text("বিক্রি বাতিল") }
                }
                Text(
                    "বাতিল বা ফেরত করলে স্টক ও খাতার হিসাব সার্ভারে সাথে সাথে ঠিক হয়, তাই এর জন্য ইন্টারনেট লাগবে।",
                    fontSize = 12.sp
                )
            }
        }
    }

    if (state.isCancelDialogVisible) {
        ConfirmActionDialog(
            title = "বিক্রি বাতিল করবেন?",
            message = "এই বিক্রি বাতিল হবে, স্টক ফেরত যাবে এবং খাতার এন্ট্রি উল্টে যাবে। এটি আর ফেরানো যাবে না।",
            confirmLabel = "বাতিল করুন",
            reasonLabel = "কারণ (ঐচ্ছিক)",
            isWorking = state.isWorking,
            onConfirm = viewModel::cancelSale,
            onDismiss = viewModel::dismissCancelDialog
        )
    }

    if (state.isReturnDialogVisible && sale != null) {
        var reason by rememberSaveable { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { if (!state.isWorking) viewModel.dismissReturnDialog() },
            title = { Text("পণ্য ফেরত নিন", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sale.lines.filter { it.returnableQuantity > 0 }.forEach { line ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${line.productName}\nসর্বোচ্চ ${line.returnableQuantity}",
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            if (line.serials.isEmpty()) FormField(
                                value = state.returnQuantities[line.saleItemId].orEmpty(),
                                onValueChange = { viewModel.onReturnQuantityChange(line.saleItemId, it) },
                                label = "পরিমাণ",
                                numeric = true,
                                modifier = Modifier.width(110.dp)
                            )
                        }
                        // Sold with numbers: tick the pieces that are coming back
                        if (line.serials.isNotEmpty()) ChoiceChipsMulti(
                            options = line.serials,
                            selected = state.returnSerials[line.saleItemId].orEmpty(),
                            onToggle = { viewModel.toggleReturnSerial(line.saleItemId, it) }
                        )
                    }
                    Text("টাকা কীভাবে ফেরত দেবেন", fontWeight = FontWeight.SemiBold)
                    ChoiceChips(
                        options = viewModel.availableSettlements(),
                        selected = state.settlement,
                        label = { it.label },
                        onSelect = viewModel::onSettlementChange
                    )
                    FormField(value = reason, onValueChange = { reason = it }, label = "কারণ (ঐচ্ছিক)")
                    state.returnError?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.submitReturn(reason) }, enabled = !state.isWorking) {
                    Text(if (state.isWorking) "অপেক্ষা করুন..." else "ফেরত নিন")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissReturnDialog, enabled = !state.isWorking) { Text("বাদ দিন") }
            }
        )
    }
}
