package com.bebshaos.app.printer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

class RealBluetoothPrinterManager(
    private val context: Context
) : BluetoothPrinterManager {

    // Standard SPP UUID for serial ESC/POS thermal printers
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        BluetoothAdapter.getDefaultAdapter()
    }

    override fun checkBluetoothPermissions(context: Context): List<String> {
        val missingPermissions = mutableListOf<String>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                missingPermissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED) {
                missingPermissions.add(Manifest.permission.BLUETOOTH_SCAN)
            }
        } else {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) != PackageManager.PERMISSION_GRANTED) {
                missingPermissions.add(Manifest.permission.BLUETOOTH)
            }
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) != PackageManager.PERMISSION_GRANTED) {
                missingPermissions.add(Manifest.permission.BLUETOOTH_ADMIN)
            }
        }

        return missingPermissions
    }

    override fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }

    @SuppressLint("MissingPermission")
    override fun getPairedPrinters(): List<BluetoothPrinterDevice> {
        val missing = checkBluetoothPermissions(context)
        if (missing.isNotEmpty() || bluetoothAdapter == null || !bluetoothAdapter!!.isEnabled) {
            return emptyList()
        }

        return try {
            bluetoothAdapter!!.bondedDevices.map { device: BluetoothDevice ->
                BluetoothPrinterDevice(
                    name = device.name ?: "Unknown Device",
                    address = device.address
                )
            }
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun printReceipt(deviceAddress: String, bytes: ByteArray): PrintResult = withContext(Dispatchers.IO) {
        val missing = checkBluetoothPermissions(context)
        if (missing.isNotEmpty()) {
            return@withContext PrintResult.PermissionRequired(missing)
        }

        if (bluetoothAdapter == null) {
            return@withContext PrintResult.Failure("Bluetooth hardware not available on this device")
        }

        if (!bluetoothAdapter!!.isEnabled) {
            return@withContext PrintResult.Failure("Bluetooth is currently turned off")
        }

        var socket: BluetoothSocket? = null
        try {
            val device = bluetoothAdapter!!.getRemoteDevice(deviceAddress)
            bluetoothAdapter?.cancelDiscovery()

            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            socket.connect()

            val outputStream = socket.outputStream
            outputStream.write(bytes)
            outputStream.flush()

            PrintResult.Success
        } catch (e: SecurityException) {
            PrintResult.PermissionRequired(listOf("BLUETOOTH_CONNECT"))
        } catch (e: IOException) {
            PrintResult.Failure("Failed to connect or print to printer ($deviceAddress): ${e.message}")
        } finally {
            try {
                socket?.close()
            } catch (_: Exception) {}
        }
    }
}
