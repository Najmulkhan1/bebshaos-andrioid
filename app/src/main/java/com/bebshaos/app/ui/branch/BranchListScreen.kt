package com.bebshaos.app.ui.branch

import com.bebshaos.app.ui.theme.BsBadge
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsIconBadge
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsRadius
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsTopBar
import com.bebshaos.app.ui.theme.bsTextFieldColors
import androidx.compose.material3.MaterialTheme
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
private val ScreenBg = BsColors.Canvas
private val CardBg = BsColors.Surface
private val BrandTerracotta = BsColors.Brand
private val TextDark = BsColors.Ink
private val TextMuted = BsColors.InkMuted
private val BorderColor = BsColors.Border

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
            BsTopBar(
                title = "শাখা",
                subtitle = if (uiState.branches.isNotEmpty()) "${uiState.branches.size} টি" else null,
                onBack = onNavigateBack,
                actions = {
                    IconButton(onClick = { viewModel.loadBranches() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "রিফ্রেশ",
                            tint = BsColors.InkSecondary
                        )
                    }
                    BsPrimaryButton(
                        text = "নতুন শাখা",
                        leadingIcon = Icons.Default.Add,
                        onClick = { viewModel.showAddBranchDialog() },
                        modifier = Modifier.padding(end = 8.dp).height(40.dp)
                    )
                }
            )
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
                EmptyStateView(message = "কোনো শাখা নেই। উপরে \"নতুন শাখা\" চাপুন।")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp)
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
    BsCard(contentPadding = PaddingValues(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BsIconBadge(icon = Icons.Default.Storefront, tone = BsTone.Neutral)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = branch.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = BsColors.Ink
                    )
                    if (branch.isDefault) {
                        BsBadge(text = "প্রধান শাখা", tone = BsTone.Brand)
                    }
                }
                branch.code?.let { code ->
                    Text(
                        text = "কোড: $code",
                        style = MaterialTheme.typography.bodySmall,
                        color = BsColors.InkMuted
                    )
                }
            }
            if (canManage) {
                androidx.compose.material3.IconButton(onClick = onEdit) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = "এডিট", tint = BsColors.InkMuted)
                }
                if (!branch.isDefault) {
                    androidx.compose.material3.IconButton(onClick = onArchive) {
                        Icon(imageVector = Icons.Default.Delete, contentDescription = "বন্ধ করুন", tint = BsColors.Danger)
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
        containerColor = BsColors.Surface,
        shape = RoundedCornerShape(BsRadius.sheet),
        title = {
            Text(
                text = "নতুন শাখা যোগ করুন",
                style = MaterialTheme.typography.titleLarge,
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
                    colors = bsTextFieldColors(),
                    shape = RoundedCornerShape(BsRadius.control),
                    value = uiState.branchNameInput,
                    onValueChange = onNameChange,
                    label = { Text("শাখার নাম (যেমন: মিরপুর শাখা)") },
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let { { Text(it, color = BsColors.Danger) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    shape = RoundedCornerShape(BsRadius.control),
                    value = uiState.branchCodeInput,
                    onValueChange = onCodeChange,
                    label = { Text("শাখার কোড (যেমন: MIRPUR-01)") },
                    isError = uiState.codeError != null,
                    supportingText = uiState.codeError?.let { { Text(it, color = BsColors.Danger) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    shape = RoundedCornerShape(BsRadius.control),
                    value = uiState.addressInput,
                    onValueChange = onAddressChange,
                    label = { Text("ঠিকানা (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    shape = RoundedCornerShape(BsRadius.control),
                    value = uiState.phoneInput,
                    onValueChange = onPhoneChange,
                    label = { Text("মোবাইল নম্বর (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    colors = bsTextFieldColors(),
                    shape = RoundedCornerShape(BsRadius.control),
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
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextDark
                    )
                }
            }
        },
        confirmButton = {
            BsPrimaryButton(text = "সংরক্ষণ করুন", onClick = onSave, loading = uiState.isSubmitting)
        },
        dismissButton = {
            BsTextButton(text = "বাতিল", onClick = onDismiss, enabled = !uiState.isSubmitting)
        }
    )
}
