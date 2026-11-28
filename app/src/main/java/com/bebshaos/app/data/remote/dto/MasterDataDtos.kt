package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PageMetaDto(
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
    val totalPages: Int = 0,
    val hasPreviousPage: Boolean = false,
    val hasNextPage: Boolean = false
)

@Serializable
data class PageDto<T>(
    val data: List<T> = emptyList(),
    val meta: PageMetaDto? = null
)

@Serializable
data class CategoryDto(
    val id: String = "",
    val organizationId: String = "",
    val name: String = "",
    val slug: String = "",
    val description: String? = null,
    val parentId: String? = null,
    val status: String = "ACTIVE",
    val createdAt: String? = null,
    val updatedAt: String? = null
)


@Serializable
data class ProductCategoryDto(
    val id: String,
    val name: String,
    val slug: String
)
@Serializable
data class ProductDto(
    val id: String = "",
    val organizationId: String = "",
    val categoryId: String? = null,
    val name: String = "",
    val sku: String? = null,
    val barcode: String? = null,
    val brand: String? = null,
    val unit: String = "pcs",
    val purchasePrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val taxRate: Double = 0.0,
    val minStock: Int = 0,
    val status: String = "ACTIVE",
    val category: ProductCategoryDto? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

@Serializable
data class ProductEnvelopeDto(
    val success: Boolean? = true,
    val data: ProductDto? = null
)

@Serializable
data class CategoryEnvelopeDto(
    val success: Boolean? = true,
    val data: CategoryDto? = null
)

@Serializable
data class ProductPageEnvelope(
    val success: Boolean? = true,
    val data: List<ProductDto> = emptyList(),
    val meta: PageMetaDto? = null
)

@Serializable
data class CategoryPageEnvelope(
    val success: Boolean? = true,
    val data: List<CategoryDto> = emptyList(),
    val meta: PageMetaDto? = null
)

@Serializable
data class CustomerDto(
    val id: String,
    val organizationId: String,
    val branchId: String? = null,
    val customerCode: String,
    val name: String,
    val avatar: String? = null,
    val phone: String? = null,
    val alternatePhone: String? = null,
    val email: String? = null,
    val address: String? = null,
    val openingBalance: Double = 0.0,
    val creditLimit: Double = 0.0,
    val notes: String? = null,
    val status: String = "ACTIVE",
    val createdAt: String? = null,
    val updatedAt: String? = null
)

@Serializable
data class CustomerPageEnvelope(
    val success: Boolean? = true,
    val data: List<CustomerDto> = emptyList(),
    val meta: PageMetaDto? = null
)

@Serializable
data class CustomerCreateResponseDto(
    val success: Boolean? = true,
    val data: CustomerDto
)

@Serializable
data class CreateCustomerRequestDto(
    val name: String,
    val phone: String? = null,
    val alternatePhone: String? = null,
    val email: String? = null,
    val address: String? = null,
    val notes: String? = null,
    val creditLimit: String? = null,
    val openingBalance: String? = null,
    val avatar: String? = null
)

@Serializable
data class UpdateCustomerRequestDto(
    val name: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val notes: String? = null
)

@Serializable
data class CreateProductRequestDto(
    val name: String,
    val categoryId: String? = null,
    val sku: String? = null,
    val barcode: String? = null,
    val brand: String? = null,
    val unit: String = "pcs",
    val purchasePrice: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val taxRate: Double = 0.0,
    val minStock: Int = 0,
    val status: String = "ACTIVE"
)

@Serializable
data class CreateCategoryRequestDto(
    val name: String,
    val description: String? = null,
    val parentId: String? = null
)

@Serializable
data class InventoryItemDto(
    val id: String = "",
    val productId: String = "",
    val branchId: String = "",
    val quantity: Double = 0.0,
    val minQuantity: Double? = null,
    val product: ProductDto? = null,
    val branch: MovementBranchDto? = null
)

@Serializable
data class MovementProductDto(
    val id: String = "",
    val name: String = "",
    val sku: String? = null
)

@Serializable
data class MovementBranchDto(
    val id: String = "",
    val name: String = "",
    val code: String? = null
)

@Serializable
data class MovementUserDto(
    val id: String = "",
    val name: String? = null,
    val email: String? = null
)

@Serializable
data class InventoryMovementDto(
    val id: String,
    val productId: String,
    val branchId: String,
    val quantity: Double,
    val movementType: String,
    val reason: String? = null,
    val referenceType: String? = null,
    val referenceId: String? = null,
    val createdAt: String? = null,
    val product: MovementProductDto? = null,
    val branch: MovementBranchDto? = null,
    val user: MovementUserDto? = null
)

@Serializable
data class StockAdjustRequestDto(
    val productId: String,
    val branchId: String,
    val newQuantity: Double,
    val note: String? = null,
    val idempotencyKey: String? = null
)

@Serializable
data class StockInRequestDto(
    val productId: String,
    val branchId: String,
    val quantity: Double,
    val note: String? = null,
    val idempotencyKey: String? = null
)

