package com.bebshaos.app.ui.sales

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.ReturnSettlement
import com.bebshaos.app.domain.model.SaleDetail
import com.bebshaos.app.domain.repository.OperationsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class SaleDetailUiState(
    val isLoading: Boolean = false,
    val sale: SaleDetail? = null,
    val errorMessage: String? = null,
    val message: String? = null,
    val isWorking: Boolean = false,
    val isCancelDialogVisible: Boolean = false,
    val isReturnDialogVisible: Boolean = false,
    /** saleItemId → quantity text typed by the user. */
    val returnQuantities: Map<String, String> = emptyMap(),
    /** saleItemId to the IMEI / serial numbers ticked as coming back. */
    val returnSerials: Map<String, List<String>> = emptyMap(),
    val settlement: ReturnSettlement = ReturnSettlement.CASH_REFUND,
    val returnError: String? = null
)

class SaleDetailViewModel(
    private val saleId: String,
    private val operationsRepository: OperationsRepository,
    private val secureStorage: SecureStorage,
    private val newIdempotencyKey: () -> String = { UUID.randomUUID().toString() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(SaleDetailUiState())
    val uiState: StateFlow<SaleDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            operationsRepository.getSaleDetail(orgId, saleId)
                .onSuccess { sale -> _uiState.update { it.copy(isLoading = false, sale = sale) } }
                .onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun showCancelDialog() = _uiState.update { it.copy(isCancelDialogVisible = true) }
    fun dismissCancelDialog() = _uiState.update { it.copy(isCancelDialogVisible = false) }

    fun cancelSale(reason: String) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            operationsRepository.cancelSale(orgId, saleId, reason)
                .onSuccess {
                    _uiState.update { it.copy(isWorking = false, isCancelDialogVisible = false, message = "বিক্রি বাতিল হয়েছে") }
                    load()
                }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, isCancelDialogVisible = false, message = e.message) } }
        }
    }

    /** Khata credit needs a registered customer (backend rule); walk-in sales are refunded in cash. */
    fun availableSettlements(): List<ReturnSettlement> =
        if (_uiState.value.sale?.customerId != null) ReturnSettlement.entries else listOf(ReturnSettlement.CASH_REFUND)

    fun showReturnDialog() = _uiState.update {
        val default = if (it.sale?.customerId != null) ReturnSettlement.KHATA_CREDIT else ReturnSettlement.CASH_REFUND
        it.copy(isReturnDialogVisible = true, returnQuantities = emptyMap(), returnSerials = emptyMap(), returnError = null, settlement = default)
    }

    fun dismissReturnDialog() = _uiState.update { it.copy(isReturnDialogVisible = false, returnError = null) }

    fun onReturnQuantityChange(saleItemId: String, text: String) = _uiState.update {
        it.copy(returnQuantities = it.returnQuantities + (saleItemId to text), returnError = null)
    }

    /** Ticks a piece; the quantity follows the number of ticked pieces. */
    fun toggleReturnSerial(saleItemId: String, serial: String) = _uiState.update {
        val old = it.returnSerials[saleItemId].orEmpty()
        val picked = if (serial in old) old - serial else old + serial
        it.copy(
            returnSerials = it.returnSerials + (saleItemId to picked),
            returnQuantities = it.returnQuantities + (saleItemId to if (picked.isEmpty()) "" else picked.size.toString()),
            returnError = null
        )
    }

    fun onSettlementChange(settlement: ReturnSettlement) = _uiState.update { it.copy(settlement = settlement) }

    /** Validates the typed quantities against what can still be returned; null when valid. */
    internal fun validatedReturnQuantities(state: SaleDetailUiState): Result<Map<String, Double>> {
        val sale = state.sale ?: return Result.failure(IllegalStateException("বিক্রির তথ্য নেই"))
        val parsed = mutableMapOf<String, Double>()
        for (line in sale.lines) {
            val text = state.returnQuantities[line.saleItemId]?.trim().orEmpty()
            if (text.isEmpty()) continue
            val qty = text.toDoubleOrNull()
                ?: return Result.failure(IllegalArgumentException("${line.productName}: সঠিক সংখ্যা লিখুন"))
            if (qty < 0) return Result.failure(IllegalArgumentException("${line.productName}: পরিমাণ ঋণাত্মক হতে পারে না"))
            if (qty > line.returnableQuantity) {
                return Result.failure(IllegalArgumentException("${line.productName}: সর্বোচ্চ ${line.returnableQuantity} ফেরত নেওয়া যাবে"))
            }
            if (qty > 0) parsed[line.saleItemId] = qty
        }
        if (parsed.isEmpty()) return Result.failure(IllegalArgumentException("অন্তত একটি পণ্যের ফেরতের পরিমাণ দিন"))
        return Result.success(parsed)
    }

    fun submitReturn(reason: String?) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        val state = _uiState.value
        val quantities = validatedReturnQuantities(state).getOrElse { e ->
            _uiState.update { it.copy(returnError = e.message) }
            return
        }
        _uiState.update { it.copy(isWorking = true, returnError = null) }
        viewModelScope.launch {
            operationsRepository.returnSaleItems(orgId, saleId, quantities, state.settlement, reason, newIdempotencyKey(), state.returnSerials)
                .onSuccess { result ->
                    _uiState.update {
                        it.copy(
                            isWorking = false,
                            isReturnDialogVisible = false,
                            message = "ফেরত নেওয়া হয়েছে${result.returnNumber?.let { n -> " ($n)" } ?: ""}"
                        )
                    }
                    load()
                }
                .onFailure { e -> _uiState.update { it.copy(isWorking = false, returnError = e.message) } }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val saleId: String,
        private val operationsRepository: OperationsRepository,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SaleDetailViewModel(saleId, operationsRepository, secureStorage) as T
    }
}
