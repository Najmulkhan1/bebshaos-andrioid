package com.bebshaos.app.ui.barcode

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsRadius
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.printer.PrinterPaperWidth
import com.bebshaos.app.ui.components.ChoiceChips
import com.bebshaos.app.ui.components.FormField
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.theme.BronzePrimary
import com.bebshaos.app.ui.theme.ErrorRed
import com.bebshaos.app.util.Code128

/** Draws a Code 128 barcode from module widths, scaled to the available width. */
@Composable
fun Code128Preview(text: String, modifier: Modifier = Modifier) {
    val modules = Code128.encode(text)
    val total = modules.sum() + 20 // 10-module quiet zone on each side
    Canvas(modifier = modifier.background(Color.White)) {
        val unit = size.width / total
        var x = unit * 10
        modules.forEachIndexed { i, w ->
            if (i % 2 == 0) drawRect(Color.Black, topLeft = Offset(x, 0f), size = Size(unit * w, size.height))
            x += unit * w
        }
    }
}

@Composable
fun BarcodeLabelScreen(viewModel: BarcodeLabelViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        viewModel.loadPairedPrinters(context)
    }
    LaunchedEffect(Unit) { viewModel.loadPairedPrinters(context) }

    ManageScaffold(
        title = "বারকোড লেবেল",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionCard(title = "পণ্য বেছে নিন") {
                FormField(state.search, viewModel::onSearchChange, "নাম, SKU বা বারকোড")
                state.filteredProducts.forEach { p ->
                    val selected = p.id == state.selectedProduct?.id
                    Text(
                        (if (selected) "✓ " else "") + p.name,
                        color = if (selected) BronzePrimary else Color.Unspecified,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.fillMaxWidth().clickable { viewModel.selectProduct(p) }.padding(vertical = 6.dp)
                    )
                }
            }

            state.selectedProduct?.let { product ->
                SectionCard(title = "লেবেল") {
                    FormField(state.barcodeText, viewModel::onBarcodeChange, "বারকোড")
                    if (state.isBarcodeValid) {
                        Column(
                            modifier = Modifier.fillMaxWidth().background(Color.White).padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(product.name, color = Color.Black, fontWeight = FontWeight.Bold)
                            Code128Preview(state.barcodeText, modifier = Modifier.fillMaxWidth().height(70.dp))
                            Text(state.barcodeText, color = Color.Black, fontSize = 12.sp)
                        }
                    } else {
                        Text("শুধু ইংরেজি অক্ষর, সংখ্যা ও সাধারণ চিহ্ন (সর্বোচ্চ ৬০টি) দিয়ে বারকোড হয়", color = ErrorRed, fontSize = 12.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("দাম দেখাবে", modifier = Modifier.weight(1f))
                        Switch(checked = state.showPrice, onCheckedChange = viewModel::onShowPriceChange)
                    }
                    FormField(state.copiesText, viewModel::onCopiesChange, "কয়টি লেবেল", numeric = true, modifier = Modifier.width(160.dp))
                }
            }

            SectionCard(title = "প্রিন্টার") {
                if (state.missingPermissions.isNotEmpty()) {
                    Text("প্রিন্ট করতে ব্লুটুথ অনুমতি লাগবে", fontSize = 13.sp)
                    OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = { permissionLauncher.launch(state.missingPermissions.toTypedArray()) }) { Text("অনুমতি দিন") }
                } else if (state.pairedDevices.isEmpty()) {
                    Text("কোনো পেয়ার করা প্রিন্টার নেই। ফোনের ব্লুটুথ সেটিংস থেকে প্রিন্টার পেয়ার করুন।", fontSize = 13.sp)
                    OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = { viewModel.loadPairedPrinters(context) }) { Text("আবার খুঁজুন") }
                } else {
                    ChoiceChips(state.pairedDevices, state.selectedDevice, { it.name }, viewModel::selectDevice)
                }
                ChoiceChips(PrinterPaperWidth.entries, state.paperWidth, { "${it.widthMm} মিমি" }, viewModel::selectPaperWidth)
            }

            state.errorMessage?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
            Button(
                shape = RoundedCornerShape(BsRadius.control),
                onClick = { viewModel.print(context) },
                enabled = !state.isPrinting && state.selectedProduct != null && state.isBarcodeValid,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (state.isPrinting) "প্রিন্ট হচ্ছে..." else "লেবেল প্রিন্ট করুন") }
        }
    }
}
