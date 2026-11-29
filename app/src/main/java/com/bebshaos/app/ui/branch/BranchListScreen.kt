package com.bebshaos.app.ui.branch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.ui.components.EmptyStateView
import com.bebshaos.app.ui.components.ErrorBanner
import com.bebshaos.app.ui.components.FullScreenLoading

// Design Palette
private val ScreenBg = Color(0xFFF9F7F4)
private val CardBg = Color(0xFFFFFFFF)
private val BrandTerracotta = Color(0xFF8B3A14)
private val TextDark = Color(0xFF2C1810)
private val TextMuted = Color(0xFF8D7B70)
private val BorderColor = Color(0xFFECE7E0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BranchListScreen(
    viewModel: BranchViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.successMessage) {
        uiState.successMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSuccessMessage()
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ScreenBg),
        containerColor = ScreenBg,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ScreenBg)
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextDark
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "শাখা সমূহ (Branches)",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.loadBranches() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = TextDark
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(36.dp)
                            .background(BrandTerracotta, shape = CircleShape)
                            .clickable { viewModel.showAddBranchDialog() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Branch",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            uiState.errorMessage?.let { error ->
                ErrorBanner(
                    errorMessage = error,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (uiState.isLoading && uiState.branches.isEmpty()) {
                FullScreenLoading()
            } else if (uiState.branches.isEmpty()) {
                EmptyStateView(message = "কোনো শাখা পাওয়া যায়নি। উপরে + আইকনে ক্লিক করে নতুন শাখা যোগ করুন।")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp)
                ) {
                    items(uiState.branches, key = { it.id }) { branch ->
                        BranchItemCard(
                            branch = branch,
                            canManage = viewModel.canManageBranches,
                            onEdit = { viewModel.startEditBranch(branch) },
                            onArchive = { viewModel.requestArchiveBranch(branch) }
                        )
                    }
                }
            }
        }
    }

    if (uiState.isAddBranchDialogVisible) {
        AddBranchDialog(
            uiState = uiState,
            onNameChange = viewModel::onBranchNameChange,
            onCodeChange = viewModel::onBranchCodeChange,
            onAddressChange = viewModel::onAddressChange,
            onPhoneChange = viewModel::onPhoneChange,
            onEmailChange = viewModel::onEmailChange,
            onDefaultChange = viewModel::onDefaultChange,
            onSave = viewModel::createBranch,
            onDismiss = viewModel::dismissAddBranchDialog
        )
    }

    uiState.editingBranch?.let {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = viewModel::dismissEditBranch,
            title = { Text("শাখা এডিট", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.bebshaos.app.ui.components.FormField(uiState.editNameInput, viewModel::onEditNameChange, "শাখার নাম *")
                    com.bebshaos.app.ui.components.FormField(uiState.editCodeInput, viewModel::onEditCodeChange, "কোড")
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = viewModel::saveBranchEdit,
                    enabled = !uiState.isActionWorking && uiState.editNameInput.isNotBlank()
                ) { Text(if (uiState.isActionWorking) "সংরক্ষণ হচ্ছে..." else "সংরক্ষণ") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = viewModel::dismissEditBranch) { Text("বাদ দিন") }
            }
        )
    }

    uiState.archiveTarget?.let { target ->
        com.bebshaos.app.ui.components.ConfirmActionDialog(
            title = "শাখা বন্ধ করবেন?",
            message = "${target.name} নিষ্ক্রিয় হবে, নতুন বিক্রি বা স্টকে আর দেখাবে না। পুরোনো হিসাব থেকে যাবে।",
            confirmLabel = "বন্ধ করুন",
            isWorking = uiState.isActionWorking,
            onConfirm = { viewModel.confirmArchiveBranch() },
            onDismiss = viewModel::dismissArchiveBranch
        )
    }
}

@Composable
private fun BranchItemCard(
    branch: Branch,
    canManage: Boolean = false,
    onEdit: () -> Unit = {},
    onArchive: () -> Unit = {}
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderColor, shape = RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Color(0xFFFFEDE5), shape = RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Storefront,
                    contentDescription = null,
                    tint = BrandTerracotta,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = branch.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    if (branch.isDefault) {
                        Box(
                            modifier = Modifier
                                .background(Color(0xFFE8F5E9), shape = RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "প্রধান শাখা",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }
                }
                branch.code?.let { code ->
                    Text(
                        text = "কোড: $code",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }
            if (canManage) {
                androidx.compose.material3.IconButton(onClick = onEdit) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = "এডিট", tint = TextMuted)
                }
                if (!branch.isDefault) {
                    androidx.compose.material3.IconButton(onClick = onArchive) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "বন্ধ করুন", tint = Color(0xFFEF4444))
                    }
                }
            }
        }
    }
}

@Composable
private fun AddBranchDialog(
    uiState: BranchUiState,
    onNameChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onDefaultChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "নতুন শাখা যোগ করুন",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = TextDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.branchNameInput,
                    onValueChange = onNameChange,
                    label = { Text("শাখার নাম (যেমন: মিরপুর শাখা)") },
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let { { Text(it, color = Color.Red) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.branchCodeInput,
                    onValueChange = onCodeChange,
                    label = { Text("শাখার কোড (যেমন: MIRPUR-01)") },
                    isError = uiState.codeError != null,
                    supportingText = uiState.codeError?.let { { Text(it, color = Color.Red) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.addressInput,
                    onValueChange = onAddressChange,
                    label = { Text("ঠিকানা (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.phoneInput,
                    onValueChange = onPhoneChange,
                    label = { Text("মোবাইল নম্বর (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = uiState.emailInput,
                    onValueChange = onEmailChange,
                    label = { Text("ইমেইল (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onDefaultChange(!uiState.isDefaultInput) }
                ) {
                    Checkbox(
                        checked = uiState.isDefaultInput,
                        onCheckedChange = onDefaultChange,
                        colors = CheckboxDefaults.colors(checkedColor = BrandTerracotta)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ডিফল্ট / প্রধান শাখা হিসেবে সেট করুন",
                        fontSize = 13.sp,
                        color = TextDark
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = !uiState.isSubmitting,
                colors = ButtonDefaults.buttonColors(containerColor = BrandTerracotta)
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("সংরক্ষণ করুন")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !uiState.isSubmitting) {
                Text("বাতিল", color = TextMuted)
            }
        }
    )
}
