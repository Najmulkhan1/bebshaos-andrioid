package com.bebshaos.app.ui.receipt

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.domain.repository.SalesRepository
import com.bebshaos.app.printer.BluetoothPrinterDevice
import com.bebshaos.app.printer.BluetoothPrinterManager
import com.bebshaos.app.printer.EscPosReceiptFormatter
import com.bebshaos.app.printer.PrintResult
import com.bebshaos.app.printer.PrinterPaperWidth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReceiptUiState(
    val sale: SaleRecord? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    /** The shop's own name, at the top of the receipt and the printed slip. */
    val organizationName: String = "BebshaOS",
    val paperWidth: PrinterPaperWidth = PrinterPaperWidth.WIDTH_58MM,
    val pairedDevices: List<BluetoothPrinterDevice> = emptyList(),
    val selectedDevice: BluetoothPrinterDevice? = null,
    val isPrinting: Boolean = false,
    val printError: String? = null,
    val isPrintSuccess: Boolean = false,
    val missingPermissions: List<String> = emptyList()
)

class ReceiptViewModel(
    initialSale: SaleRecord? = null,
    private val saleId: String? = null,
    private val salesRepository: SalesRepository,
    private val printerManager: BluetoothPrinterManager,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ReceiptUiState(
            sale = initialSale,
            organizationName = secureStorage.getActiveOrganizationName()?.takeIf { it.isNotBlank() } ?: "BebshaOS"
        )
    )
    val uiState: StateFlow<ReceiptUiState> = _uiState.asStateFlow()

    init {
        refreshDevices()
        if (initialSale == null && !saleId.isNullOrBlank()) {
            loadSaleById(saleId)
        }
    }

    fun loadSaleById(id: String) {
        val orgId = secureStorage.getActiveOrganizationId() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = salesRepository.getSaleDetails(orgId, id)
            result.onSuccess { record ->
                _uiState.update { it.copy(isLoading = false, sale = record) }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
            }
        }
    }

    fun setPaperWidth(width: PrinterPaperWidth) {
        _uiState.update { it.copy(paperWidth = width) }
    }

    fun selectDevice(device: BluetoothPrinterDevice) {
        _uiState.update { it.copy(selectedDevice = device) }
    }

    fun refreshDevices() {
        val paired = printerManager.getPairedPrinters()
        _uiState.update { current ->
            current.copy(
                pairedDevices = paired,
                selectedDevice = current.selectedDevice ?: paired.firstOrNull()
            )
        }
    }

    fun printReceipt(context: Context) {
        val state = _uiState.value
        val sale = state.sale ?: return

        // Check Bluetooth permissions
        val missing = printerManager.checkBluetoothPermissions(context)
        if (missing.isNotEmpty()) {
            _uiState.update { it.copy(missingPermissions = missing, printError = "Bluetooth permission required") }
            return
        }

        val device = state.selectedDevice
        if (device == null) {
            _uiState.update { it.copy(printError = "No Bluetooth printer selected. Please pair a printer.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isPrinting = true, printError = null, isPrintSuccess = false) }

            val receiptBytes = EscPosReceiptFormatter.formatReceipt(
                sale = sale,
                organizationName = state.organizationName,
                paperWidth = state.paperWidth
            )

            val result = printerManager.printReceipt(device.address, receiptBytes)

            when (result) {
                is PrintResult.Success -> {
                    _uiState.update { it.copy(isPrinting = false, isPrintSuccess = true, printError = null) }
                }
                is PrintResult.Failure -> {
                    _uiState.update { it.copy(isPrinting = false, isPrintSuccess = false, printError = result.reason) }
                }
                is PrintResult.PermissionRequired -> {
                    _uiState.update {
                        it.copy(
                            isPrinting = false,
                            missingPermissions = result.requiredPermissions,
                            printError = "Bluetooth permission denied"
                        )
                    }
                }
            }
        }
    }

    class Factory(
        private val initialSale: SaleRecord? = null,
        private val saleId: String? = null,
        private val salesRepository: SalesRepository,
        private val printerManager: BluetoothPrinterManager,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReceiptViewModel(initialSale, saleId, salesRepository, printerManager, secureStorage) as T
        }
    }
}
