package com.bebshaos.app.ui.supplier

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.Supplier
import com.bebshaos.app.ui.components.EmptyStateView
import com.bebshaos.app.ui.components.ErrorBanner
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierListScreen(
    viewModel: SupplierViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSupplierClick: (String) -> Unit = {},
    onOpenArchived: (() -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BsColors.Canvas, scrolledContainerColor = BsColors.Canvas),
                title = { Text("সরবরাহকারী") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "ফিরে যান")
                    }
                },
                actions = {
                    if (onOpenArchived != null) {
                        androidx.compose.material3.TextButton(onClick = onOpenArchived) { Text("আর্কাইভ") }
                    }
                    IconButton(onClick = { viewModel.loadSuppliers() }, enabled = !state.isLoading) {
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
            FloatingActionButton(containerColor = BsColors.Brand, contentColor = Color.White, onClick = { viewModel.showAddSupplierDialog() }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Supplier")
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Search Input
            OutlinedTextField(
                colors = bsTextFieldColors(),
                value = state.searchQuery,
                onValueChange = viewModel::onSearchQueryChanged,
                placeholder = { Text("নাম বা ফোন দিয়ে খুঁজুন") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "মুছুন")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            )

            state.errorMessage?.let {
                ErrorBanner(errorMessage = it, modifier = Modifier.padding(bottom = 8.dp))
            }

            if (state.suppliers.isEmpty() && !state.isLoading) {
                EmptyStateView(
                    message = if (state.searchQuery.isNotBlank()) "\"${state.searchQuery}\" নামে কোনো সরবরাহকারী নেই" else "এখনো কোনো সরবরাহকারী নেই। + চেপে যোগ করুন।"
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.suppliers, key = { it.id }) { supplier ->
                        SupplierItemCard(supplier = supplier, onClick = { onSupplierClick(supplier.id) })
                    }
                }
            }
        }
    }

    if (state.isAddSupplierDialogVisible) {
        AddSupplierDialog(
            state = state,
            onNameChange = { viewModel.onSupplierFieldChanged(name = it) },
            onPhoneChange = { viewModel.onSupplierFieldChanged(phone = it) },
            onEmailChange = { viewModel.onSupplierFieldChanged(email = it) },
            onContactPersonChange = { viewModel.onSupplierFieldChanged(contactPerson = it) },
            onAddressChange = { viewModel.onSupplierFieldChanged(address = it) },
            onOpeningBalanceChange = { viewModel.onSupplierFieldChanged(openingBalance = it) },
            onSave = viewModel::saveSupplier,
            onDismiss = viewModel::dismissAddSupplierDialog
        )
    }
}

@Composable
fun SupplierItemCard(supplier: Supplier, onClick: () -> Unit = {}) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.LocalShipping,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(end = 16.dp)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = supplier.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                if (!supplier.contactPerson.isNullOrBlank()) {
                    Text(
                        text = "যোগাযোগ: ${supplier.contactPerson}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                }

                if (!supplier.phone.isNullOrBlank()) {
                    Text(
                        text = supplier.phone.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = com.bebshaos.app.ui.components.statusLabel(supplier.status),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "আগের পাওনা: ৳${String.format(Locale.US, "%,.2f", supplier.openingBalance)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun AddSupplierDialog(
    state: SupplierListUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onContactPersonChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onOpeningBalanceChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!state.isSavingSupplier) onDismiss() },
        title = { Text("নতুন সরবরাহকারী") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = state.newSupplierName,
                    onValueChange = onNameChange,
                    label = { Text("প্রতিষ্ঠান বা সরবরাহকারীর নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = state.newSupplierPhone,
                    onValueChange = onPhoneChange,
                    label = { Text("ফোন") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = state.newSupplierContactPerson,
                    onValueChange = onContactPersonChange,
                    label = { Text("যোগাযোগের ব্যক্তি") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = state.newSupplierEmail,
                    onValueChange = onEmailChange,
                    label = { Text("ইমেইল") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    value = state.newSupplierOpeningBalance,
                    onValueChange = onOpeningBalanceChange,
                    label = { Text("আগের পাওনা (৳)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(BsRadius.control),
                onClick = onSave,
                enabled = !state.isSavingSupplier && state.newSupplierName.isNotBlank()
            ) {
                if (state.isSavingSupplier) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("সংরক্ষণ করুন")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSavingSupplier) {
                Text("বাতিল")
            }
        }
    )
}
