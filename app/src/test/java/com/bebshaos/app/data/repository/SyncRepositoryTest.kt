package com.bebshaos.app.data.repository

import com.bebshaos.app.data.local.BebshaDatabase
import com.bebshaos.app.data.local.dao.SyncQueueDao
import com.bebshaos.app.data.local.entity.SyncMetadataEntity
import com.bebshaos.app.data.local.entity.SyncQueueAction
import com.bebshaos.app.data.local.entity.SyncQueueEntity
import com.bebshaos.app.data.local.entity.SyncQueueEntityType
import com.bebshaos.app.data.local.entity.SyncQueueStatus
import com.bebshaos.app.data.remote.api.SyncApiService
import com.bebshaos.app.data.remote.dto.CategoryDto
import com.bebshaos.app.data.remote.dto.CustomerDto
import com.bebshaos.app.data.remote.dto.ProductDto
import com.bebshaos.app.data.remote.dto.SyncDownloadResponseDto
import com.bebshaos.app.data.remote.dto.SyncEntityTypeDto
import com.bebshaos.app.data.remote.dto.SyncOperationResultDto
import com.bebshaos.app.data.remote.dto.SyncOperationStatusDto
import com.bebshaos.app.data.remote.dto.SyncUploadResponseDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class SyncRepositoryTest {

    private val syncApiService: SyncApiService = mockk()
    private val categoryDao: com.bebshaos.app.data.local.dao.CategoryDao = mockk(relaxed = true)
    private val productDao: com.bebshaos.app.data.local.dao.ProductDao = mockk(relaxed = true)
    private val customerDao: com.bebshaos.app.data.local.dao.CustomerDao = mockk(relaxed = true)
    private val syncQueueDao: SyncQueueDao = mockk(relaxed = true)

    private lateinit var repository: SyncRepositoryImpl

    private val orgId = "org-1"

    @Before
    fun setup() {
        repository = SyncRepositoryImpl(
            syncApiService = syncApiService,
            categoryDao = categoryDao,
            productDao = productDao,
            customerDao = customerDao,
            syncQueueDao = syncQueueDao
        )
    }

    @Test
    fun `enqueueOperation persists pending item with idempotencyKey`() = runTest {
        val result = repository.enqueueOperation(
            organizationId = orgId,
            entityType = SyncQueueEntityType.SALE,
            action = SyncQueueAction.CREATE,
            clientId = "client-sale-1",
            serverId = null,
            idempotencyKey = "idem-key-101",
            payloadJson = """{"totalAmount":100}"""
        )

        assertTrue(result.isSuccess)
        coVerify {
            syncQueueDao.insertOperation(match {
                it.organizationId == orgId &&
                        it.entityType == SyncQueueEntityType.SALE &&
                        it.idempotencyKey == "idem-key-101" &&
                        it.status == SyncQueueStatus.PENDING
            })
        }
    }

    @Test
    fun `processPendingUploads marks synced when server confirms success`() = runTest {
        val pendingOp = SyncQueueEntity(
            operationId = "op-1",
            organizationId = orgId,
            entityType = SyncQueueEntityType.CUSTOMER,
            action = SyncQueueAction.CREATE,
            clientId = "c-1",
            serverId = null,
            idempotencyKey = "k-1",
            payloadJson = """{"name":"Rahim"}""",
            status = SyncQueueStatus.PENDING
        )

        coEvery { syncQueueDao.getOperationsByStatus(orgId, SyncQueueStatus.PENDING, any()) } returns listOf(pendingOp)
        coEvery { syncQueueDao.transitionStatus("op-1", SyncQueueStatus.PENDING, SyncQueueStatus.PROCESSING, any()) } returns 1

        val mockResponse = SyncUploadResponseDto(
            batchId = "batch-1",
            processedCount = 1,
            successCount = 1,
            conflictCount = 0,
            rejectedCount = 0,
            results = listOf(
                SyncOperationResultDto(
                    operationId = "op-1",
                    status = SyncOperationStatusDto.SUCCESS,
                    entityType = SyncEntityTypeDto.CUSTOMER,
                    serverId = "server-cust-1"
                )
            )
        )
        coEvery { syncApiService.uploadBatch(orgId, any(), any()) } returns Response.success(
            com.bebshaos.app.data.remote.dto.SyncUploadEnvelopeDto(data = mockResponse)
        )

        val result = repository.processPendingUploads(orgId)

        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull())
        coVerify { syncQueueDao.markSynced("op-1", "server-cust-1", any()) }
    }

    @Test
    fun `processPendingUploads handles conflict and marks CONFLICT status`() = runTest {
        val pendingOp = SyncQueueEntity(
            operationId = "op-conflict",
            organizationId = orgId,
            entityType = SyncQueueEntityType.SALE,
            action = SyncQueueAction.CREATE,
            clientId = "c-sale",
            serverId = null,
            idempotencyKey = "k-conflict",
            payloadJson = """{"totalAmount":500}""",
            status = SyncQueueStatus.PENDING
        )

        coEvery { syncQueueDao.getOperationsByStatus(orgId, SyncQueueStatus.PENDING, any()) } returns listOf(pendingOp)
        coEvery { syncQueueDao.transitionStatus("op-conflict", SyncQueueStatus.PENDING, SyncQueueStatus.PROCESSING, any()) } returns 1

        val mockResponse = SyncUploadResponseDto(
            batchId = "batch-2",
            processedCount = 1,
            successCount = 0,
            conflictCount = 1,
            rejectedCount = 0,
            results = listOf(
                SyncOperationResultDto(
                    operationId = "op-conflict",
                    status = SyncOperationStatusDto.CONFLICT,
                    entityType = SyncEntityTypeDto.SALE,
                    message = "Insufficient stock for item"
                )
            )
        )
        coEvery { syncApiService.uploadBatch(orgId, any(), any()) } returns Response.success(
            com.bebshaos.app.data.remote.dto.SyncUploadEnvelopeDto(data = mockResponse)
        )

        val result = repository.processPendingUploads(orgId)

        assertTrue(result.isSuccess)
        coVerify { syncQueueDao.markFailed("op-conflict", SyncQueueStatus.CONFLICT, match { it.contains("Insufficient stock") }, any()) }
    }

    @Test
    fun `processIncrementalDownload updates cursor and saves metadata`() = runTest {
        coEvery { syncQueueDao.getMetadata(orgId) } returns null

        val downloadDto = SyncDownloadResponseDto(
            serverTime = "2026-10-11T12:00:00Z",
            nextCursor = "2026-10-11T12:00:00Z",
            hasMore = false,
            customers = emptyList(),
            categories = emptyList(),
            products = emptyList()
        )
        coEvery { syncApiService.downloadChanges(orgId, any(), any(), any()) } returns Response.success(
            com.bebshaos.app.data.remote.dto.SyncDownloadEnvelopeDto(data = downloadDto)
        )

        val result = repository.processIncrementalDownload(orgId)

        assertTrue(result.isSuccess)
        assertEquals("2026-10-11T12:00:00Z", result.getOrNull())
        coVerify { syncQueueDao.saveMetadata(match { it.lastDownloadCursor == "2026-10-11T12:00:00Z" }) }
    }
}
