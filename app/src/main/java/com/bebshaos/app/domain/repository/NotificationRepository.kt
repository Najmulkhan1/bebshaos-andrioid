package com.bebshaos.app.domain.repository

import com.bebshaos.app.domain.model.NotificationItem
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    val notificationsFlow: Flow<List<NotificationItem>>
    val unreadCountFlow: Flow<Int>
    suspend fun refreshNotifications(organizationId: String? = null): Result<List<NotificationItem>>
    suspend fun markAsRead(notificationId: String): Result<Unit>
    suspend fun markAllAsRead(): Result<Unit>
    suspend fun getUnreadCount(): Int
}
