package com.bebshaos.app.ui.organization

import com.bebshaos.app.domain.model.BusinessTypes
import com.bebshaos.app.ui.theme.BsCard
import com.bebshaos.app.ui.theme.BsColors
import com.bebshaos.app.ui.theme.BsIconBadge
import com.bebshaos.app.ui.theme.BsPrimaryButton
import com.bebshaos.app.ui.theme.BsTextButton
import com.bebshaos.app.ui.theme.BsTextField
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsTopBar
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.Organization
import com.bebshaos.app.ui.components.ErrorBanner
import com.bebshaos.app.ui.components.FullScreenLoading

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrganizationSelectScreen(
    viewModel: OrganizationSelectViewModel,
    onOrganizationSelected: () -> Unit,
    onLoggedOut: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isOrganizationSelected) {
        if (uiState.isOrganizationSelected) {
            onOrganizationSelected()
        }
    }

    LaunchedEffect(uiState.isLoggedOut) {
        if (uiState.isLoggedOut) {
            onLoggedOut()
        }
    }

    Scaffold(
        topBar = {
            BsTopBar(title = "দোকান বাছুন")
        },
        containerColor = BsColors.Canvas,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading && uiState.organizations.isEmpty() -> {
                    FullScreenLoading()
                }

                !uiState.errorMessage.isNullOrBlank() && uiState.organizations.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ErrorBanner(errorMessage = uiState.errorMessage!!)
                        Spacer(modifier = Modifier.height(16.dp))
                        BsPrimaryButton(text = "আবার চেষ্টা করুন", onClick = { viewModel.loadOrganizations() })
                    }
                }

                uiState.organizations.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BsIconBadge(icon = Icons.Outlined.Storefront, tone = BsTone.Brand, size = 56.dp)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "আপনার দোকান তৈরি করুন",
                            style = MaterialTheme.typography.titleLarge,
                            color = BsColors.Ink
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "এই অ্যাকাউন্টে এখনো কোনো দোকান নেই। দোকানের নাম দিয়ে শুরু করুন।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BsColors.InkMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        BsTextField(
                            value = uiState.newStoreName,
                            onValueChange = viewModel::onNewStoreNameChange,
                            label = "দোকানের নাম",
                            required = true,
                            enabled = !uiState.isCreatingStore,
                            error = uiState.createStoreError,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        com.bebshaos.app.ui.components.BusinessTypePicker(
                            value = uiState.newStoreBusinessType,
                            onValueChange = viewModel::onNewStoreBusinessTypeChange,
                            enabled = !uiState.isCreatingStore
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        BsPrimaryButton(
                            text = "দোকান তৈরি করুন",
                            onClick = viewModel::createStore,
                            loading = uiState.isCreatingStore,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BsTextButton(text = "আবার চেক করুন", onClick = { viewModel.loadOrganizations() }, enabled = !uiState.isCreatingStore)
                        BsTextButton(text = "অন্য অ্যাকাউন্টে লগইন করুন", onClick = viewModel::logout, enabled = !uiState.isCreatingStore)
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            Text(
                                text = "কোন দোকানে কাজ করবেন, বেছে নিন",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BsColors.InkMuted,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }

                        items(uiState.organizations, key = { it.id }) { org ->
                            OrganizationCard(
                                organization = org,
                                isSelected = org.id == uiState.activeOrganization?.id,
                                onClick = { viewModel.selectOrganization(org) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrganizationCard(
    organization: Organization,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BsCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        borderColor = if (isSelected) BsColors.Brand else BsColors.Border,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BsIconBadge(
                icon = Icons.Outlined.Business,
                tone = if (isSelected) BsTone.Brand else BsTone.Neutral
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = organization.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = BsColors.Ink
                )
                Text(
                    text = listOfNotNull(
                        BusinessTypes.options.firstOrNull { it.first == organization.businessType }?.second,
                        organization.roleName
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = BsColors.InkMuted
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "বাছাই করা",
                    tint = BsColors.Brand,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
