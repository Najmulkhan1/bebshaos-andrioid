package com.bebshaos.app.ui.sync

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.SyncQueueItem
import com.bebshaos.app.domain.model.SyncSyncStatus
import com.bebshaos.app.domain.repository.SyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SyncUiState(
    val isSyncing: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

class SyncViewModel(
    private val syncRepository: SyncRepository,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(SyncUiState())
    val uiState: StateFlow<SyncUiState> = _uiState.asStateFlow()

    private val activeOrgId: String
        get() = secureStorage.getActiveOrganizationId().orEmpty()

    val syncStatus: StateFlow<SyncSyncStatus> = syncRepository
        .observeSyncStatus(activeOrgId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SyncSyncStatus()
        )

    val queueItems: StateFlow<List<SyncQueueItem>> = syncRepository
        .observeQueue(activeOrgId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun triggerSyncNow() {
        val orgId = activeOrgId
        if (orgId.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "No active organization")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSyncing = true, errorMessage = null, infoMessage = null)
            val result = syncRepository.syncNow(orgId)
            result.fold(
                onSuccess = {
                    _uiState.value = _uiState.value.copy(
                        isSyncing = false,
                        infoMessage = "Sync completed successfully"
                    )
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        isSyncing = false,
                        errorMessage = error.localizedMessage ?: "Sync failed"
                    )
                }
            )
        }
    }

    fun retryQueueItem(operationId: String) {
        viewModelScope.launch {
            syncRepository.retryOperation(operationId)
            triggerSyncNow()
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(errorMessage = null, infoMessage = null)
    }

    class Factory(
        private val syncRepository: SyncRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SyncViewModel(syncRepository, secureStorage) as T
        }
    }
}
