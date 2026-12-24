package com.bebshaos.app.ui.product

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsRadius
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.bebshaos.app.ui.components.ChoiceChips
import com.bebshaos.app.ui.components.ConfirmActionDialog
import com.bebshaos.app.ui.components.FormField
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.components.formatTaka

@Composable
fun ProductArchiveScreen(viewModel: ProductArchiveViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val archiving = state.tab == ProductArchiveTab.ACTIVE

    ManageScaffold(
        title = "পণ্য আর্কাইভ ও রিস্টোর",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChips(
                    options = ProductArchiveTab.entries,
                    selected = state.tab,
                    label = { it.label },
                    onSelect = viewModel::selectTab
                )
                FormField(value = state.search, onValueChange = viewModel::onSearchChange, label = "পণ্য খুঁজুন")
            }
            ScreenStateBox(
                isLoading = state.isLoading,
                errorMessage = state.errorMessage,
                isEmpty = state.products.isEmpty(),
                emptyMessage = if (archiving) "কোনো সক্রিয় পণ্য নেই" else "কোনো আর্কাইভ করা পণ্য নেই",
                padding = PaddingValues(0.dp),
                onRetry = viewModel::load
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.products, key = { it.id }) { p ->
                        SectionCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        listOfNotNull(p.sku, p.barcode).joinToString(" • ").ifBlank { "—" } +
                                            "  ${formatTaka(p.sellingPrice)}",
                                        fontSize = 12.sp
                                    )
                                }
                                OutlinedButton(
                                    shape = RoundedCornerShape(BsRadius.control),
                                    onClick = { viewModel.requestToggle(p) },
                                    enabled = state.workingProductId == null
                                ) { Text(if (archiving) "আর্কাইভ" else "রিস্টোর") }
                            }
                        }
                    }
                }
            }
        }
    }

    state.pendingAction?.let { product ->
        ConfirmActionDialog(
            title = if (archiving) "পণ্য আর্কাইভ করবেন?" else "পণ্য রিস্টোর করবেন?",
            message = if (archiving) {
                "${product.name} বিক্রি ও স্টকের তালিকা থেকে সরে যাবে। পুরোনো বিক্রির হিসাব থেকে যাবে, পরে রিস্টোর করা যাবে।"
            } else {
                "${product.name} আবার বিক্রির তালিকায় ফিরে আসবে।"
            },
            confirmLabel = if (archiving) "আর্কাইভ" else "রিস্টোর",
            isWorking = state.workingProductId != null,
            onConfirm = { viewModel.confirmToggle() },
            onDismiss = viewModel::dismissToggle
        )
    }
}
