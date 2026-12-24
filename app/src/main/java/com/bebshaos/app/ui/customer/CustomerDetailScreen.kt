package com.bebshaos.app.ui.customer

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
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
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.components.StatusPill
import com.bebshaos.app.ui.components.formatIsoDate
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.ui.theme.ErrorRed

@Composable
fun CustomerDetailScreen(
    viewModel: CustomerDetailViewModel,
    onNavigateBack: () -> Unit,
    onOpenKhata: () -> Unit,
    onOpenSale: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ManageScaffold(
        title = state.customerName.ifBlank { "গ্রাহক" },
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(title = "সারসংক্ষেপ") {
                LabelValueRow("মোট বিক্রি", formatTaka(state.totalSales), bold = true)
                LabelValueRow("বিক্রি থেকে বাকি", formatTaka(state.totalDue), valueColor = ErrorRed)
                LabelValueRow("বিক্রির সংখ্যা", state.sales.size.toString())
                if (state.isArchived) Text("এই গ্রাহক আর্কাইভ করা হয়েছে", color = ErrorRed, fontSize = 13.sp)
            }
            OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = onOpenKhata, modifier = Modifier.fillMaxWidth()) { Text("খাতা ও টাকা আদায়") }

            SectionCard(title = "বিক্রির ইতিহাস") {
                when {
                    state.isLoading -> Text("লোড হচ্ছে...", fontSize = 13.sp)
                    state.errorMessage != null -> Text(state.errorMessage!!, color = ErrorRed, fontSize = 13.sp)
                    state.sales.isEmpty() -> Text("কোনো বিক্রি নেই", fontSize = 13.sp)
                }
                state.sales.forEach { sale ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenSale(sale.id) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sale.saleNumber, fontWeight = FontWeight.SemiBold)
                            Text(formatIsoDate(sale.createdAt), fontSize = 12.sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(formatTaka(sale.totalAmount))
                            StatusPill(sale.status)
                        }
                    }
                }
            }

            Button(
                shape = RoundedCornerShape(BsRadius.control),
                onClick = viewModel::showArchiveDialog,
                enabled = !state.isArchived && !state.isWorking,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                modifier = Modifier.fillMaxWidth()
            ) { Text("গ্রাহক আর্কাইভ করুন") }
        }
    }

    if (state.isArchiveDialogVisible) {
        ConfirmActionDialog(
            title = "গ্রাহক আর্কাইভ করবেন?",
            message = "গ্রাহক তালিকা ও POS থেকে সরে যাবে। খাতা ও পুরোনো বিক্রির হিসাব থেকে যাবে।",
            confirmLabel = "আর্কাইভ",
            isWorking = state.isWorking,
            onConfirm = { viewModel.archive() },
            onDismiss = viewModel::dismissArchiveDialog
        )
    }
}
