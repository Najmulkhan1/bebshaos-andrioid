package com.bebshaos.app.data.local.entity

import androidx.room.ColumnInfo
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
    val syncedAt: Long = System.currentTimeMillis(),
    // Pharmacy fields (added in DB version 3)
    @ColumnInfo(defaultValue = "0")
    val trackBatch: Boolean = false,
    val genericName: String? = null,
    val strength: String? = null,
    val dosageForm: String? = null,
    @ColumnInfo(defaultValue = "0")
    val requiresPrescription: Boolean = false,
    val rack: String? = null,
    val shelfRow: String? = null,
    /** Packs as JSON: [{"name":"পাতা","factor":10,"barcode":null}] */
    val unitsJson: String? = null,
    // Gold/silver fields (added in DB version 4)
    val metalType: String? = null,
    val metalPurity: String? = null,
    val weightGrams: Double? = null,
    val makingChargeType: String? = null,
    val makingCharge: Double? = null,
    val stonePrice: Double? = null,
    // Cooked food sells without stock (added in DB version 5)
    @ColumnInfo(defaultValue = "1")
    val trackStock: Boolean = true,
    // IMEI/warranty and sizes/colors (added in DB version 6)
    @ColumnInfo(defaultValue = "0")
    val trackSerial: Boolean = false,
    val warrantyMonths: Int? = null,
    val size: String? = null,
    val color: String? = null,
    val variantGroup: String? = null,
    // Price for trade buyers (added in DB version 7)
    val wholesalePrice: Double? = null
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
