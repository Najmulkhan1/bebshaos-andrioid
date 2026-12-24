package com.bebshaos.app.ui.components

import androidx.compose.ui.text.style.TextAlign
import com.bebshaos.app.ui.theme.BsTone
import com.bebshaos.app.ui.theme.BsNotice
import com.bebshaos.app.ui.theme.BsColors
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FullScreenLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

fun isNetworkOrOfflineError(message: String?): Boolean {
    if (message.isNullOrBlank()) return false
    val lower = message.lowercase()
    return lower.contains("unable to resolve host") ||
            lower.contains("no address associated with hostname") ||
            lower.contains("failed to connect") ||
            lower.contains("unknownhostexception") ||
            lower.contains("connectexception") ||
            lower.contains("sockettimeoutexception") ||
            lower.contains("timeout") ||
            lower.contains("network error") ||
            lower.contains("connection refused") ||
            lower.contains("no route to host") ||
            lower.contains("network is unreachable") ||
            lower.contains("offline") ||
            lower.contains("software caused connection abort") ||
            lower.contains("sslhandshakeexception") ||
            lower.contains("connection reset")
}

const val OFFLINE_FRIENDLY_MESSAGE =
    "বর্তমানে কোনো ইন্টারনেট সংযোগ নেই। চিন্তার কিছু নেই! আপনি অফলাইনেও নিশ্চিন্তে সকল হিসাব ও পণ্য বিক্রি চালিয়ে যেতে পারেন। ইন্টারনেট সংযোগ পেলেই সমস্ত তথ্য স্বয়ংক্রিয়ভাবে ক্লাউডে পুশ ও সিঙ্ক (Auto Push) হয়ে যাবে।"

fun formatUserFriendlyError(errorMessage: String?): String {
    if (errorMessage.isNullOrBlank()) return "একটি সমস্যা হয়েছে"
    if (isNetworkOrOfflineError(errorMessage)) {
        return OFFLINE_FRIENDLY_MESSAGE
    }
    return errorMessage
}

@Composable
fun ErrorBanner(
    errorMessage: String,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) {
    var isDismissed by remember(errorMessage) { mutableStateOf(false) }
    if (isDismissed) return

    val isOffline = isNetworkOrOfflineError(errorMessage)
    BsNotice(
        title = if (isOffline) "ইন্টারনেট নেই" else null,
        text = if (isOffline) "বিক্রি ও হিসাব চালিয়ে যান। ইন্টারনেট এলে সব তথ্য নিজে থেকেই জমা হয়ে যাবে।" else errorMessage,
        icon = if (isOffline) Icons.Outlined.CloudOff else Icons.Outlined.Warning,
        tone = if (isOffline) BsTone.Warning else BsTone.Danger,
        modifier = modifier,
        trailing = {
            IconButton(onClick = { isDismissed = true; onDismiss?.invoke() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Outlined.Close, contentDescription = "বন্ধ করুন", tint = BsColors.InkSecondary, modifier = Modifier.size(18.dp))
            }
        }
    )
}

@Composable
fun EmptyStateView(
    message: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = BsColors.InkMuted,
            textAlign = TextAlign.Center
        )
    }
}
