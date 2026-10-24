package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
enum class SyncEntityTypeDto {
    CUSTOMER,
    CATEGORY,
    PRODUCT,
    SALE,
    PAYMENT,
    INVENTORY_ADJUSTMENT
}

@Serializable
enum class SyncOperationActionDto {
    CREATE,
    UPDATE,
    DELETE
}

@Serializable
enum class SyncOperationStatusDto {
    SUCCESS,
    CONFLICT,
    REJECTED,
    SKIPPED
}

@Serializable
data class SyncOperationDto(
    val operationId: String,
    val entityType: SyncEntityTypeDto,
    val action: SyncOperationActionDto,
    val clientId: String? = null,
    val serverId: String? = null,
    val clientTimestamp: String? = null,
    val data: JsonObject
)

@Serializable
data class SyncUploadRequestDto(
    val operations: List<SyncOperationDto>
)

@Serializable
data class SyncConflictDetailsDto(
    val reason: String? = null
)

@Serializable
data class SyncOperationResultDto(
    val operationId: String,
    val status: SyncOperationStatusDto,
    val entityType: SyncEntityTypeDto,
    val clientId: String? = null,
    val serverId: String? = null,
    val message: String? = null,
    val conflictDetails: SyncConflictDetailsDto? = null
)

@Serializable
data class SyncUploadResponseDto(
    val batchId: String = "",
    val processedCount: Int = 0,
    val successCount: Int = 0,
    val conflictCount: Int = 0,
    val rejectedCount: Int = 0,
    val results: List<SyncOperationResultDto> = emptyList()
)

@Serializable
data class SyncUploadEnvelopeDto(
    val success: Boolean? = true,
    val data: SyncUploadResponseDto? = null
)

@Serializable
data class SyncDownloadResponseDto(
    val serverTime: String = "",
    val nextCursor: String = "",
    val hasMore: Boolean = false,
    val customers: List<CustomerDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val products: List<ProductDto> = emptyList(),
    val sales: List<SaleDto> = emptyList()
)

@Serializable
data class SyncDownloadEnvelopeDto(
    val success: Boolean? = true,
    val data: SyncDownloadResponseDto? = null
)
