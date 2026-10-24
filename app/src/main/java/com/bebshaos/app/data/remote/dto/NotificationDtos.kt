package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class NotificationDto(
    val id: String,
    val type: String = "SYSTEM",
    val title: String,
    val message: String,
    val userId: String? = null,
    val organizationId: String? = null,
    val entityType: String? = null,
    val entityId: String? = null,
    val isRead: Boolean = false,
    val createdAt: String? = null
)

@Serializable
data class NotificationListResponse(
    val data: List<NotificationDto> = emptyList()
)

@Serializable
data class UnreadCountResponse(
    val count: Int = 0
)
