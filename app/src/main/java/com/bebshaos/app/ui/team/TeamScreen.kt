package com.bebshaos.app.ui.team

import androidx.compose.ui.graphics.Color
import com.bebshaos.app.ui.theme.BsColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.ui.components.ChoiceChips
import com.bebshaos.app.ui.components.FormField
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.theme.BronzePrimary
import com.bebshaos.app.ui.theme.ErrorRed

@Composable
fun TeamScreen(
    viewModel: TeamViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ManageScaffold(
        title = "টিম ও সদস্য",
        onNavigateBack = onNavigateBack,
        message = uiState.message,
        onMessageShown = viewModel::consumeMessage,
        actions = { IconButton(onClick = viewModel::loadMembers) { Icon(Icons.Outlined.Refresh, contentDescription = "রিফ্রেশ") } },
        floatingActionButton = {
            if (viewModel.canAddMembers) {
                FloatingActionButton(containerColor = BsColors.Brand, contentColor = Color.White, onClick = viewModel::showAddMember) { Icon(Icons.Outlined.PersonAdd, contentDescription = "সদস্য যোগ") }
            }
        }
    ) { padding ->
        ScreenStateBox(
            isLoading = uiState.isLoading,
            errorMessage = uiState.errorMessage,
            isEmpty = uiState.members.isEmpty(),
            emptyMessage = "কোনো সদস্য নেই",
            padding = padding,
            onRetry = viewModel::loadMembers
        ) {
            LazyColumn(
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.members, key = { it.id }) { member ->
                    SectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(member.name, fontWeight = FontWeight.Bold)
                                Text(member.email, fontSize = 12.sp)
                            }
                            Text(member.roleName, color = BronzePrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }

    uiState.addForm?.let { form ->
        AlertDialog(
            onDismissRequest = { if (!uiState.isAdding) viewModel.dismissAddMember() },
            title = { Text("নতুন সদস্য যোগ", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FormField(form.email, { viewModel.onAddFormChange(form.copy(email = it)) }, "ইমেইল *")
                    FormField(form.name, { viewModel.onAddFormChange(form.copy(name = it)) }, "নাম (নতুন ব্যবহারকারী হলে)")
                    Text("রোল", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    val roles = viewModel.assignableRoles()
                    if (roles.isEmpty()) Text("রোল লোড হয়নি", color = ErrorRed, fontSize = 12.sp)
                    ChoiceChips(roles, roles.firstOrNull { it.id == form.roleId }, { it.name }, { viewModel.onAddFormChange(form.copy(roleId = it.id)) })
                    uiState.addError?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::submitAddMember, enabled = !uiState.isAdding && form.email.isNotBlank()) {
                    Text(if (uiState.isAdding) "যোগ হচ্ছে..." else "যোগ করুন")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissAddMember, enabled = !uiState.isAdding) { Text("বাদ দিন") } }
        )
    }
}
