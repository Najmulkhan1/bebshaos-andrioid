package com.bebshaos.app.domain.repository

import com.bebshaos.app.data.local.entity.SyncQueueAction
import com.bebshaos.app.data.local.entity.SyncQueueEntityType
import com.bebshaos.app.domain.model.SyncQueueItem
import com.bebshaos.app.domain.model.SyncSyncStatus
import kotlinx.coroutines.flow.Flow

interface SyncRepository {

    fun observeQueue(organizationId: String): Flow<List<SyncQueueItem>>

    fun observePendingCount(organizationId: String): Flow<Int>

    fun observeSyncStatus(organizationId: String): Flow<SyncSyncStatus>

    suspend fun enqueueOperation(
        organizationId: String,
        entityType: SyncQueueEntityType,
        action: SyncQueueAction,
        clientId: String?,
        serverId: String?,
        idempotencyKey: String,
        payloadJson: String
    ): Result<String>

    suspend fun retryOperation(operationId: String): Result<Unit>

    suspend fun syncNow(organizationId: String): Result<Unit>

    suspend fun processPendingUploads(organizationId: String): Result<Int>

    suspend fun processIncrementalDownload(organizationId: String): Result<String>
}
