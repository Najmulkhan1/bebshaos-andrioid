package com.bebshaos.app.data.repository

import androidx.room.withTransaction
import com.bebshaos.app.data.local.BebshaDatabase
import com.bebshaos.app.data.local.dao.SyncQueueDao
import com.bebshaos.app.data.local.entity.CategoryEntity
import com.bebshaos.app.data.local.entity.CustomerEntity
import com.bebshaos.app.data.local.entity.ProductEntity
import com.bebshaos.app.data.local.entity.SyncMetadataEntity
import com.bebshaos.app.data.local.entity.SyncQueueAction
import com.bebshaos.app.data.local.entity.SyncQueueEntity
import com.bebshaos.app.data.local.entity.SyncQueueEntityType
import com.bebshaos.app.data.local.entity.SyncQueueStatus
import com.bebshaos.app.data.remote.api.SyncApiService
import com.bebshaos.app.data.remote.dto.SyncEntityTypeDto
import com.bebshaos.app.data.remote.dto.SyncOperationActionDto
import com.bebshaos.app.data.remote.dto.SyncOperationDto
import com.bebshaos.app.data.remote.dto.SyncOperationStatusDto
import com.bebshaos.app.data.remote.dto.SyncUploadRequestDto
import com.bebshaos.app.domain.model.SyncQueueItem
import com.bebshaos.app.domain.model.SyncSyncStatus
import com.bebshaos.app.domain.repository.SyncRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.util.UUID

class SyncRepositoryImpl(
    private val syncApiService: SyncApiService,
    private val categoryDao: com.bebshaos.app.data.local.dao.CategoryDao,
    private val productDao: com.bebshaos.app.data.local.dao.ProductDao,
    private val customerDao: com.bebshaos.app.data.local.dao.CustomerDao,
    private val syncQueueDao: SyncQueueDao,
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true }
) : SyncRepository {

    override fun observeQueue(organizationId: String): Flow<List<SyncQueueItem>> {
        return syncQueueDao.observeAllOperations(organizationId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override fun observePendingCount(organizationId: String): Flow<Int> {
        return syncQueueDao.observeCountByStatus(organizationId, SyncQueueStatus.PENDING)
    }

    override fun observeSyncStatus(organizationId: String): Flow<SyncSyncStatus> {
        return combine(
            syncQueueDao.observeCountByStatus(organizationId, SyncQueueStatus.PENDING),
            syncQueueDao.observeMetadata(organizationId)
        ) { pendingCount, metadata ->
            SyncSyncStatus(
                pendingCount = pendingCount,
                lastSyncTimestamp = metadata?.lastSyncTimestamp ?: 0L,
                lastDownloadCursor = metadata?.lastDownloadCursor,
                isSyncing = false,
                lastError = metadata?.lastSyncError
            )
        }
    }

    override suspend fun enqueueOperation(
        organizationId: String,
        entityType: SyncQueueEntityType,
        action: SyncQueueAction,
        clientId: String?,
        serverId: String?,
        idempotencyKey: String,
        payloadJson: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val operationId = UUID.randomUUID().toString()
            val entity = SyncQueueEntity(
                operationId = operationId,
                organizationId = organizationId,
                entityType = entityType,
                action = action,
                clientId = clientId ?: UUID.randomUUID().toString(),
                serverId = serverId,
                idempotencyKey = idempotencyKey,
                payloadJson = payloadJson,
                status = SyncQueueStatus.PENDING,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            syncQueueDao.insertOperation(entity)
            Result.success(operationId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun retryOperation(operationId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            syncQueueDao.resetToPending(operationId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun syncNow(organizationId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // 1. Process pending offline uploads first
            processPendingUploads(organizationId)

            // 2. Incremental download changes since last cursor
            processIncrementalDownload(organizationId)

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun processPendingUploads(organizationId: String): Result<Int> = withContext(Dispatchers.IO) {
        var operationsToUpload = emptyList<SyncQueueEntity>()
        try {
            // Recover any operations left in PROCESSING status due to process death or worker cancellation (older than 2 minutes)
            val staleThreshold = System.currentTimeMillis() - 120_000L
            syncQueueDao.recoverStaleProcessingOperations(organizationId, staleThreshold)

            // Fetch pending items
            val pendingEntities = syncQueueDao.getOperationsByStatus(
                orgId = organizationId,
                status = SyncQueueStatus.PENDING,
                limit = 50
            )

            if (pendingEntities.isEmpty()) {
                return@withContext Result.success(0)
            }

            // Claim items into PROCESSING status
            val claimedIds = mutableListOf<String>()
            for (entity in pendingEntities) {
                val updated = syncQueueDao.transitionStatus(
                    operationId = entity.operationId,
                    expectedCurrentStatus = SyncQueueStatus.PENDING,
                    newStatus = SyncQueueStatus.PROCESSING
                )
                if (updated > 0) {
                    claimedIds.add(entity.operationId)
                }
            }

            operationsToUpload = pendingEntities.filter { it.operationId in claimedIds }
            if (operationsToUpload.isEmpty()) {
                return@withContext Result.success(0)
            }

            // Map to DTOs
            val dtoList = operationsToUpload.map { op ->
                val jsonObjectData = try {
                    json.parseToJsonElement(op.payloadJson).jsonObject
                } catch (e: Exception) {
                    JsonObject(emptyMap())
                }

                SyncOperationDto(
                    operationId = op.operationId,
                    entityType = op.entityType.toDto(),
                    action = op.action.toDto(),
                    clientId = op.clientId,
                    serverId = op.serverId,
                    clientTimestamp = java.time.Instant.ofEpochMilli(op.createdAt).toString(),
                    data = jsonObjectData
                )
            }

            val request = SyncUploadRequestDto(operations = dtoList)

            // Execute network call OUTSIDE of database transaction
            val response = syncApiService.uploadBatch(organizationId, request)

            if (response.isSuccessful && response.body() != null) {
                val envelope = response.body()!!
                val body = envelope.data ?: throw Exception("Upload response data was empty")
                var processedSuccess = 0

                for (res in body.results) {
                    when (res.status) {
                        SyncOperationStatusDto.SUCCESS -> {
                            syncQueueDao.markSynced(res.operationId, res.serverId)
                            val matchedOp = operationsToUpload.find { it.operationId == res.operationId }
                            matchedOp?.clientId?.let { clientId ->
                                when (matchedOp.entityType) {
                                    SyncQueueEntityType.PRODUCT -> productDao.deleteProductById(clientId)
                                    SyncQueueEntityType.CATEGORY -> categoryDao.deleteCategoryById(clientId)
                                    SyncQueueEntityType.CUSTOMER -> customerDao.deleteCustomerById(clientId)
                                    else -> {}
                                }
                            }
                            processedSuccess++
                        }
                        SyncOperationStatusDto.CONFLICT -> {
                            syncQueueDao.markFailed(
                                operationId = res.operationId,
                                status = SyncQueueStatus.CONFLICT,
                                error = res.message ?: res.conflictDetails?.reason ?: "Conflict detected"
                            )
                        }
                        SyncOperationStatusDto.REJECTED, SyncOperationStatusDto.SKIPPED -> {
                            syncQueueDao.markFailed(
                                operationId = res.operationId,
                                status = SyncQueueStatus.REJECTED,
                                error = res.message ?: "Rejected by server"
                            )
                        }
                    }
                }
                productDao.cleanupDuplicateClientProducts(organizationId)
                categoryDao.cleanupDuplicateClientCategories(organizationId)
                customerDao.cleanupDuplicateClientCustomers(organizationId)
                Result.success(processedSuccess)
            } else {
                val errorMsg = "Upload batch failed with status code ${response.code()}"
                // Reset claimed items back to PENDING with error increment
                for (op in operationsToUpload) {
                    syncQueueDao.markFailed(op.operationId, SyncQueueStatus.PENDING, errorMsg)
                }
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            val errorMsg = e.localizedMessage ?: "Upload network failure"
            for (op in operationsToUpload) {
                syncQueueDao.markFailed(op.operationId, SyncQueueStatus.PENDING, errorMsg)
            }
            Result.failure(e)
        }
    }

    override suspend fun processIncrementalDownload(organizationId: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val metadata = syncQueueDao.getMetadata(organizationId)
            val currentCursor = metadata?.lastDownloadCursor

            val response = syncApiService.downloadChanges(
                organizationId = organizationId,
                since = currentCursor,
                limit = 100
            )

            if (response.isSuccessful && response.body() != null) {
                val envelope = response.body()!!
                val body = envelope.data ?: throw Exception("Download response data was empty")

                // Apply downloaded changes in a single Room transaction
                val categoryEntities = body.categories.map {
                    CategoryEntity(
                        id = it.id,
                        organizationId = it.organizationId,
                        name = it.name,
                        slug = it.slug,
                        description = it.description,
                        parentId = it.parentId,
                        status = it.status,
                        createdAt = it.createdAt,
                        updatedAt = it.updatedAt,
                        syncedAt = System.currentTimeMillis()
                    )
                }

                val productEntities = body.products.map {
                    ProductEntity(
                        id = it.id,
                        organizationId = it.organizationId,
                        categoryId = it.categoryId,
                        categoryName = it.category?.name,
                        name = it.name,
                        sku = it.sku,
                        barcode = it.barcode,
                        brand = it.brand,
                        unit = it.unit,
                        purchasePrice = it.purchasePrice,
                        sellingPrice = it.sellingPrice,
                        taxRate = it.taxRate,
                        minStock = it.minStock,
                        status = it.status,
                        createdAt = it.createdAt,
                        updatedAt = it.updatedAt,
                        syncedAt = System.currentTimeMillis()
                    )
                }

                val customerEntities = body.customers.map {
                    CustomerEntity(
                        id = it.id,
                        organizationId = it.organizationId,
                        branchId = it.branchId,
                        customerCode = it.customerCode,
                        name = it.name,
                        avatar = it.avatar,
                        phone = it.phone,
                        alternatePhone = it.alternatePhone,
                        email = it.email,
                        address = it.address,
                        openingBalance = it.openingBalance,
                        creditLimit = it.creditLimit,
                        notes = it.notes,
                        status = it.status,
                        createdAt = it.createdAt,
                        updatedAt = it.updatedAt,
                        syncedAt = System.currentTimeMillis()
                    )
                }

                // Upsert master data
                if (categoryEntities.isNotEmpty()) {
                    categoryDao.upsertCategories(categoryEntities)
                }
                if (productEntities.isNotEmpty()) {
                    productDao.upsertProducts(productEntities)
                }
                if (customerEntities.isNotEmpty()) {
                    customerDao.upsertCustomers(customerEntities)
                }

                productDao.cleanupDuplicateClientProducts(organizationId)
                categoryDao.cleanupDuplicateClientCategories(organizationId)
                customerDao.cleanupDuplicateClientCustomers(organizationId)

                // Update cursor only after successful transaction
                val now = System.currentTimeMillis()
                syncQueueDao.saveMetadata(
                    SyncMetadataEntity(
                        organizationId = organizationId,
                        lastDownloadCursor = body.nextCursor,
                        lastSyncTimestamp = now,
                        lastSyncError = null
                    )
                )

                Result.success(body.nextCursor)
            } else {
                val errorMsg = "Incremental download failed with code ${response.code()}"
                syncQueueDao.saveMetadata(
                    SyncMetadataEntity(
                        organizationId = organizationId,
                        lastDownloadCursor = currentCursor,
                        lastSyncTimestamp = System.currentTimeMillis(),
                        lastSyncError = errorMsg
                    )
                )
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun SyncQueueEntity.toDomain() = SyncQueueItem(
        operationId = operationId,
        organizationId = organizationId,
        entityType = entityType,
        action = action,
        clientId = clientId,
        serverId = serverId,
        idempotencyKey = idempotencyKey,
        payloadJson = payloadJson,
        status = status,
        retryCount = retryCount,
        lastError = lastError,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun SyncQueueEntityType.toDto() = when (this) {
        SyncQueueEntityType.CUSTOMER -> SyncEntityTypeDto.CUSTOMER
        SyncQueueEntityType.CATEGORY -> SyncEntityTypeDto.CATEGORY
        SyncQueueEntityType.PRODUCT -> SyncEntityTypeDto.PRODUCT
        SyncQueueEntityType.SALE -> SyncEntityTypeDto.SALE
        SyncQueueEntityType.PAYMENT -> SyncEntityTypeDto.PAYMENT
        SyncQueueEntityType.INVENTORY_ADJUSTMENT -> SyncEntityTypeDto.INVENTORY_ADJUSTMENT
    }

    private fun SyncQueueAction.toDto() = when (this) {
        SyncQueueAction.CREATE -> SyncOperationActionDto.CREATE
        SyncQueueAction.UPDATE -> SyncOperationActionDto.UPDATE
        SyncQueueAction.DELETE -> SyncOperationActionDto.DELETE
    }
}
