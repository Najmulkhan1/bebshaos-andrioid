package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.Serializable

/** One batch (lot) of a batch-tracked product, from GET /inventory/batches. */
@Serializable
data class ProductBatchDto(
    val id: String = "",
    val productId: String = "",
    val branchId: String = "",
    val batchNo: String = "",
    val expiryDate: String = "",
    val manufactureDate: String? = null,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val quantity: Double? = 0.0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val unitCost: Double? = 0.0,
    val daysToExpiry: Int = 0,
    val isExpired: Boolean = false,
    val product: BatchProductDto? = null,
    val branch: MovementBranchDto? = null
)

@Serializable
data class BatchProductDto(
    val id: String = "",
    val name: String = "",
    val sku: String? = null,
    val barcode: String? = null,
    val unit: String? = null
)

@Serializable
data class BatchSummaryDto(
    val today: String? = null,
    val withinDays: Int = 90,
    val expiredCount: Int = 0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val expiredValue: Double? = 0.0,
    val expiringCount: Int = 0,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val expiringValue: Double? = 0.0
)

@Serializable
data class BatchPageMetaDto(
    val total: Int = 0,
    val page: Int = 1,
    val limit: Int = 20,
    val totalPages: Int = 0,
    val summary: BatchSummaryDto? = null
)

@Serializable
data class BatchPageEnvelope(
    val success: Boolean? = null,
    val data: List<ProductBatchDto> = emptyList(),
    val meta: BatchPageMetaDto? = null
)

@Serializable
data class BatchWriteOffRequestDto(
    val quantity: Double,
    val note: String? = null,
    val idempotencyKey: String? = null
)
