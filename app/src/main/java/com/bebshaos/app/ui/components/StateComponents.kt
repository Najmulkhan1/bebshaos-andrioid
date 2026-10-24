package com.bebshaos.app.ui.components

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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Warning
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

    if (isOffline) {
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFFFFBEB),
                contentColor = Color(0xFF78350F)
            ),
            border = BorderStroke(1.dp, Color(0xFFFDE68A)),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xFFFEF3C7), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = "Offline Mode",
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ইন্টারনেট নেই (অফলাইন মোড চালু)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF92400E)
                            )
                        )
                        IconButton(
                            onClick = {
                                isDismissed = true
                                onDismiss?.invoke()
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "বর্তমানে কোনো ইন্টারনেট সংযোগ নেই। চিন্তার কিছু নেই! আপনি অফলাইনেও নিশ্চিন্তে সকল হিসাব ও পণ্য বিক্রি চালিয়ে যেতে পারেন। ইন্টারনেট পেলেই সমস্ত তথ্য স্বয়ংক্রিয়ভাবে পুশ ও সিঙ্ক (Auto Push) হয়ে যাবে।",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color(0xFF78350F),
                            lineHeight = 18.sp
                        )
                    )
                }
            }
        }
    } else {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFFEE2E2),
                contentColor = Color(0xFF991B1B)
            ),
            border = BorderStroke(1.dp, Color(0xFFFECACA)),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(Color(0xFFFCA5A5).copy(alpha = 0.35f), shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Error",
                        tint = Color(0xFFB91C1C),
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color(0xFF991B1B),
                        lineHeight = 16.sp
                    ),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        isDismissed = true
                        onDismiss?.invoke()
                    },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color(0xFF991B1B),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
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
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}
