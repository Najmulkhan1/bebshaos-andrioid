package com.bebshaos.app.domain.repository

import com.bebshaos.app.domain.model.Category
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.model.InventoryItem
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.ProductMetalChange
import com.bebshaos.app.domain.model.ProductPharmacyFields
import com.bebshaos.app.domain.model.ProductSerialFields
import com.bebshaos.app.domain.model.ProductWholesaleChange
import kotlinx.coroutines.flow.Flow

interface MasterDataRepository {

    fun observeCategories(organizationId: String, searchQuery: String? = null): Flow<List<Category>>

    fun observeProducts(organizationId: String, searchQuery: String? = null, categoryId: String? = null): Flow<List<Product>>

    fun observeCustomers(organizationId: String, searchQuery: String? = null): Flow<List<Customer>>

    suspend fun refreshCategories(organizationId: String): Result<Unit>

    suspend fun refreshProducts(organizationId: String): Result<Unit>

    suspend fun refreshCustomers(organizationId: String): Result<Unit>

    suspend fun refreshAll(organizationId: String): Result<Unit>

    suspend fun createProduct(
        organizationId: String,
        name: String,
        categoryId: String? = null,
        sku: String? = null,
        barcode: String? = null,
        brand: String? = null,
        unit: String = "pcs",
        purchasePrice: Double = 0.0,
        sellingPrice: Double = 0.0,
        taxRate: Double = 0.0,
        minStock: Int = 0,
        status: String = "ACTIVE",
        /** Pharmacy fields; null keeps what the product already has (on update) or none (on create). */
        pharmacy: ProductPharmacyFields? = null,
        /** Gold/silver details; null keeps what the product already has. */
        metalChange: ProductMetalChange? = null,
        /** Whether stock is counted; null keeps what the product already has. */
        trackStock: Boolean? = null,
        /** IMEI/serial and warranty; null keeps what the product already has. */
        serial: ProductSerialFields? = null,
        /** Wholesale price; null keeps what the product already has. */
        wholesale: ProductWholesaleChange? = null
    ): Result<Product>

    suspend fun updateProduct(
        organizationId: String,
        productId: String,
        name: String,
        categoryId: String? = null,
        sku: String? = null,
        barcode: String? = null,
        brand: String? = null,
        unit: String = "pcs",
        purchasePrice: Double = 0.0,
        sellingPrice: Double = 0.0,
        taxRate: Double = 0.0,
        minStock: Int = 0,
        status: String = "ACTIVE",
        /** Pharmacy fields; null keeps what the product already has (on update) or none (on create). */
        pharmacy: ProductPharmacyFields? = null,
        /** Gold/silver details; null keeps what the product already has. */
        metalChange: ProductMetalChange? = null,
        /** Whether stock is counted; null keeps what the product already has. */
        trackStock: Boolean? = null,
        /** IMEI/serial and warranty; null keeps what the product already has. */
        serial: ProductSerialFields? = null,
        /** Wholesale price; null keeps what the product already has. */
        wholesale: ProductWholesaleChange? = null
    ): Result<Product>

    suspend fun createCategory(
        organizationId: String,
        name: String,
        description: String?
    ): Result<Category>

    suspend fun createCustomer(
        organizationId: String,
        name: String,
        phone: String? = null,
        alternatePhone: String? = null,
        email: String? = null,
        notes: String? = null,
        creditLimit: Double = 0.0,
        openingBalance: Double = 0.0
    ): Result<Customer>

    suspend fun getInventory(
        organizationId: String,
        search: String? = null,
        branchId: String? = null
    ): Result<List<InventoryItem>>

    suspend fun adjustInventory(
        organizationId: String,
        productId: String,
        branchId: String,
        quantity: Double,
        reason: String?
    ): Result<Unit>

    suspend fun stockIn(
        organizationId: String,
        productId: String,
        branchId: String,
        quantity: Double,
        note: String?
    ): Result<Unit>

    suspend fun getInventoryMovements(
        organizationId: String,
        branchId: String? = null,
        productId: String? = null,
        movementType: String? = null
    ): Result<List<com.bebshaos.app.domain.model.InventoryMovement>>
}
