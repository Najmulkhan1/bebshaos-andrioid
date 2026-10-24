package com.bebshaos.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class SyncQueueStatus {
    PENDING,
    PROCESSING,
    SYNCED,
    CONFLICT,
    REJECTED
}

enum class SyncQueueEntityType {
    CUSTOMER,
    CATEGORY,
    PRODUCT,
    SALE,
    PAYMENT,
    INVENTORY_ADJUSTMENT
}

enum class SyncQueueAction {
    CREATE,
    UPDATE,
    DELETE
}

@Entity(
    tableName = "sync_queue",
    indices = [
        Index(value = ["organizationId", "status"]),
        Index(value = ["organizationId", "createdAt"]),
        Index(value = ["idempotencyKey"], unique = true)
    ]
)
data class SyncQueueEntity(
    @PrimaryKey
    val operationId: String,
    val organizationId: String,
    val entityType: SyncQueueEntityType,
    val action: SyncQueueAction,
    val clientId: String?,
    val serverId: String?,
    val idempotencyKey: String,
    val payloadJson: String,
    val status: SyncQueueStatus = SyncQueueStatus.PENDING,
    val retryCount: Int = 0,
    val lastError: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "sync_metadata",
    indices = [
        Index(value = ["organizationId"], unique = true)
    ]
)
data class SyncMetadataEntity(
    @PrimaryKey
    val organizationId: String,
    val lastDownloadCursor: String? = null,
    val lastSyncTimestamp: Long = 0L,
    val lastSyncError: String? = null
)
