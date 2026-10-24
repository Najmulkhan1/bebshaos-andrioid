package com.bebshaos.app.printer

import android.content.Context
import com.bebshaos.app.domain.model.SaleRecord

enum class PrinterPaperWidth(val charsPerLine: Int, val widthMm: Int) {
    WIDTH_58MM(charsPerLine = 32, widthMm = 58),
    WIDTH_80MM(charsPerLine = 48, widthMm = 80)
}

data class BluetoothPrinterDevice(
    val name: String,
    val address: String
)

sealed class PrintResult {
    data object Success : PrintResult()
    data class Failure(val reason: String) : PrintResult()
    data class PermissionRequired(val requiredPermissions: List<String>) : PrintResult()
}

interface BluetoothPrinterManager {

    fun checkBluetoothPermissions(context: Context): List<String>

    fun isBluetoothEnabled(): Boolean

    fun getPairedPrinters(): List<BluetoothPrinterDevice>

    suspend fun printReceipt(
        deviceAddress: String,
        bytes: ByteArray
    ): PrintResult
}
