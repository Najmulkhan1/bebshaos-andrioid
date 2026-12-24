package com.bebshaos.app.ui.khata

import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.bsTextFieldColors
import com.bebshaos.app.ui.theme.BsColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.AppPaymentMethod
import com.bebshaos.app.domain.model.KhataTransaction
import com.bebshaos.app.domain.model.PaymentRecord
import com.bebshaos.app.ui.components.EmptyStateView
import com.bebshaos.app.ui.components.ErrorBanner
import java.math.BigDecimal
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerKhataScreen(
    viewModel: KhataViewModel,
    onNavigateBack: () -> Unit,
    onOpenDetails: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BsColors.Canvas, scrolledContainerColor = BsColors.Canvas),
                title = {
                    Column {
                        Text(viewModel.customerName, fontWeight = FontWeight.Bold)
                        Text(
                            "গ্রাহকের খাতা",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    if (onOpenDetails != null) {
                        androidx.compose.material3.TextButton(onClick = onOpenDetails) { Text("বিস্তারিত") }
                    }
                    IconButton(onClick = { viewModel.loadKhata(); viewModel.loadPayments() }, enabled = !state.isLoading) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        } else {
                            Icon(imageVector = Icons.Outlined.Refresh, contentDescription = "আবার লোড করুন")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                containerColor = BsColors.Brand,
                contentColor = Color.White,
                onClick = { viewModel.showPaymentDialog() },
                icon = { Icon(Icons.Outlined.Payment, contentDescription = null) },
                text = { Text("টাকা জমা নিন") }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            state.errorMessage?.let { error ->
                ErrorBanner(
                    errorMessage = error,
                    modifier = Modifier.padding(16.dp)
                )
            }

            state.paymentSuccessMessage?.let { successMsg ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = successMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Customer Balance Summary Card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "মোট বকেয়া",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val outstanding = state.khata?.outstanding ?: BigDecimal.ZERO
                    Text(
                        text = "৳ ${String.format(Locale.US, "%,.2f", outstanding)}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (outstanding > BigDecimal.ZERO) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "শুরুর বাকি: ৳ ${String.format(Locale.US, "%,.2f", state.khata?.openingBalance ?: BigDecimal.ZERO)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "মোট লেনদেন: ${state.khata?.total ?: 0}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Tab Selector: Ledger Transactions vs Payment Receipts
            TabRow(selectedTabIndex = selectedTabIndex) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("লেনদেন (${state.khata?.transactions?.size ?: 0})") }
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = { Text("জমা (${state.payments.size})") }
                )
            }

            when (selectedTabIndex) {
                0 -> {
                    val txs = state.khata?.transactions ?: emptyList()
                    if (txs.isEmpty() && !state.isLoading) {
                        EmptyStateView(message = "এই গ্রাহকের কোনো লেনদেন নেই")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(txs, key = { it.id }) { tx ->
                                KhataTransactionCard(tx = tx)
                            }
                        }
                    }
                }
                1 -> {
                    if (state.payments.isEmpty() && !state.isLoading) {
                        EmptyStateView(message = "এই গ্রাহক এখনো কোনো টাকা জমা দেননি")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.payments, key = { it.id }) { payment ->
                                PaymentHistoryCard(payment = payment)
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isPaymentDialogVisible) {
        PaymentCollectionDialog(
            state = state,
            onAmountChange = viewModel::onPaymentAmountChanged,
            onMethodChange = viewModel::onPaymentMethodChanged,
            onReferenceChange = viewModel::onPaymentReferenceChanged,
            onNoteChange = viewModel::onPaymentNoteChanged,
            onBranchSelect = viewModel::onBranchSelected,
            onConfirm = viewModel::submitPayment,
            onDismiss = viewModel::dismissPaymentDialog
        )
    }
}

@Composable
fun KhataTransactionCard(tx: KhataTransaction) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tx.entryNumber,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tx.date.take(10),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!tx.description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tx.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("বেচা", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (tx.debit > BigDecimal.ZERO) "৳ ${String.format(Locale.US, "%,.2f", tx.debit)}" else "-",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tx.debit > BigDecimal.ZERO) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                }

                Column {
                    Text("জমা", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (tx.credit > BigDecimal.ZERO) "৳ ${String.format(Locale.US, "%,.2f", tx.credit)}" else "-",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tx.credit > BigDecimal.ZERO) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text("জের", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "৳ ${String.format(Locale.US, "%,.2f", tx.runningBalance)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentHistoryCard(payment: PaymentRecord) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = payment.paymentNumber,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = payment.createdAt?.take(10) ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "মাধ্যম: ${payment.method}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "৳ ${String.format(Locale.US, "%,.2f", payment.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (!payment.reference.isNullOrBlank()) {
                Text(
                    text = "রেফারেন্স: ${payment.reference}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentCollectionDialog(
    state: KhataUiState,
    onAmountChange: (String) -> Unit,
    onMethodChange: (AppPaymentMethod) -> Unit,
    onReferenceChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onBranchSelect: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var branchExpanded by remember { mutableStateOf(false) }
    var methodExpanded by remember { mutableStateOf(false) }

    val maxDue = state.khata?.outstanding ?: BigDecimal.ZERO
    val enteredAmount = state.paymentAmount.toDoubleOrNull()
    val isAmountPositive = enteredAmount != null && enteredAmount > 0.0
    val isExceedingDue = maxDue > BigDecimal.ZERO && enteredAmount != null && BigDecimal(state.paymentAmount) > maxDue
    val isAmountValid = isAmountPositive && !isExceedingDue

    AlertDialog(
        onDismissRequest = { if (!state.isSubmittingPayment) onDismiss() },
        title = { Text("টাকা জমা") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Branch Selector
                ExposedDropdownMenuBox(
                    expanded = branchExpanded,
                    onExpandedChange = { branchExpanded = !branchExpanded }
                ) {
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = state.branches.firstOrNull { it.id == state.selectedBranchId }?.name ?: "শাখা নির্বাচন করুন",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("শাখা") },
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
                                    onBranchSelect(branch.id)
                                    branchExpanded = false
                                }
                            )
                        }
                    }
                }

                // Amount
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = state.paymentAmount,
                    onValueChange = onAmountChange,
                    label = { Text("টাকা (৳)") },
                    isError = isExceedingDue,
                    supportingText = {
                        if (isExceedingDue) {
                            Text(
                                text = "বকেয়া পরিমাণের (৳ ${String.format(Locale.US, "%,.2f", maxDue)}) চেয়ে বেশি দেওয়া যাবে না",
                                color = MaterialTheme.colorScheme.error
                            )
                        } else if (maxDue > BigDecimal.ZERO) {
                            Text(
                                text = "সর্বোচ্চ বকেয়া: ৳ ${String.format(Locale.US, "%,.2f", maxDue)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Payment Method
                ExposedDropdownMenuBox(
                    expanded = methodExpanded,
                    onExpandedChange = { methodExpanded = !methodExpanded }
                ) {
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = state.selectedMethod.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("পেমেন্ট মাধ্যম") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = methodExpanded,
                        onDismissRequest = { methodExpanded = false }
                    ) {
                        AppPaymentMethod.values().forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method.displayName) },
                                onClick = {
                                    onMethodChange(method)
                                    methodExpanded = false
                                }
                            )
                        }
                    }
                }

                // Reference
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = state.paymentReference,
                    onValueChange = onReferenceChange,
                    label = { Text("রেফারেন্স বা TrxID (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Note
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = state.paymentNote,
                    onValueChange = onNoteChange,
                    label = { Text("নোট (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(BsRadius.control),
                onClick = onConfirm,
                enabled = !state.isSubmittingPayment && isAmountValid
            ) {
                if (state.isSubmittingPayment) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("জমা নিশ্চিত করুন")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.isSubmittingPayment
            ) {
                Text("বাতিল")
            }
        }
    )
}
