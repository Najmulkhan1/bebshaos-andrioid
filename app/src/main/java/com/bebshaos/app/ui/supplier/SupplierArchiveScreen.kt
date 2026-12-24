package com.bebshaos.app.ui.supplier

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.SupplierProfile
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.ui.components.ManageScaffold
import com.bebshaos.app.ui.components.ScreenStateBox
import com.bebshaos.app.ui.components.SectionCard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SupplierArchiveUiState(
    val isLoading: Boolean = false,
    val suppliers: List<SupplierProfile> = emptyList(),
    val errorMessage: String? = null
)

class SupplierArchiveViewModel(
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {
    private val _uiState = MutableStateFlow(SupplierArchiveUiState())
    val uiState: StateFlow<SupplierArchiveUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            operationsRepository.getSuppliersByStatus(orgId, "ARCHIVED")
                .onSuccess { list -> _uiState.update { it.copy(isLoading = false, suppliers = list) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    class Factory(
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SupplierArchiveViewModel(operationsRepository, secureStorage) as T
    }
}

@Composable
fun SupplierArchiveScreen(
    viewModel: SupplierArchiveViewModel,
    onNavigateBack: () -> Unit,
    onOpenSupplier: (String) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ManageScaffold(title = "আর্কাইভ করা সাপ্লায়ার", onNavigateBack = onNavigateBack) { padding ->
        ScreenStateBox(
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            isEmpty = state.suppliers.isEmpty(),
            emptyMessage = "কোনো আর্কাইভ করা সাপ্লায়ার নেই",
            padding = padding,
            onRetry = viewModel::load
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.suppliers, key = { it.id }) { s ->
                    SectionCard(modifier = Modifier.fillMaxWidth().clickable { onOpenSupplier(s.id) }) {
                        Text(s.name, fontWeight = FontWeight.SemiBold)
                        Text(s.phone ?: "ফোন নেই", fontSize = 12.sp)
                        Text("খুলে \"আবার সক্রিয় করুন\" চাপুন", fontSize = 11.5.sp)
                    }
                }
            }
        }
    }
}
