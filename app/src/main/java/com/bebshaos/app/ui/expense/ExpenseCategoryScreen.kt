package com.bebshaos.app.ui.expense

import androidx.compose.ui.graphics.Color
import com.bebshaos.app.ui.theme.BsColors
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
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
import com.bebshaos.app.ui.theme.ErrorRed

@Composable
fun ExpenseCategoryScreen(viewModel: ExpenseCategoryViewModel, onNavigateBack: () -> Unit) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ManageScaffold(
        title = "খরচের ক্যাটাগরি",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage,
        floatingActionButton = {
            FloatingActionButton(containerColor = BsColors.Brand, contentColor = Color.White, onClick = viewModel::showCreateForm) { Icon(Icons.Outlined.Add, contentDescription = "নতুন ক্যাটাগরি") }
        }
    ) { padding ->
        ScreenStateBox(
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            isEmpty = state.categories.isEmpty(),
            emptyMessage = "কোনো ক্যাটাগরি নেই। + চেপে যোগ করুন।",
            padding = padding,
            onRetry = viewModel::load
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.categories, key = { it.id }) { c ->
                    SectionCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, fontWeight = FontWeight.SemiBold)
                                Text(listOfNotNull(c.code, c.description).joinToString(" • "), fontSize = 12.sp)
                            }
                            Switch(checked = c.isActive, onCheckedChange = { viewModel.toggleActive(c) })
                        }
                    }
                }
            }
        }
    }

    state.form?.let { form ->
        AlertDialog(
            onDismissRequest = viewModel::dismissForm,
            title = { Text("নতুন খরচের ক্যাটাগরি", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FormField(form.name, { viewModel.onFormChange(form.copy(name = it)) }, "নাম *")
                    FormField(form.code, { viewModel.onFormChange(form.copy(code = it)) }, "কোড *")
                    FormField(form.description, { viewModel.onFormChange(form.copy(description = it)) }, "বিবরণ")
                    Text("কোন খরচের হিসাবে যাবে", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    if (state.expenseAccounts.isEmpty()) {
                        Text("কোনো Expense account নেই। আগে \"হিসাবের তালিকা\" থেকে একটি তৈরি করুন।", color = ErrorRed, fontSize = 12.sp)
                    }
                    ChoiceChips(
                        options = state.expenseAccounts,
                        selected = state.expenseAccounts.firstOrNull { it.id == form.expenseAccountId },
                        label = { "${it.code} ${it.name}" },
                        onSelect = { viewModel.onFormChange(form.copy(expenseAccountId = it.id)) }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::saveCategory,
                    enabled = !state.isSaving && form.name.isNotBlank() && form.code.isNotBlank() && form.expenseAccountId != null
                ) { Text(if (state.isSaving) "সংরক্ষণ হচ্ছে..." else "সংরক্ষণ") }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissForm) { Text("বাদ দিন") } }
        )
    }
}
