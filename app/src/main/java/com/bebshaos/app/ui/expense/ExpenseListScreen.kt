package com.bebshaos.app.ui.expense

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.bsTextFieldColors
import androidx.compose.ui.graphics.Color
import com.bebshaos.app.ui.theme.BsColors
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BsColors.Canvas, scrolledContainerColor = BsColors.Canvas),
                title = { Text("খরচ") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান")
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
                            Icon(imageVector = Icons.Outlined.Refresh, contentDescription = "আবার লোড করুন")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(containerColor = BsColors.Brand, contentColor = Color.White, onClick = { viewModel.showCreateExpenseDialog() }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Expense")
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
                        text = success,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (state.expenses.isEmpty() && !state.isLoading) {
                EmptyStateView(message = "এখনো কোনো খরচ লেখা হয়নি। + চেপে প্রথম খরচ লিখুন।")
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = expense.categoryName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (!expense.note.isNullOrBlank()) {
                Text(
                    text = expense.note.orEmpty(),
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
        title = { Text("নতুন খরচ") },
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
                        value = state.branches.firstOrNull { it.id == state.selectedBranchId }?.name ?: "শাখা নির্বাচন করুন",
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

                // Category Selector
                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = !categoryExpanded }
                ) {
                    OutlinedTextField(
                        colors = bsTextFieldColors(),
                        value = state.categories.firstOrNull { it.id == state.selectedCategoryId }?.name ?: "খাত নির্বাচন করুন",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("খরচের খাত *") },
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
                        colors = bsTextFieldColors(),
                        value = state.paymentAccounts.firstOrNull { it.id == state.selectedPaymentAccountId }?.let { "${it.code} - ${it.name}" } ?: "হিসাব নির্বাচন করুন",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("কোন হিসাব থেকে দিলেন *") },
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
                    colors = bsTextFieldColors(),
                    value = state.expenseAmount,
                    onValueChange = onAmountChanged,
                    label = { Text("টাকা (৳) *") },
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
                        value = state.selectedPaymentMethod.displayName,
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
                                    onPaymentMethodChanged(method)
                                    methodExpanded = false
                                }
                            )
                        }
                    }
                }

                // Reference
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = state.expenseReference,
                    onValueChange = onReferenceChanged,
                    label = { Text("ভাউচার নম্বর (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Note
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = state.expenseNote,
                    onValueChange = onNoteChanged,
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
                Text("খরচ সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSubmittingExpense) {
                Text("বাতিল")
            }
        }
    )
}
