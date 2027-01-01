package com.bebshaos.app.ui.inventory

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsRadius
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.bebshaos.app.ui.components.FormField
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.theme.BronzePrimary
import com.bebshaos.app.ui.theme.ErrorRed

@Composable
fun StockOperationsScreen(viewModel: StockOperationsViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isTransfer = state.mode == StockOperationMode.TRANSFER

    ManageScaffold(
        title = "স্টক আউট ও ট্রান্সফার",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ChoiceChips(StockOperationMode.entries, state.mode, { it.label }, viewModel::selectMode)

            SectionCard(title = if (isTransfer) "কোন শাখা থেকে" else "শাখা") {
                ChoiceChips(state.branches, state.branches.firstOrNull { it.id == state.fromBranchId }, { it.name }, { viewModel.selectFromBranch(it.id) })
            }
            if (isTransfer) {
                SectionCard(title = "কোন শাখায়") {
                    val targets = state.branches.filter { it.id != state.fromBranchId }
                    if (targets.isEmpty()) Text("ট্রান্সফারের জন্য অন্তত দুটি শাখা লাগবে", fontSize = 13.sp)
                    ChoiceChips(targets, targets.firstOrNull { it.id == state.toBranchId }, { it.name }, { viewModel.selectToBranch(it.id) })
                }
            }

            SectionCard(title = "পণ্য যোগ করুন") {
                FormField(state.productSearch, viewModel::onProductSearch, "নাম, SKU বা বারকোড")
                state.filteredProducts.forEach { p ->
                    val selected = p.id == state.selectedProductId
                    Text(
                        text = (if (selected) "✓ " else "") + p.name,
                        color = if (selected) BronzePrimary else androidx.compose.ui.graphics.Color.Unspecified,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.fillMaxWidth().clickable { viewModel.selectProduct(p.id) }.padding(vertical = 6.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormField(state.quantityText, viewModel::onQuantityChange, "পরিমাণ", numeric = true, modifier = Modifier.width(140.dp))
                    OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = viewModel::addLine) { Text("যোগ করুন") }
                }
            }

            if (state.lines.isNotEmpty()) {
                SectionCard(title = "তালিকা") {
                    state.lines.forEach { line ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${line.productName} — ${com.bebshaos.app.util.Quantities.text(line.quantity)}", modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.removeLine(line.productId) }) {
                                Icon(Icons.Outlined.Close, contentDescription = "সরান")
                            }
                        }
                    }
                }
            }

            FormField(state.note, viewModel::onNoteChange, if (isTransfer) "নোট (ঐচ্ছিক)" else "কারণ / নোট", singleLine = false)
            state.errorMessage?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
            Button(shape = RoundedCornerShape(BsRadius.control), onClick = viewModel::submit, enabled = !state.isSubmitting, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.isSubmitting) "অপেক্ষা করুন..." else if (isTransfer) "ট্রান্সফার করুন" else "স্টক আউট করুন")
            }
            Text("এই কাজ সার্ভারে সাথে সাথে স্টক বদলায়, তাই ইন্টারনেট লাগবে।", fontSize = 12.sp)
        }
    }
}
