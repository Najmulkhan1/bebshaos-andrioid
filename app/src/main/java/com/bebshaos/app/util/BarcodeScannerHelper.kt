package com.bebshaos.app.util

import android.content.Context
import android.widget.Toast
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning

object BarcodeScannerHelper {

    fun scanBarcode(
        context: Context,
        onSuccess: (String) -> Unit,
        onError: ((Exception) -> Unit)? = null,
        onCancel: (() -> Unit)? = null
    ) {
        try {
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_ALL_FORMATS
                )
                .enableAutoZoom()
                .build()

            val scanner = GmsBarcodeScanning.getClient(context, options)
            scanner.startScan()
                .addOnSuccessListener { barcode: Barcode ->
                    val rawValue = barcode.rawValue
                    if (!rawValue.isNullOrBlank()) {
                        onSuccess(rawValue.trim())
                    } else {
                        Toast.makeText(context, "বারকোড শনাক্ত করা যায়নি", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnCanceledListener {
                    onCancel?.invoke()
                }
                .addOnFailureListener { exception: Exception ->
                    onError?.invoke(exception)
                        ?: Toast.makeText(
                            context,
                            "স্ক্যানার লোড করা যায়নি: ${exception.localizedMessage ?: "ত্রুটি"}",
                            Toast.LENGTH_SHORT
                        ).show()
                }
        } catch (e: Exception) {
            onError?.invoke(e)
                ?: Toast.makeText(
                    context,
                    "ক্যামেরা স্ক্যানার চালু করা যায়নি: ${e.localizedMessage}",
                    Toast.LENGTH_SHORT
                ).show()
        }
    }
}
