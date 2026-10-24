package com.bebshaos.app.domain.model

import com.bebshaos.app.data.local.entity.SyncQueueAction
import com.bebshaos.app.data.local.entity.SyncQueueEntityType
import com.bebshaos.app.data.local.entity.SyncQueueStatus

data class SyncQueueItem(
    val operationId: String,
    val organizationId: String,
    val entityType: SyncQueueEntityType,
    val action: SyncQueueAction,
    val clientId: String?,
    val serverId: String?,
    val idempotencyKey: String,
    val payloadJson: String,
    val status: SyncQueueStatus,
    val retryCount: Int,
    val lastError: String?,
    val createdAt: Long,
    val updatedAt: Long
)

data class SyncSyncStatus(
    val pendingCount: Int = 0,
    val lastSyncTimestamp: Long = 0L,
    val lastDownloadCursor: String? = null,
    val isSyncing: Boolean = false,
    val lastError: String? = null
)
