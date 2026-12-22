package com.bebshaos.app.ui.purchase

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsNotice
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsTopBar
import com.bebshaos.app.ui.theme.BsType
import com.bebshaos.app.ui.theme.bsTextFieldColors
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.sp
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
            BsTopBar(
                title = "ক্রয়",
                subtitle = if (state.purchases.isNotEmpty()) "${state.purchases.size} টি" else null,
                onBack = onNavigateBack,
                actions = {
                    IconButton(onClick = { viewModel.loadPurchases() }, enabled = !state.isLoading) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = BsColors.Brand
                            )
                        } else {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = "রিফ্রেশ", tint = BsColors.InkSecondary)
                        }
                    }
                    BsPrimaryButton(
                        text = "নতুন ক্রয়",
                        leadingIcon = Icons.Default.Add,
                        onClick = { viewModel.showCreatePurchaseDialog() },
                        modifier = Modifier.padding(end = 8.dp).height(40.dp)
                    )
                }
            )
        },
        containerColor = BsColors.Canvas,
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
                BsNotice(
                    text = success,
                    tone = BsTone.Success,
                    modifier = Modifier.padding(16.dp)
                )
            }

            if (state.purchases.isEmpty() && !state.isLoading) {
                EmptyStateView(message = "এখনো কোনো ক্রয় নেই। নতুন মাল কিনলে \"নতুন ক্রয়\" চাপুন।")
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
            onAddItem = { product, qty, cost, opts ->
                viewModel.addProductItem(
                    product, qty, cost,
                    unitFactor = opts.unitFactor,
                    batchNo = opts.batchNo,
                    expiryDate = opts.expiryDate,
                    manufactureDate = opts.manufactureDate
                )
            },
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
    BsCard(onClick = onClick, contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = purchase.supplierName ?: "সাধারণ সরবরাহকারী",
                    style = MaterialTheme.typography.titleSmall,
                    color = BsColors.Ink
                )
                Text(
                    text = listOfNotNull(
                        purchase.purchaseNumber,
                        purchase.branchName,
                        purchase.createdAt?.take(10)
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = BsColors.InkMuted
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "৳ ${String.format(Locale.US, "%,.2f", purchase.total)}",
                    style = BsType.Amount,
                    color = BsColors.Ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                BsBadge(text = purchaseStatusLabel(purchase.status), tone = purchaseStatusTone(purchase.status))
            }
        }
    }
}

private fun purchaseStatusLabel(status: String): String = when (status.uppercase()) {
    "RECEIVED", "COMPLETED" -> "গৃহীত"
    "PENDING", "DRAFT" -> "অপেক্ষমাণ"
    "CANCELLED", "CANCELED" -> "বাতিল"
    "PARTIAL" -> "আংশিক"
    "OFFLINE_PENDING" -> "সিঙ্ক বাকি"
    else -> status
}

private fun purchaseStatusTone(status: String): BsTone = when (status.uppercase()) {
    "RECEIVED", "COMPLETED" -> BsTone.Success
    "PENDING", "DRAFT", "PARTIAL", "OFFLINE_PENDING" -> BsTone.Warning
    "CANCELLED", "CANCELED" -> BsTone.Danger
    else -> BsTone.Neutral
}

/** Pack and batch details for one purchase line. */
data class PurchaseLineOptions(
    val unitFactor: Int = 1,
    val batchNo: String? = null,
    val expiryDate: String? = null,
    val manufactureDate: String? = null
)

/** Parses YYYY-MM-DD; null when blank or not a real date. */
private fun parseIsoDate(value: String): java.time.LocalDate? =
    runCatching { java.time.LocalDate.parse(value.trim()) }.getOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePurchaseDialog(
    state: PurchaseUiState,
    onBranchSelected: (String) -> Unit,
    onSupplierSelected: (String?) -> Unit,
    onAddItem: (Product, Double, Double, PurchaseLineOptions) -> Unit,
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
    var itemFactor by remember { mutableStateOf(1) }
    var batchNo by remember { mutableStateOf("") }
    var expiryDate by remember { mutableStateOf("") }
    var manufactureDate by remember { mutableStateOf("") }
    var lineError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!state.isSubmittingPurchase) onDismiss() },
        containerColor = BsColors.Surface,
        shape = RoundedCornerShape(BsRadius.sheet),
        title = { Text("নতুন ক্রয়", style = MaterialTheme.typography.titleLarge) },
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
                        colors = bsTextFieldColors(),
                        shape = RoundedCornerShape(BsRadius.control),
                        value = state.branches.firstOrNull { it.id == state.selectedBranchId }?.name ?: "শাখা বাছুন",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("শাখা *") },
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
                        colors = bsTextFieldColors(),
                        shape = RoundedCornerShape(BsRadius.control),
                        value = state.suppliers.firstOrNull { it.id == state.selectedSupplierId }?.name ?: "সাধারণ সরবরাহকারী",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("সরবরাহকারী (ঐচ্ছিক)") },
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
                            text = { Text("কোনোটি না") },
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
                BsCard(
                    color = BsColors.SurfaceSunken,
                    borderColor = BsColors.Border,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column {
                        Text("পণ্য যোগ করুন", style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
                        Spacer(modifier = Modifier.height(6.dp))

                        ExposedDropdownMenuBox(
                            expanded = productExpanded,
                            onExpandedChange = { productExpanded = !productExpanded }
                        ) {
                            OutlinedTextField(
                                colors = bsTextFieldColors(),
                                shape = RoundedCornerShape(BsRadius.control),
                                value = selectedProduct?.name ?: "পণ্য বাছুন",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("পণ্য") },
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
                                            itemFactor = 1
                                            batchNo = ""
                                            expiryDate = ""
                                            manufactureDate = ""
                                            lineError = null
                                            productExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        val packs = selectedProduct?.units.orEmpty()
                        val baseLabel = com.bebshaos.app.util.PharmacyText.baseUnitLabel(selectedProduct?.unit)
                        if (packs.isNotEmpty()) {
                            // Buy by piece or by pack; the cost follows so the per-piece cost stays the same.
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (listOf(1 to baseLabel) + packs.map { it.factor to "${it.name} (${it.factor})" }).forEach { (factor, label) ->
                                    BsChip(
                                        label = label,
                                        selected = itemFactor == factor,
                                        onClick = {
                                            val perPiece = (itemCost.toDoubleOrNull() ?: 0.0) / itemFactor
                                            itemFactor = factor
                                            if (perPiece > 0) {
                                                itemCost = java.math.BigDecimal.valueOf(perPiece * factor)
                                                    .setScale(2, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                                            }
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                colors = bsTextFieldColors(),
                                shape = RoundedCornerShape(BsRadius.control),
                                value = itemQty,
                                onValueChange = { itemQty = it },
                                label = { Text(if (itemFactor > 1) "কয়টি ${packs.firstOrNull { it.factor == itemFactor }?.name ?: "প্যাক"}" else "পরিমাণ") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                colors = bsTextFieldColors(),
                                shape = RoundedCornerShape(BsRadius.control),
                                value = itemCost,
                                onValueChange = { itemCost = it },
                                label = { Text(if (itemFactor > 1) "প্রতি ${packs.firstOrNull { it.factor == itemFactor }?.name ?: "প্যাক"} দাম (৳)" else "একক দাম (৳)") },
                                singleLine = true,
                                modifier = Modifier.weight(1.5f)
                            )
                        }
                        if (itemFactor > 1) {
                            val pieces = (itemQty.toDoubleOrNull() ?: 0.0) * itemFactor
                            Text(
                                "= ${java.math.BigDecimal.valueOf(pieces).stripTrailingZeros().toPlainString()} $baseLabel",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (selectedProduct?.trackBatch == true) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("ব্যাচ ও মেয়াদ", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            OutlinedTextField(
                                colors = bsTextFieldColors(),
                                shape = RoundedCornerShape(BsRadius.control),
                                value = batchNo,
                                onValueChange = { batchNo = it.take(64) },
                                label = { Text("ব্যাচ নম্বর *") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    colors = bsTextFieldColors(),
                                    shape = RoundedCornerShape(BsRadius.control),
                                    value = expiryDate,
                                    onValueChange = { expiryDate = it.take(10) },
                                    label = { Text("মেয়াদ *") },
                                    placeholder = { Text("2027-06-30") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    colors = bsTextFieldColors(),
                                    shape = RoundedCornerShape(BsRadius.control),
                                    value = manufactureDate,
                                    onValueChange = { manufactureDate = it.take(10) },
                                    label = { Text("উৎপাদন") },
                                    placeholder = { Text("ঐচ্ছিক") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text("তারিখ লিখুন বছর-মাস-দিন হিসেবে, যেমন 2027-06-30", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        lineError?.let {
                            Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedButton(
                            shape = RoundedCornerShape(BsRadius.control),
                            onClick = {
                                val p = selectedProduct ?: return@OutlinedButton
                                val q = itemQty.toDoubleOrNull() ?: return@OutlinedButton
                                val c = itemCost.toDoubleOrNull() ?: return@OutlinedButton
                                if (q <= 0 || c < 0) return@OutlinedButton
                                if (itemFactor > 1 && q % 1.0 != 0.0) {
                                    lineError = "প্যাকের সংখ্যা পূর্ণ সংখ্যায় দিন।"
                                    return@OutlinedButton
                                }
                                if (p.trackBatch) {
                                    val expiry = parseIsoDate(expiryDate)
                                    when {
                                        batchNo.isBlank() -> { lineError = "ব্যাচ নম্বর দিন।"; return@OutlinedButton }
                                        expiry == null -> { lineError = "মেয়াদের তারিখ ঠিকভাবে দিন (যেমন 2027-06-30)।"; return@OutlinedButton }
                                        expiry.isBefore(java.time.LocalDate.now()) -> { lineError = "মেয়াদ শেষ হওয়া মাল কেনা যাবে না।"; return@OutlinedButton }
                                        manufactureDate.isNotBlank() && parseIsoDate(manufactureDate) == null -> {
                                            lineError = "উৎপাদনের তারিখ ঠিকভাবে দিন বা খালি রাখুন।"; return@OutlinedButton
                                        }
                                    }
                                }
                                onAddItem(
                                    p, q, c,
                                    PurchaseLineOptions(
                                        unitFactor = itemFactor,
                                        batchNo = batchNo.takeIf { p.trackBatch },
                                        expiryDate = expiryDate.takeIf { p.trackBatch },
                                        manufactureDate = manufactureDate.takeIf { p.trackBatch }
                                    )
                                )
                                selectedProduct = null
                                itemQty = "1"
                                itemCost = ""
                                itemFactor = 1
                                batchNo = ""
                                expiryDate = ""
                                manufactureDate = ""
                                lineError = null
                            },
                            enabled = selectedProduct != null && itemQty.toDoubleOrNull() != null && itemCost.toDoubleOrNull() != null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("তালিকায় যোগ করুন")
                        }
                    }
                }

                // Current Items List
                Text("তালিকায় পণ্য (${state.draftItems.size})", style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
                state.draftItems.forEach { line ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(line.productName, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${line.quantity.stripTrailingZeros().toPlainString()}${line.packName?.let { " $it" } ?: ""} × ৳${line.unitCost} = ৳${String.format(Locale.US, "%,.2f", line.totalCost)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (line.batchNo != null) {
                                Text(
                                    "ব্যাচ ${line.batchNo} · মেয়াদ ${line.expiryDate.orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(onClick = { onRemoveItem(line.productId) }) {
                            Icon(Icons.Default.Delete, contentDescription = "বাদ দিন", tint = BsColors.Danger)
                        }
                    }
                }

                HorizontalDivider()

                // Overall Discount, Tax, Freight
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        shape = RoundedCornerShape(BsRadius.control),
                        value = state.purchaseDiscount,
                        onValueChange = onDiscountChange,
                        label = { Text("ডিসকাউন্ট (৳)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        shape = RoundedCornerShape(BsRadius.control),
                        value = state.purchaseTax,
                        onValueChange = onTaxChange,
                        label = { Text("ভ্যাট / ট্যাক্স (৳)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    shape = RoundedCornerShape(BsRadius.control),
                    value = state.purchaseFreight,
                    onValueChange = onFreightChange,
                    label = { Text("পরিবহন খরচ (৳)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    shape = RoundedCornerShape(BsRadius.control),
                    value = state.purchaseNote,
                    onValueChange = onNoteChange,
                    label = { Text("নোট (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                BsCard(
                    color = BsColors.BrandSubtle,
                    borderColor = BsColors.BrandBorder,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("সর্বমোট", style = MaterialTheme.typography.titleSmall, color = BsColors.Ink)
                        Text(
                            "৳ ${String.format(Locale.US, "%,.2f", state.grandTotal)}",
                            style = BsType.AmountLarge,
                            color = BsColors.BrandStrong
                        )
                    }
                }
            }
        },
        confirmButton = {
            BsPrimaryButton(
                text = "ক্রয় নিশ্চিত করুন",
                onClick = onConfirm,
                enabled = state.draftItems.isNotEmpty(),
                loading = state.isSubmittingPurchase
            )
        },
        dismissButton = {
            BsTextButton(text = "বাতিল", onClick = onDismiss, enabled = !state.isSubmittingPurchase)
        }
    )
}
