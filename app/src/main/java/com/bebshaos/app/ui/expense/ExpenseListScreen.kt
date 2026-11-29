package com.bebshaos.app.ui.expense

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
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.AppPaymentMethod
import com.bebshaos.app.domain.model.ExpenseRecord
import com.bebshaos.app.ui.components.EmptyStateView
import com.bebshaos.app.ui.components.ErrorBanner
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseListScreen(
    viewModel: ExpenseViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenCategories: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Expenses (খরচ)") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (onOpenCategories != null) {
                        androidx.compose.material3.TextButton(onClick = onOpenCategories) { Text("ক্যাটাগরি") }
                    }
                    IconButton(onClick = { viewModel.loadExpenses() }, enabled = !state.isLoading) {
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
            FloatingActionButton(onClick = { viewModel.showCreateExpenseDialog() }) {
                Icon(Icons.Default.Add, contentDescription = "Add Expense")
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

            state.expenseSuccessMessage?.let { success ->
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

            if (state.expenses.isEmpty() && !state.isLoading) {
                EmptyStateView(message = "No expense entries found. Tap + to record an operational expense.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.expenses, key = { it.id }) { expense ->
                        ExpenseItemCard(
                            expense = expense,
                            onCancel = if (viewModel.isCancellable(expense)) {
                                { viewModel.requestCancelExpense(expense) }
                            } else null
                        )
                    }
                }
            }
        }
    }

    if (state.isCreateExpenseDialogVisible) {
        CreateExpenseDialog(
            state = state,
            onBranchSelected = viewModel::onBranchSelected,
            onCategorySelected = viewModel::onCategorySelected,
            onPaymentAccountSelected = viewModel::onPaymentAccountSelected,
            onPaymentMethodChanged = viewModel::onPaymentMethodChanged,
            onAmountChanged = viewModel::onAmountChanged,
            onReferenceChanged = viewModel::onReferenceChanged,
            onNoteChanged = viewModel::onNoteChanged,
            onConfirm = viewModel::submitExpense,
            onDismiss = viewModel::dismissCreateExpenseDialog
        )
    }

    state.cancelTarget?.let { target ->
        com.bebshaos.app.ui.components.ConfirmActionDialog(
            title = "${target.expenseNumber} বাতিল করবেন?",
            message = "এই খরচ বাতিল হবে এবং খাতার এন্ট্রি উল্টে যাবে। এটি আর ফেরানো যাবে না।",
            confirmLabel = "বাতিল করুন",
            reasonLabel = "কারণ (ঐচ্ছিক)",
            isWorking = state.isCancelling,
            onConfirm = viewModel::confirmCancelExpense,
            onDismiss = viewModel::dismissCancelExpense
        )
    }
}

@Composable
fun ExpenseItemCard(expense: ExpenseRecord, onCancel: (() -> Unit)? = null) {
    Card(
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
                    text = expense.expenseNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = expense.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Category: ${expense.categoryName}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (!expense.note.isNullOrBlank()) {
                Text(
                    text = "Note: ${expense.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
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
                    text = "Method: ${expense.paymentMethod}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )

                Text(
                    text = "৳ ${String.format(Locale.US, "%,.2f", expense.amount)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
            }
            if (onCancel != null) {
                androidx.compose.material3.TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) {
                    Text("বাতিল করুন", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateExpenseDialog(
    state: ExpenseUiState,
    onBranchSelected: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onPaymentAccountSelected: (String) -> Unit,
    onPaymentMethodChanged: (AppPaymentMethod) -> Unit,
    onAmountChanged: (String) -> Unit,
    onReferenceChanged: (String) -> Unit,
    onNoteChanged: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    var branchExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var accountExpanded by remember { mutableStateOf(false) }
    var methodExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!state.isSubmittingExpense) onDismiss() },
        title = { Text("Log New Expense") },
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
                        label = { Text("Branch *") },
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

                // Category Selector
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                ) {
                    OutlinedTextField(
                        value = state.categories.firstOrNull { it.id == state.selectedCategoryId }?.name ?: "Select Category",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Expense Category *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false }
                    ) {
                        state.categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    onCategorySelected(cat.id)
                                    categoryExpanded = false
                                }
                            )
                        }
                    }
                }

                // Payment Account (Asset Account in double-entry ledger)
                ExposedDropdownMenuBox(
                    expanded = accountExpanded,
                    onExpandedChange = { accountExpanded = !accountExpanded }
                ) {
                    OutlinedTextField(
                        value = state.paymentAccounts.firstOrNull { it.id == state.selectedPaymentAccountId }?.let { "${it.code} - ${it.name}" } ?: "Select Asset Account",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Account (Asset) *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = accountExpanded,
                        onDismissRequest = { accountExpanded = false }
                    ) {
                        state.paymentAccounts.forEach { acc ->
                            DropdownMenuItem(
                                text = { Text("${acc.code} - ${acc.name} (${acc.category})") },
                                onClick = {
                                    onPaymentAccountSelected(acc.id)
                                    accountExpanded = false
                                }
                            )
                        }
                    }
                }

                // Amount
                OutlinedTextField(
                    value = state.expenseAmount,
                    onValueChange = onAmountChanged,
                    label = { Text("Amount (৳) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Payment Method
                ExposedDropdownMenuBox(
                    expanded = methodExpanded,
                    onExpandedChange = { methodExpanded = !methodExpanded }
                ) {
                    OutlinedTextField(
                        value = state.selectedPaymentMethod.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Payment Method") },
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
                                    onPaymentMethodChanged(method)
                                    methodExpanded = false
                                }
                            )
                        }
                    }
                }

                // Reference
                OutlinedTextField(
                    value = state.expenseReference,
                    onValueChange = onReferenceChanged,
                    label = { Text("Reference / Voucher # (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Note
                OutlinedTextField(
                    value = state.expenseNote,
                    onValueChange = onNoteChanged,
                    label = { Text("Note / Purpose (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !state.isSubmittingExpense && state.expenseAmount.isNotBlank() && state.selectedCategoryId != null
            ) {
                if (state.isSubmittingExpense) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text("Confirm Expense")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSubmittingExpense) {
                Text("Cancel")
            }
        }
    )
}
