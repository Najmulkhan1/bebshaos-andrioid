package com.bebshaos.app.ui.organization

import androidx.compose.foundation.shape.RoundedCornerShape
import com.bebshaos.app.ui.theme.BsRadius
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.OrganizationProfile
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.ui.components.FormField
import com.bebshaos.app.ui.components.LabelValueRow
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.SectionCard
import com.bebshaos.app.ui.components.StatusPill
import com.bebshaos.app.ui.theme.ErrorRed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrganizationSettingsUiState(
    val isLoading: Boolean = false,
    val organization: OrganizationProfile? = null,
    val nameInput: String = "",
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val message: String? = null
) {
    val hasChanges: Boolean get() = organization != null && nameInput.trim() != organization.name && nameInput.isNotBlank()
}

class OrganizationSettingsViewModel(
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrganizationSettingsUiState())
    val uiState: StateFlow<OrganizationSettingsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            operationsRepository.getOrganization(orgId)
                .onSuccess { org -> _uiState.update { it.copy(isLoading = false, organization = org, nameInput = org.name) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun onNameChange(value: String) = _uiState.update { it.copy(nameInput = value) }

    fun save() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val s = _uiState.value
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            operationsRepository.renameOrganization(orgId, s.nameInput)
                .onSuccess { org ->
                    // Keep the cached name used by the home header in step.
                    secureStorage.saveActiveOrganization(
                        org.id.ifBlank { orgId },
                        org.name,
                        org.slug ?: secureStorage.getActiveOrganizationSlug(),
                        secureStorage.getActiveOrganizationRole()
                    )
                    _uiState.update { it.copy(isSaving = false, organization = org, nameInput = org.name, message = "প্রতিষ্ঠানের নাম সংরক্ষণ হয়েছে") }
                }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, message = e.message) } }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            OrganizationSettingsViewModel(operationsRepository, secureStorage) as T
    }
}

@Composable
fun OrganizationSettingsScreen(
    viewModel: OrganizationSettingsViewModel,
    onNavigateBack: () -> Unit,
    onChangeOrganization: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ManageScaffold(
        title = "প্রতিষ্ঠানের সেটিংস",
        onNavigateBack = onNavigateBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isLoading) Text("লোড হচ্ছে...", fontSize = 13.sp)
            state.errorMessage?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
            state.organization?.let { org ->
                SectionCard(title = "প্রতিষ্ঠানের তথ্য") {
                    org.slug?.let { LabelValueRow("স্লাগ", it) }
                    org.status?.let { StatusPill(it) }
                    FormField(state.nameInput, viewModel::onNameChange, "প্রতিষ্ঠানের নাম")
                    Button(
                        shape = RoundedCornerShape(BsRadius.control),
                        onClick = viewModel::save,
                        enabled = state.hasChanges && !state.isSaving,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (state.isSaving) "সংরক্ষণ হচ্ছে..." else "সংরক্ষণ করুন") }
                    Text("সার্ভার এখন শুধু প্রতিষ্ঠানের নাম বদলানো সমর্থন করে।", fontSize = 12.sp)
                }
            }
            OutlinedButton(shape = RoundedCornerShape(BsRadius.control), onClick = onChangeOrganization, modifier = Modifier.fillMaxWidth()) { Text("অন্য প্রতিষ্ঠানে যান") }
        }
    }
}
