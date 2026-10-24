package com.bebshaos.app.domain.model

data class Category(
    val id: String,
    val organizationId: String,
    val name: String,
    val slug: String,
    val description: String?,
    val parentId: String?,
    val status: String
)

data class Product(
    val id: String,
    val organizationId: String,
    val categoryId: String?,
    val categoryName: String?,
    val name: String,
    val sku: String?,
    val barcode: String?,
    val brand: String?,
    val unit: String,
    val purchasePrice: Double,
    val sellingPrice: Double,
    val taxRate: Double,
    val minStock: Int,
    val status: String
)

data class Customer(
    val id: String,
    val organizationId: String,
    val branchId: String?,
    val customerCode: String,
    val name: String,
    val avatar: String?,
    val phone: String?,
    val alternatePhone: String?,
    val email: String?,
    val address: String?,
    val openingBalance: Double,
    val creditLimit: Double,
    val notes: String?,
    val status: String
)

data class InventoryItem(
    val id: String,
    val productId: String,
    val productName: String,
    val sku: String?,
    val barcode: String? = null,
    val branchId: String,
    val branchName: String? = null,
    val quantity: Double,
    val unit: String,
    val minStock: Int = 5,
    val sellingPrice: Double = 0.0,
    val categoryName: String? = null
)

data class InventoryMovement(
    val id: String,
    val productId: String,
    val productName: String,
    val branchId: String,
    val branchName: String? = null,
    val quantity: Double,
    val movementType: String,
    val reason: String? = null,
    val referenceType: String? = null,
    val referenceId: String? = null,
    val userName: String? = null,
    val createdAt: String? = null
)
