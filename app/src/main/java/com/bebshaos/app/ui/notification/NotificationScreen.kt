package com.bebshaos.app.ui.notification

import com.bebshaos.app.ui.theme.BsChip
import com.bebshaos.app.ui.theme.BsColors
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bebshaos.app.domain.model.NotificationItem
import com.bebshaos.app.domain.model.NotificationType

private val BrandTerracotta = BsColors.Brand
private val BrandCanvas = BsColors.Canvas
private val CardBorderColor = BsColors.Border
private val DarkTextColor = BsColors.Ink
private val MutedTextColor = BsColors.InkMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    viewModel: NotificationViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BrandCanvas,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "নোটিফিকেশন",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = DarkTextColor
                        )
                        if (state.unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BrandTerracotta)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${state.unreadCount} টি নতুন",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = DarkTextColor
                        )
                    }
                },
                actions = {
                    if (state.unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(BsColors.BrandSubtle)
                                .border(1.dp, BsColors.BrandBorder, RoundedCornerShape(8.dp))
                                .clickable { viewModel.markAllAsRead() }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DoneAll,
                                    contentDescription = "Mark all read",
                                    tint = BrandTerracotta,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "সব পড়া হয়েছে",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = BrandTerracotta,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { viewModel.refresh() },
                        enabled = !state.isLoading
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = BrandTerracotta
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "আবার লোড করুন",
                                tint = DarkTextColor
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BsColors.Canvas
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            // Filter bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BsChip(
                    label = "সব নোটিফিকেশন",
                    selected = state.filter == NotificationFilter.ALL,
                    onClick = { viewModel.setFilter(NotificationFilter.ALL) }
                )
                BsChip(
                    label = "না পড়া (${state.unreadCount})",
                    selected = state.filter == NotificationFilter.UNREAD,
                    onClick = { viewModel.setFilter(NotificationFilter.UNREAD) }
                )
            }

            if (state.isLoading && state.notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = BrandTerracotta)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "নোটিফিকেশন লোড হচ্ছে...",
                            fontSize = 14.sp,
                            color = MutedTextColor
                        )
                    }
                }
            } else if (state.notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(BsColors.BrandSubtle),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsNone,
                                contentDescription = null,
                                tint = BrandTerracotta,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (state.filter == NotificationFilter.UNREAD) "কোনো না পড়া নোটিফিকেশন নেই" else "কোনো নোটিফিকেশন পাওয়া যায়নি",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkTextColor
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "আপনার ব্যবসার স্টক অ্যালার্ট, বকেয়া তাগাদা এবং বিক্রির তথ্য এখানে স্বয়ংক্রিয়ভাবে দেখাবে।",
                            fontSize = 13.sp,
                            color = MutedTextColor,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = state.notifications,
                        key = { it.id }
                    ) { notification ->
                        NotificationCard(
                            item = notification,
                            onItemClick = { viewModel.markAsRead(notification.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: NotificationItem,
    onItemClick: () -> Unit
) {
    val visualProps = getNotificationVisual(item.type)
    val cardBg = if (item.isRead) Color.White else BsColors.BrandSubtle
    val borderColor = if (item.isRead) Color.Transparent else BsColors.BrandBorder

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onItemClick),
        shape = RoundedCornerShape(12.dp),
        color = cardBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        shadowElevation = if (item.isRead) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Icon container
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(visualProps.bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = visualProps.icon,
                    contentDescription = null,
                    tint = visualProps.iconColor,
                    modifier = Modifier.size(22.dp)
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
                        text = item.title,
                        fontWeight = if (item.isRead) FontWeight.SemiBold else FontWeight.Bold,
                        fontSize = 14.sp,
                        color = DarkTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (!item.isRead) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(BrandTerracotta)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.message,
                    fontSize = 13.sp,
                    color = if (item.isRead) MutedTextColor else BsColors.Ink,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.timeAgo,
                        fontSize = 11.5.sp,
                        color = BsColors.InkMuted,
                        fontWeight = FontWeight.Medium
                    )

                    if (!item.isRead) {
                        Text(
                            text = "ট্যাপ করে পড়ুন",
                            fontSize = 11.5.sp,
                            color = BrandTerracotta,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = BsColors.Success,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "পড়া হয়েছে",
                                fontSize = 11.5.sp,
                                color = BsColors.Success,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class NotificationVisual(
    val icon: ImageVector,
    val iconColor: Color,
    val bgColor: Color
)

private fun getNotificationVisual(type: NotificationType): NotificationVisual {
    return when (type) {
        NotificationType.LOW_STOCK -> NotificationVisual(
            icon = Icons.Outlined.Warning,
            iconColor = BsColors.Brand,
            bgColor = BsColors.BrandSubtle
        )
        NotificationType.OUT_OF_STOCK -> NotificationVisual(
            icon = Icons.Outlined.ErrorOutline,
            iconColor = BsColors.Danger,
            bgColor = BsColors.DangerSubtle
        )
        NotificationType.CUSTOMER_DUE -> NotificationVisual(
            icon = Icons.Outlined.AccountBalanceWallet,
            iconColor = BsColors.Info,
            bgColor = BsColors.InfoSubtle
        )
        NotificationType.PAYMENT_RECEIVED -> NotificationVisual(
            icon = Icons.Outlined.Check,
            iconColor = BsColors.Success,
            bgColor = BsColors.SuccessSubtle
        )
        NotificationType.NEW_ORDER -> NotificationVisual(
            icon = Icons.Outlined.ShoppingCart,
            iconColor = BsColors.Info,
            bgColor = BsColors.InfoSubtle
        )
        NotificationType.SYSTEM -> NotificationVisual(
            icon = Icons.Outlined.Notifications,
            iconColor = BsColors.InkSecondary,
            bgColor = BsColors.SurfaceSunken
        )
    }
}
