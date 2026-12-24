package com.bebshaos.app.ui.receipt

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.util.Jewellery
import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.printer.PrinterPaperWidth
import com.bebshaos.app.ui.components.FullScreenLoading

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScreen(
    viewModel: ReceiptViewModel,
    onNavigateBack: () -> Unit,
    onNewSale: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Receipt Details (রসিদ বিবরণ)") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refreshDevices() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Bluetooth")
                    }
                }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        if (uiState.isLoading) {
            FullScreenLoading()
        } else if (!uiState.errorMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Error: ${uiState.errorMessage}",
                    color = MaterialTheme.colorScheme.error
                )
            }
        } else if (uiState.sale == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("No sale receipt loaded.")
            }
        } else {
            val sale = uiState.sale!!

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Thermal Receipt Preview Container
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.organizationName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (sale.branchName != null) {
                            Text(
                                text = "Branch: ${sale.branchName}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = "Sale #: ${sale.saleNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace
                        )
                        if (sale.completedAt != null) {
                            Text(
                                text = "Date: ${com.bebshaos.app.util.DisplayDates.receiptDateTime(sale.completedAt)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))

                        // Customer Details
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Customer:",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = sale.customerName ?: "Walk-in Customer",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))

                        // Items Breakdown
                        sale.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${item.productName} x${item.quantity.toInt()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "৳ ${item.lineTotal.toPlainString()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            item.metal?.let { m ->
                                fun taka(v: java.math.BigDecimal) = "৳${v.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString()}"
                                val charges = listOfNotNull(
                                    m.ratePerBhori?.let { "রেট/ভরি ${taka(it)}" },
                                    m.makingCharge?.takeIf { it.signum() > 0 }?.let { "মজুরি ${taka(it)}" },
                                    m.stonePrice?.takeIf { it.signum() > 0 }?.let { "পাথর ${taka(it)}" }
                                ).joinToString(" · ")
                                Text(
                                    text = "${Jewellery.metalLabel(m.type, m.purity)} · ${Jewellery.weightLabel(m.weightGrams)}" +
                                        if (charges.isEmpty()) "" else "\n$charges",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))

                        // Totals Summary
                        if (sale.discountAmount.signum() > 0 || sale.taxAmount.signum() > 0) {
                            listOfNotNull(
                                "Subtotal:" to "৳ ${sale.subtotal.toPlainString()}",
                                ("Discount:" to "− ৳ ${sale.discountAmount.toPlainString()}").takeIf { sale.discountAmount.signum() > 0 },
                                ("VAT:" to "৳ ${sale.taxAmount.toPlainString()}").takeIf { sale.taxAmount.signum() > 0 }
                            ).forEach { (label, amount) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(text = label)
                                    Text(text = amount)
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Total Amount:", fontWeight = FontWeight.Bold)
                            Text(
                                text = "৳ ${sale.totalAmount.toPlainString()}",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Paid Amount:")
                            Text(text = "৳ ${sale.paidAmount.toPlainString()}")
                        }
                        if (sale.dueAmount.signum() > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Due Balance:",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "৳ ${sale.dueAmount.toPlainString()}",
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // Bluetooth Printer Controls
                Text(
                    text = "Bluetooth ESC/POS Printer (থার্মাল প্রিন্টার)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.paperWidth == PrinterPaperWidth.WIDTH_58MM,
                        onClick = { viewModel.setPaperWidth(PrinterPaperWidth.WIDTH_58MM) },
                        label = { Text("58mm Paper") }
                    )
                    FilterChip(
                        selected = uiState.paperWidth == PrinterPaperWidth.WIDTH_80MM,
                        onClick = { viewModel.setPaperWidth(PrinterPaperWidth.WIDTH_80MM) },
                        label = { Text("80mm Paper") }
                    )
                }

                if (uiState.pairedDevices.isEmpty()) {
                    Text(
                        text = "No paired Bluetooth printers found. Pair in Android Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                } else {
                    Text(
                        text = "Selected Printer: ${uiState.selectedDevice?.name ?: "None"}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!uiState.printError.isNullOrBlank()) {
                    Text(
                        text = "Print Error: ${uiState.printError}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (uiState.isPrintSuccess) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Receipt printed successfully!",
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Button(
                    onClick = { viewModel.printReceipt(context) },
                    enabled = !uiState.isPrinting && uiState.selectedDevice != null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uiState.isPrinting) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Printing...")
                    } else {
                        Icon(Icons.Default.Print, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Print Thermal Receipt")
                    }
                }

                OutlinedButton(
                    onClick = onNewSale,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Start New Sale (POS)")
                }
            }
        }
    }
}
