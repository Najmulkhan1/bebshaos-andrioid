package com.bebshaos.app.ui.barcode

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.printer.BluetoothPrinterDevice
import com.bebshaos.app.printer.BluetoothPrinterManager
import com.bebshaos.app.printer.EscPosLabelFormatter
import com.bebshaos.app.printer.PrintResult
import com.bebshaos.app.printer.PrinterPaperWidth
import com.bebshaos.app.printer.ProductLabel
import com.bebshaos.app.ui.components.formatTaka
import com.bebshaos.app.util.Code128
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class BarcodeLabelUiState(
    val products: List<Product> = emptyList(),
    val search: String = "",
    val selectedProduct: Product? = null,
    val barcodeText: String = "",
    val copiesText: String = "1",
    val showPrice: Boolean = true,
    val pairedDevices: List<BluetoothPrinterDevice> = emptyList(),
    val selectedDevice: BluetoothPrinterDevice? = null,
    val paperWidth: PrinterPaperWidth = PrinterPaperWidth.WIDTH_58MM,
    val missingPermissions: List<String> = emptyList(),
    val isPrinting: Boolean = false,
    val errorMessage: String? = null,
    val message: String? = null
) {
    val filteredProducts: List<Product>
        get() = if (search.isBlank()) products.take(40) else products.filter {
            it.name.contains(search, true) || it.sku?.contains(search, true) == true || it.barcode?.contains(search) == true
        }.take(40)

    val isBarcodeValid: Boolean get() = Code128.isEncodable(barcodeText) && barcodeText.length <= 60
}

class BarcodeLabelViewModel(
    private val masterDataRepository: MasterDataRepository,
    private val printerManager: BluetoothPrinterManager,
    private val secureStorage: SecureStorage
) : ViewModel() {

    private val _uiState = MutableStateFlow(BarcodeLabelUiState())
    val uiState: StateFlow<BarcodeLabelUiState> = _uiState.asStateFlow()

    init {
        secureStorage.getActiveOrganizationId()?.let { orgId ->
            viewModelScope.launch {
                masterDataRepository.observeProducts(orgId).collect { list -> _uiState.update { it.copy(products = list) } }
            }
        }
    }

    /** Barcode to print: the product's own barcode, else its SKU, else a code from its id. */
    internal fun defaultCodeFor(product: Product): String =
        product.barcode?.takeIf { Code128.isEncodable(it) }
            ?: product.sku?.takeIf { Code128.isEncodable(it) }
            ?: product.id.filter { it.isLetterOrDigit() }.take(12).uppercase()

    fun onSearchChange(text: String) = _uiState.update { it.copy(search = text) }

    fun selectProduct(product: Product) = _uiState.update {
        it.copy(selectedProduct = product, barcodeText = defaultCodeFor(product), errorMessage = null)
    }

    fun onBarcodeChange(text: String) = _uiState.update { it.copy(barcodeText = text.trim(), errorMessage = null) }
    fun onCopiesChange(text: String) = _uiState.update { it.copy(copiesText = text.filter(Char::isDigit).take(3)) }
    fun onShowPriceChange(show: Boolean) = _uiState.update { it.copy(showPrice = show) }
    fun selectPaperWidth(width: PrinterPaperWidth) = _uiState.update { it.copy(paperWidth = width) }
    fun selectDevice(device: BluetoothPrinterDevice) = _uiState.update { it.copy(selectedDevice = device) }

    fun loadPairedPrinters(context: Context) {
        val missing = printerManager.checkBluetoothPermissions(context)
        if (missing.isNotEmpty()) {
            _uiState.update { it.copy(missingPermissions = missing) }
            return
        }
        val paired = printerManager.getPairedPrinters()
        _uiState.update { it.copy(missingPermissions = emptyList(), pairedDevices = paired, selectedDevice = it.selectedDevice ?: paired.firstOrNull()) }
    }

    fun buildLabel(state: BarcodeLabelUiState = _uiState.value): ProductLabel? {
        val product = state.selectedProduct ?: return null
        if (!state.isBarcodeValid) return null
        val price = if (state.showPrice) formatTaka(BigDecimal.valueOf(product.sellingPrice)) else null
        return ProductLabel(name = product.name, barcode = state.barcodeText, priceText = price)
    }

    fun print(context: Context) {
        val s = _uiState.value
        val label = buildLabel(s) ?: return _uiState.update { it.copy(errorMessage = "পণ্য বেছে নিন এবং সঠিক বারকোড দিন") }
        val copies = s.copiesText.toIntOrNull()?.takeIf { it in 1..100 }
            ?: return _uiState.update { it.copy(errorMessage = "১ থেকে ১০০টি লেবেল দিন") }
        val missing = printerManager.checkBluetoothPermissions(context)
        if (missing.isNotEmpty()) return _uiState.update { it.copy(missingPermissions = missing) }
        val device = s.selectedDevice ?: return _uiState.update { it.copy(errorMessage = "আগে একটি ব্লুটুথ প্রিন্টার বেছে নিন") }
        _uiState.update { it.copy(isPrinting = true, errorMessage = null) }
        viewModelScope.launch {
            val bytes = EscPosLabelFormatter.format(label, copies, s.paperWidth)
            when (val result = printerManager.printReceipt(device.address, bytes)) {
                is PrintResult.Success -> _uiState.update { it.copy(isPrinting = false, message = "$copies টি লেবেল প্রিন্ট হয়েছে") }
                is PrintResult.Failure -> _uiState.update { it.copy(isPrinting = false, errorMessage = result.reason) }
                is PrintResult.PermissionRequired -> _uiState.update {
                    it.copy(isPrinting = false, missingPermissions = result.requiredPermissions)
                }
            }
        }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    class Factory(
        private val masterDataRepository: MasterDataRepository,
        private val printerManager: BluetoothPrinterManager,
        private val secureStorage: SecureStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            BarcodeLabelViewModel(masterDataRepository, printerManager, secureStorage) as T
    }
}
