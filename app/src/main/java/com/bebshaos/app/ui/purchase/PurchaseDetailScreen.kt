package com.bebshaos.app.ui.purchase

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.ui.components.ConfirmActionDialog
import com.bebshaos.app.ui.components.LabelValueRow
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.components.StatusPill
import com.bebshaos.app.ui.components.formatIsoDate
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.ErrorRed

@Composable
fun PurchaseDetailScreen(viewModel: PurchaseDetailViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val purchase = state.purchase

    ManageScaffold(
        title = purchase?.purchaseNumber ?: "ক্রয়ের বিস্তারিত",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        ScreenStateBox(
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            isEmpty = purchase == null,
            emptyMessage = "ক্রয়ের তথ্য পাওয়া যায়নি",
            padding = padding,
            onRetry = viewModel::load
        ) {
            if (purchase == null) return@ScreenStateBox
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SectionCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(purchase.purchaseNumber, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                        StatusPill(purchase.status)
                    }
                    LabelValueRow("তারিখ", formatIsoDate(purchase.createdAt))
                    LabelValueRow("সাপ্লায়ার", purchase.supplierName ?: "—")
                    purchase.branchName?.let { LabelValueRow("শাখা", it) }
                    purchase.note?.let { LabelValueRow("নোট", it) }
                }
                SectionCard(title = "পণ্য") {
                    purchase.lines.forEach { line ->
                        Row {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.productName, fontWeight = FontWeight.SemiBold)
                                Text("${com.bebshaos.app.util.Quantities.text(line.quantity)} × ${formatTaka(line.unitCost)}", fontSize = 13.sp)
                            }
                            Text(formatTaka(line.lineTotal))
                        }
                    }
                    HorizontalDivider()
                    LabelValueRow("সাবটোটাল", formatTaka(purchase.subtotal))
                    LabelValueRow("ছাড়", formatTaka(purchase.discount))
                    LabelValueRow("ট্যাক্স", formatTaka(purchase.tax))
                    LabelValueRow("পরিবহন", formatTaka(purchase.freight))
                    LabelValueRow("মোট", formatTaka(purchase.total), bold = true)
                    LabelValueRow("পরিশোধ", formatTaka(purchase.paidAmount))
                }
                Button(
                    shape = RoundedCornerShape(BsRadius.control),
                    onClick = viewModel::showCancelDialog,
                    enabled = purchase.isCancellable && !state.isWorking,
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("ক্রয় বাতিল করুন") }
            }
        }
    }

    if (state.isCancelDialogVisible) {
        ConfirmActionDialog(
            title = "ক্রয় বাতিল করবেন?",
            message = "এই ক্রয়ের স্টক কমে যাবে এবং সাপ্লায়ারের খাতার এন্ট্রি উল্টে যাবে। এটি আর ফেরানো যাবে না।",
            confirmLabel = "বাতিল করুন",
            reasonLabel = "কারণ (ঐচ্ছিক)",
            isWorking = state.isWorking,
            onConfirm = viewModel::cancelPurchase,
            onDismiss = viewModel::dismissCancelDialog
        )
    }
}
