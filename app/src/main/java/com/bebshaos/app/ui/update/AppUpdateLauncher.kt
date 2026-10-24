package com.bebshaos.app.ui.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.bebshaos.app.domain.model.AppUpdateInfo

object AppUpdateLauncher {

    fun launchUpdate(context: Context, updateInfo: AppUpdateInfo) {
        if (updateInfo.source.equals("playstore", ignoreCase = true)) {
            val playStoreIntent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("market://details?id=${context.packageName}")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(playStoreIntent)
                return
            } catch (_: Exception) {
                val webIntent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse(updateInfo.playStoreUrl)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                try {
                    context.startActivity(webIntent)
                } catch (_: Exception) {
                    // Ignored
                }
                return
            }
        }

        val downloadIntent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse(updateInfo.downloadUrl)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(downloadIntent)
        } catch (_: Exception) {
            // Ignored
        }
    }
}
