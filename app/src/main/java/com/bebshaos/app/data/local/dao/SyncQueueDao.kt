package com.bebshaos.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.bebshaos.app.data.local.entity.SyncMetadataEntity
import com.bebshaos.app.data.local.entity.SyncQueueEntity
import com.bebshaos.app.data.local.entity.SyncQueueStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncQueueDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertOperation(entity: SyncQueueEntity)

    @Update
    suspend fun updateOperation(entity: SyncQueueEntity)

    @Query("SELECT * FROM sync_queue WHERE operationId = :operationId")
    suspend fun getOperationById(operationId: String): SyncQueueEntity?

    @Query("SELECT * FROM sync_queue WHERE clientId = :clientId OR operationId = :clientId LIMIT 1")
    suspend fun getOperationByClientId(clientId: String): SyncQueueEntity?

    @Query("SELECT * FROM sync_queue WHERE organizationId = :orgId AND status = :status ORDER BY createdAt ASC LIMIT :limit")
    suspend fun getOperationsByStatus(
        orgId: String,
        status: SyncQueueStatus,
        limit: Int = 50
    ): List<SyncQueueEntity>

    @Query("SELECT * FROM sync_queue WHERE organizationId = :orgId ORDER BY createdAt DESC")
    fun observeAllOperations(orgId: String): Flow<List<SyncQueueEntity>>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE organizationId = :orgId AND status = :status")
    fun observeCountByStatus(orgId: String, status: SyncQueueStatus): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE organizationId = :orgId AND status = 'PENDING'")
    suspend fun getPendingCount(orgId: String): Int

    @Query("UPDATE sync_queue SET status = 'PENDING', updatedAt = :timestamp WHERE organizationId = :orgId AND status = 'PROCESSING' AND updatedAt < :staleThreshold")
    suspend fun recoverStaleProcessingOperations(
        orgId: String,
        staleThreshold: Long,
        timestamp: Long = System.currentTimeMillis()
    ): Int

    @Query("UPDATE sync_queue SET status = :newStatus, updatedAt = :timestamp WHERE operationId = :operationId AND status = :expectedCurrentStatus")
    suspend fun transitionStatus(
        operationId: String,
        expectedCurrentStatus: SyncQueueStatus,
        newStatus: SyncQueueStatus,
        timestamp: Long = System.currentTimeMillis()
    ): Int

    @Query("UPDATE sync_queue SET status = :status, retryCount = retryCount + 1, lastError = :error, updatedAt = :timestamp WHERE operationId = :operationId")
    suspend fun markFailed(
        operationId: String,
        status: SyncQueueStatus,
        error: String?,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE sync_queue SET status = 'SYNCED', serverId = :serverId, updatedAt = :timestamp WHERE operationId = :operationId")
    suspend fun markSynced(
        operationId: String,
        serverId: String?,
        timestamp: Long = System.currentTimeMillis()
    )

    @Query("UPDATE sync_queue SET status = 'PENDING', retryCount = 0, lastError = null, updatedAt = :timestamp WHERE operationId = :operationId")
    suspend fun resetToPending(
        operationId: String,
        timestamp: Long = System.currentTimeMillis()
    )

    // Sync Metadata / Cursor queries
    @Query("SELECT * FROM sync_metadata WHERE organizationId = :orgId")
    suspend fun getMetadata(orgId: String): SyncMetadataEntity?

    @Query("SELECT * FROM sync_metadata WHERE organizationId = :orgId")
    fun observeMetadata(orgId: String): Flow<SyncMetadataEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMetadata(metadata: SyncMetadataEntity)

    @Query("UPDATE sync_metadata SET lastDownloadCursor = :cursor, lastSyncTimestamp = :timestamp WHERE organizationId = :orgId")
    suspend fun updateCursor(orgId: String, cursor: String, timestamp: Long = System.currentTimeMillis())
}
