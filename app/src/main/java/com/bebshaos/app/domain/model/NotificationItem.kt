package com.bebshaos.app.domain.model

enum class NotificationType {
    LOW_STOCK,
    OUT_OF_STOCK,
    CUSTOMER_DUE,
    PAYMENT_RECEIVED,
    NEW_ORDER,
    SYSTEM
}

data class NotificationItem(
    val id: String,
    val type: NotificationType = NotificationType.SYSTEM,
    val title: String,
    val message: String,
    val isRead: Boolean = false,
    val timeAgo: String = "এখনই"
)
