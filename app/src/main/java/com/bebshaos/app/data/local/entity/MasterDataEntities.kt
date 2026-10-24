package com.bebshaos.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["organizationId"]),
        Index(value = ["organizationId", "slug"], unique = true),
        Index(value = ["organizationId", "name"])
    ]
)
data class CategoryEntity(
    @PrimaryKey
    val id: String,
    val organizationId: String,
    val name: String,
    val slug: String,
    val description: String?,
    val parentId: String?,
    val status: String,
    val createdAt: String?,
    val updatedAt: String?,
    val syncedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "products",
    indices = [
        Index(value = ["organizationId"]),
        Index(value = ["organizationId", "categoryId"]),
        Index(value = ["organizationId", "name"]),
        Index(value = ["organizationId", "sku"]),
        Index(value = ["organizationId", "barcode"])
    ]
)
data class ProductEntity(
    @PrimaryKey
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
    val status: String,
    val createdAt: String?,
    val updatedAt: String?,
    val syncedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "customers",
    indices = [
        Index(value = ["organizationId"]),
        Index(value = ["organizationId", "customerCode"], unique = true),
        Index(value = ["organizationId", "name"]),
        Index(value = ["organizationId", "phone"])
    ]
)
data class CustomerEntity(
    @PrimaryKey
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
    val status: String,
    val createdAt: String?,
    val updatedAt: String?,
    val syncedAt: Long = System.currentTimeMillis()
)
