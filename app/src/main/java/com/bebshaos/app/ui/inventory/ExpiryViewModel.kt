package com.bebshaos.app.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.domain.model.BatchFilter
import com.bebshaos.app.domain.model.BatchSummary
import com.bebshaos.app.domain.model.ProductBatch
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ExpiryUiState(
    val filter: BatchFilter = BatchFilter.EXPIRING,
    val search: String = "",
    val isLoading: Boolean = false,
    val batches: List<ProductBatch> = emptyList(),
    val summary: BatchSummary? = null,
    val errorMessage: String? = null,
    val message: String? = null,
    /** Batch whose write-off dialog is open. */
    val writeOffBatch: ProductBatch? = null,
    val writeOffQuantity: String = "",
    val writeOffNote: String = "",
    val isWritingOff: Boolean = false,
    /** One key per open dialog, so a retried tap does not remove stock twice. */
    val writeOffKey: String = UUID.randomUUID().toString()
)

/** Expired and soon-to-expire batches, with write-off. */
class ExpiryViewModel(
    private val operationsRepository: OperationsRepository,
    private val newIdempotencyKey: () -> String = { UUID.randomUUID().toString() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExpiryUiState())
    val uiState: StateFlow<ExpiryUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val state = _uiState.value
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            operationsRepository.getBatches(state.filter, search = state.search)
                .onSuccess { (batches, summary) ->
                    _uiState.update { it.copy(isLoading = false, batches = batches, summary = summary ?: it.summary) }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isLoading = false, errorMessage = e.message ?: "ব্যাচের তালিকা আনা যায়নি") }
                }
        }
    }

    fun setFilter(filter: BatchFilter) {
        if (filter == _uiState.value.filter) return
        _uiState.update { it.copy(filter = filter) }
        load()
    }

    fun onSearchChange(value: String) = _uiState.update { it.copy(search = value) }

    fun openWriteOff(batch: ProductBatch) = _uiState.update {
        it.copy(
            writeOffBatch = batch,
            writeOffQuantity = java.math.BigDecimal.valueOf(batch.quantity).stripTrailingZeros().toPlainString(),
            writeOffNote = if (batch.isExpired) "মেয়াদ শেষ" else "",
            writeOffKey = newIdempotencyKey()
        )
    }

    fun dismissWriteOff() = _uiState.update { it.copy(writeOffBatch = null) }

    fun onWriteOffQuantityChange(value: String) = _uiState.update { it.copy(writeOffQuantity = value) }

    fun onWriteOffNoteChange(value: String) = _uiState.update { it.copy(writeOffNote = value) }

    fun confirmWriteOff() {
        val state = _uiState.value
        val batch = state.writeOffBatch ?: return
        if (state.isWritingOff) return
        val qty = state.writeOffQuantity.trim().toDoubleOrNull()
        if (qty == null || qty <= 0) {
            _uiState.update { it.copy(errorMessage = "সঠিক পরিমাণ লিখুন") }
            return
        }
        if (qty > batch.quantity) {
            _uiState.update { it.copy(errorMessage = "এই ব্যাচে এত মাল নেই") }
            return
        }
        _uiState.update { it.copy(isWritingOff = true, errorMessage = null) }
        viewModelScope.launch {
            operationsRepository.writeOffBatch(batch.id, qty, state.writeOffNote, state.writeOffKey)
                .onSuccess {
                    _uiState.update { it.copy(isWritingOff = false, writeOffBatch = null, message = "ব্যাচ ${batch.batchNo} থেকে বাদ দেওয়া হয়েছে") }
                    load()
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isWritingOff = false, errorMessage = e.message ?: "বাদ দেওয়া যায়নি") }
                }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null, errorMessage = null) }

    class Factory(private val operationsRepository: OperationsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ExpiryViewModel(operationsRepository) as T
    }
}
