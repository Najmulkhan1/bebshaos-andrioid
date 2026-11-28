package com.bebshaos.app.ui.purchase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.PurchaseRecord
import com.bebshaos.app.ui.components.EmptyStateView
import com.bebshaos.app.ui.components.ErrorBanner
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseListScreen(
    viewModel: PurchaseViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onPurchaseClick: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Purchases (ক্রয়)") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadPurchases() }, enabled = !state.isLoading) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.showCreatePurchaseDialog() }) {
                Icon(Icons.Default.Add, contentDescription = "New Purchase")
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            state.errorMessage?.let {
                ErrorBanner(errorMessage = it, modifier = Modifier.padding(16.dp))
            }

            state.purchaseSuccessMessage?.let { success ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "✓ $success",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (state.purchases.isEmpty() && !state.isLoading) {
                EmptyStateView(message = "No purchases found. Tap + to record new stock purchase.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.purchases, key = { it.id }) { purchase ->
                        PurchaseItemCard(purchase = purchase, onClick = { onPurchaseClick(purchase.id) })
                    }
                }
            }
        }
    }

    if (state.isCreatePurchaseDialogVisible) {
        CreatePurchaseDialog(
            state = state,
            onBranchSelected = viewModel::onBranchSelected,
            onSupplierSelected = viewModel::onSupplierSelected,
            onAddItem = viewModel::addProductItem,
            onRemoveItem = viewModel::removeProductItem,
            onDiscountChange = viewModel::onDiscountChanged,
            onTaxChange = viewModel::onTaxChanged,
            onFreightChange = viewModel::onFreightChanged,
            onNoteChange = viewModel::onNoteChanged,
            onConfirm = viewModel::submitPurchase,
            onDismiss = viewModel::dismissCreatePurchaseDialog
        )
    }
}

@Composable
fun PurchaseItemCard(purchase: PurchaseRecord, onClick: () -> Unit = {}) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = purchase.purchaseNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = purchase.status,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Supplier: ${purchase.supplierName ?: "Walk-in Supplier"}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )

            purchase.branchName?.let {
                Text(
                    text = "Branch: $it",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = purchase.createdAt?.take(10) ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                Text(
                    text = "Total: ৳ ${String.format(Locale.US, "%,.2f", purchase.total)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePurchaseDialog(
    state: PurchaseUiState,
    onBranchSelected: (String) -> Unit,
    onSupplierSelected: (String?) -> Unit,
    onAddItem: (Product, Double, Double) -> Unit,
    onRemoveItem: (String) -> Unit,
    onDiscountChange: (String) -> Unit,
    onTaxChange: (String) -> Unit,
    onFreightChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var branchExpanded by remember { mutableStateOf(false) }
    var supplierExpanded by remember { mutableStateOf(false) }
    var productExpanded by remember { mutableStateOf(false) }

    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    var itemQty by remember { mutableStateOf("1") }
    var itemCost by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!state.isSubmittingPurchase) onDismiss() },
        title = { Text("Record New Purchase") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Branch Selector
                ExposedDropdownMenuBox(
                    expanded = branchExpanded,
                    onExpandedChange = { branchExpanded = !branchExpanded }
                ) {
                    OutlinedTextField(
                        value = state.branches.firstOrNull { it.id == state.selectedBranchId }?.name ?: "Select Branch",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Destination Branch *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = branchExpanded,
                        onDismissRequest = { branchExpanded = false }
                    ) {
                        state.branches.forEach { branch ->
                            DropdownMenuItem(
                                text = { Text(branch.name) },
                                onClick = {
                                    onBranchSelected(branch.id)
                                    branchExpanded = false
                                }
                            )
                        }
                    }
                }

                // Supplier Selector
                ExposedDropdownMenuBox(
                    expanded = supplierExpanded,
                    onExpandedChange = { supplierExpanded = !supplierExpanded }
                ) {
                    OutlinedTextField(
                        value = state.suppliers.firstOrNull { it.id == state.selectedSupplierId }?.name ?: "Walk-in Supplier",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Supplier (Optional)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = supplierExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = supplierExpanded,
                        onDismissRequest = { supplierExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("None (Walk-in)") },
                            onClick = {
                                onSupplierSelected(null)
                                supplierExpanded = false
                            }
                        )
                        state.suppliers.forEach { supplier ->
                            DropdownMenuItem(
                                text = { Text(supplier.name) },
                                onClick = {
                                    onSupplierSelected(supplier.id)
                                    supplierExpanded = false
                                }
                            )
                        }
                    }
                }

                // Add Line Item Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Add Item Line", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))

                        ExposedDropdownMenuBox(
                            expanded = productExpanded,
                            onExpandedChange = { productExpanded = !productExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedProduct?.name ?: "Select Product",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Product") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = productExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = productExpanded,
                                onDismissRequest = { productExpanded = false }
                            ) {
                                state.availableProducts.forEach { product ->
                                    DropdownMenuItem(
                                        text = { Text("${product.name} (৳${product.purchasePrice})") },
                                        onClick = {
                                            selectedProduct = product
                                            itemCost = product.purchasePrice.toString()
                                            productExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = itemQty,
                                onValueChange = { itemQty = it },
                                label = { Text("Qty") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = itemCost,
                                onValueChange = { itemCost = it },
                                label = { Text("Unit Cost (৳)") },
                                singleLine = true,
                                modifier = Modifier.weight(1.5f)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Button(
                            onClick = {
                                val p = selectedProduct ?: return@Button
                                val q = itemQty.toDoubleOrNull() ?: return@Button
                                val c = itemCost.toDoubleOrNull() ?: return@Button
                                if (q > 0 && c >= 0) {
                                    onAddItem(p, q, c)
                                    selectedProduct = null
                                    itemQty = "1"
                                    itemCost = ""
                                }
                            },
                            enabled = selectedProduct != null && itemQty.toDoubleOrNull() != null && itemCost.toDoubleOrNull() != null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add Line Item")
                        }
                    }
                }

                // Current Items List
                Text("Items (${state.draftItems.size})", fontWeight = FontWeight.SemiBold)
                state.draftItems.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(line.productName, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${line.quantity} × ৳${line.unitCost} = ৳${String.format(Locale.US, "%,.2f", line.totalCost)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = { onRemoveItem(line.productId) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                HorizontalDivider()

                // Overall Discount, Tax, Freight
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.purchaseDiscount,
                        onValueChange = onDiscountChange,
                        label = { Text("Discount (৳)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.purchaseTax,
                        onValueChange = onTaxChange,
                        label = { Text("Tax (৳)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = state.purchaseFreight,
                    onValueChange = onFreightChange,
                    label = { Text("Freight / Transport (৳)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = state.purchaseNote,
                    onValueChange = onNoteChange,
                    label = { Text("Purchase Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Grand Total:", fontWeight = FontWeight.Bold)
                        Text(
                            "৳ ${String.format(Locale.US, "%,.2f", state.grandTotal)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !state.isSubmittingPurchase && state.draftItems.isNotEmpty()
            ) {
                if (state.isSubmittingPurchase) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Confirm Purchase")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSubmittingPurchase) {
                Text("Cancel")
            }
        }
    )
}
