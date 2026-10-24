package com.bebshaos.app.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.bebshaos.app.data.local.BebshaDatabase
import com.bebshaos.app.data.local.entity.SyncMetadataEntity
import com.bebshaos.app.data.local.entity.SyncQueueAction
import com.bebshaos.app.data.local.entity.SyncQueueEntity
import com.bebshaos.app.data.local.entity.SyncQueueEntityType
import com.bebshaos.app.data.local.entity.SyncQueueStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyncQueueDaoTest {

    private lateinit var database: BebshaDatabase
    private lateinit var syncQueueDao: SyncQueueDao

    private val orgA = "org_alpha"
    private val orgB = "org_beta"

    @Before
    fun initDb() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BebshaDatabase::class.java
        ).allowMainThreadQueries().build()

        syncQueueDao = database.syncQueueDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun `persists operations and enforces tenant isolation`() = runBlocking {
        val opA = SyncQueueEntity(
            operationId = "op-1",
            organizationId = orgA,
            entityType = SyncQueueEntityType.CUSTOMER,
            action = SyncQueueAction.CREATE,
            clientId = "client-cust-1",
            serverId = null,
            idempotencyKey = "key-1",
            payloadJson = """{"name":"Rahim"}""",
            status = SyncQueueStatus.PENDING
        )

        val opB = SyncQueueEntity(
            operationId = "op-2",
            organizationId = orgB,
            entityType = SyncQueueEntityType.SALE,
            action = SyncQueueAction.CREATE,
            clientId = "client-sale-1",
            serverId = null,
            idempotencyKey = "key-2",
            payloadJson = """{"totalAmount":500}""",
            status = SyncQueueStatus.PENDING
        )

        syncQueueDao.insertOperation(opA)
        syncQueueDao.insertOperation(opB)

        // Query Org A
        val orgAOps = syncQueueDao.observeAllOperations(orgA).first()
        assertEquals(1, orgAOps.size)
        assertEquals("op-1", orgAOps.first().operationId)
        assertEquals(1, syncQueueDao.getPendingCount(orgA))

        // Query Org B
        val orgBOps = syncQueueDao.observeAllOperations(orgB).first()
        assertEquals(1, orgBOps.size)
        assertEquals("op-2", orgBOps.first().operationId)
        assertEquals(1, syncQueueDao.getPendingCount(orgB))
    }

    @Test
    fun `atomic status transition claims item preventing concurrent workers`() = runBlocking {
        val op = SyncQueueEntity(
            operationId = "op-claim",
            organizationId = orgA,
            entityType = SyncQueueEntityType.CUSTOMER,
            action = SyncQueueAction.CREATE,
            clientId = "c-1",
            serverId = null,
            idempotencyKey = "key-claim",
            payloadJson = "{}",
            status = SyncQueueStatus.PENDING
        )
        syncQueueDao.insertOperation(op)

        // Worker 1 claims item
        val claimedByWorker1 = syncQueueDao.transitionStatus(
            operationId = "op-claim",
            expectedCurrentStatus = SyncQueueStatus.PENDING,
            newStatus = SyncQueueStatus.PROCESSING
        )
        assertEquals(1, claimedByWorker1)

        // Worker 2 attempts to claim same item - must fail
        val claimedByWorker2 = syncQueueDao.transitionStatus(
            operationId = "op-claim",
            expectedCurrentStatus = SyncQueueStatus.PENDING,
            newStatus = SyncQueueStatus.PROCESSING
        )
        assertEquals(0, claimedByWorker2)

        val current = syncQueueDao.getOperationById("op-claim")
        assertEquals(SyncQueueStatus.PROCESSING, current?.status)
    }

    @Test
    fun `tracks cursor metadata per organization`() = runBlocking {
        val metaA = SyncMetadataEntity(
            organizationId = orgA,
            lastDownloadCursor = "2026-10-11T12:00:00Z",
            lastSyncTimestamp = 1000L
        )
        syncQueueDao.saveMetadata(metaA)

        val retrievedA = syncQueueDao.getMetadata(orgA)
        assertEquals("2026-10-11T12:00:00Z", retrievedA?.lastDownloadCursor)

        val retrievedB = syncQueueDao.getMetadata(orgB)
        assertNull(retrievedB)
    }

    @Test
    fun `recovers stale PROCESSING operations back to PENDING after timeout`() = runBlocking {
        val staleOp = SyncQueueEntity(
            operationId = "op-stale",
            organizationId = orgA,
            entityType = SyncQueueEntityType.PRODUCT,
            action = SyncQueueAction.CREATE,
            clientId = "c-p",
            serverId = null,
            idempotencyKey = "key-stale",
            payloadJson = "{}",
            status = SyncQueueStatus.PROCESSING,
            updatedAt = 1000L // 1000ms is in the past
        )
        syncQueueDao.insertOperation(staleOp)

        // Stale threshold is 5000L, so updatedAt (1000L) is strictly older
        val recoveredCount = syncQueueDao.recoverStaleProcessingOperations(
            orgId = orgA,
            staleThreshold = 5000L
        )
        assertEquals(1, recoveredCount)

        val updated = syncQueueDao.getOperationById("op-stale")
        assertEquals(SyncQueueStatus.PENDING, updated?.status)
    }
}
