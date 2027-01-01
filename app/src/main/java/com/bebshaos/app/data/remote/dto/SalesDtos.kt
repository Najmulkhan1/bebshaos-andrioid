package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

@Serializable
data class BranchDto(
    val id: String,
    val organizationId: String,
    val name: String,
    val code: String? = null,
    val address: String? = null,
    val phone: String? = null,
    val status: String = "ACTIVE",
    val isDefault: Boolean = false
)

@Serializable
data class BranchPageEnvelope(
    val success: Boolean? = true,
    val data: List<BranchDto> = emptyList(),
    val meta: PageMetaDto? = null
)

@Serializable
data class BranchEnvelopeDto(
    val success: Boolean? = true,
    val data: BranchDto
)

@Serializable
data class CreateBranchRequestDto(
    val name: String,
    val code: String,
    val email: String? = null,
    val address: String? = null,
    val phone: String? = null,
    val isDefault: Boolean = false
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class CreateSaleItemRequestDto(
    val productId: String,
    val quantity: Double,
    val unitPrice: Double? = null,
    val discountAmount: Double? = null,
    val taxAmount: Double? = null,
    /** Left out entirely for products without numbers, which older servers would refuse. */
    @EncodeDefault(EncodeDefault.Mode.NEVER) val serials: List<String>? = null
)

@Serializable
data class CreateSaleRequestDto(
    val branchId: String,
    val customerId: String? = null,
    val items: List<CreateSaleItemRequestDto>,
    val discountAmount: Double? = null,
    val taxAmount: Double? = null,
    val paidAmount: Double? = null,
    val note: String? = null,
    val idempotencyKey: String? = null
)

@Serializable
data class SaleItemProductDto(
    val id: String,
    val name: String,
    val sku: String? = null,
    val unit: String = "pcs"
)

@Serializable
data class SaleItemDto(
    val id: String? = null,
    val productId: String,
    val quantity: Double,
    val unitPrice: Double,
    val costPrice: Double? = null,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val lineTotal: Double,
    val product: SaleItemProductDto? = null,
    val metalDetails: SaleMetalDto? = null,
    val serials: List<String> = emptyList(),
    val warrantyMonths: Int? = null
)

/** Gold/silver details stored with the sale. Amounts are decimal strings, null if no rate was set. */
@Serializable
data class SaleMetalDto(
    val metalType: String = "",
    val metalPurity: String = "",
    val weightGrams: String = "0",
    val ratePerBhori: String? = null,
    val makingCharge: String? = null,
    val stonePrice: String? = null
)

@Serializable
data class SaleBranchDto(
    val id: String,
    val name: String,
    val code: String? = null
)

@Serializable
data class SaleCustomerDto(
    val id: String,
    val name: String,
    val phone: String? = null,
    val customerCode: String? = null
)

@Serializable
data class SaleDto(
    val id: String,
    val organizationId: String,
    val branchId: String,
    val customerId: String? = null,
    val saleNumber: String,
    val invoiceNumber: String? = null,
    val status: String,
    val completedAt: String? = null,
    val subtotal: Double,
    val discountAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val totalAmount: Double,
    val paidAmount: Double,
    val note: String? = null,
    val idempotencyKey: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val items: List<SaleItemDto> = emptyList(),
    val branch: SaleBranchDto? = null,
    val customer: SaleCustomerDto? = null
)

@Serializable
data class SalesPageEnvelope(
    val success: Boolean? = true,
    val data: List<SaleDto> = emptyList(),
    val meta: PageMetaDto? = null
)

@Serializable
data class SaleEnvelopeDto(
    val success: Boolean? = true,
    val data: SaleDto
)
