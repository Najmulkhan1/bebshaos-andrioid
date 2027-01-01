package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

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
    val wholesalePrice: Double? = null,
    val taxRate: Double = 0.0,
    val minStock: Int = 0,
    val status: String = "ACTIVE",
    val category: ProductCategoryDto? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val trackBatch: Boolean = false,
    val genericName: String? = null,
    val strength: String? = null,
    val dosageForm: String? = null,
    val requiresPrescription: Boolean = false,
    val rack: String? = null,
    val shelfRow: String? = null,
    /** null when the response leaves packs out (older servers): the device keeps the packs it has. */
    val units: List<ProductUnitDto>? = null,
    val metalType: String? = null,
    val metalPurity: String? = null,
    val weightGrams: Double? = null,
    val makingChargeType: String? = null,
    val makingCharge: Double? = null,
    val stonePrice: Double? = null,
    val trackStock: Boolean = true,
    val trackSerial: Boolean = false,
    val warrantyMonths: Int? = null,
    val size: String? = null,
    val color: String? = null,
    val variantGroup: String? = null
)

@Serializable
data class ProductUnitDto(
    val name: String = "",
    val factor: Int = 1,
    val barcode: String? = null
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

@OptIn(ExperimentalSerializationApi::class)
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
    val status: String = "ACTIVE",
    // Pharmacy. Text fields are sent as "" to clear (the server stores blank as null),
    // because a null may be left out of the request and would then keep the old value.
    val trackBatch: Boolean? = null,
    val genericName: String? = null,
    val strength: String? = null,
    val dosageForm: String? = null,
    val requiresPrescription: Boolean? = null,
    val rack: String? = null,
    val shelfRow: String? = null,
    /** null keeps the product's packs, a list replaces them, an empty list clears them. */
    val units: List<ProductUnitDto>? = null,
    // Gold/silver. Left out entirely unless set, also from the offline queue, so saving a product
    // never wipes details this device doesn't know about. JsonNull as metalType clears them all.
    @EncodeDefault(EncodeDefault.Mode.NEVER) val metalType: JsonElement? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val metalPurity: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val weightGrams: Double? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val makingChargeType: String? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val makingCharge: Double? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val stonePrice: Double? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val trackStock: Boolean? = null,
    @EncodeDefault(EncodeDefault.Mode.NEVER) val trackSerial: Boolean? = null,
    /** JsonNull removes the warranty. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val warrantyMonths: JsonElement? = null,
    /** JsonNull removes the separate price. Left out outside wholesale shops. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val wholesalePrice: JsonElement? = null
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

