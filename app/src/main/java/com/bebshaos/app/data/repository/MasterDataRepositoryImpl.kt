package com.bebshaos.app.data.repository

import com.bebshaos.app.data.local.dao.CategoryDao
import com.bebshaos.app.data.local.dao.CustomerDao
import com.bebshaos.app.data.local.dao.ProductDao
import com.bebshaos.app.data.local.entity.CategoryEntity
import com.bebshaos.app.data.local.entity.CustomerEntity
import com.bebshaos.app.data.local.entity.ProductEntity
import com.bebshaos.app.data.remote.api.MasterDataApiService
import com.bebshaos.app.domain.model.Category
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.domain.model.ProductMetalChange
import com.bebshaos.app.domain.model.ProductPharmacyFields
import com.bebshaos.app.domain.model.ProductSerialFields
import com.bebshaos.app.domain.model.ProductWholesaleChange
import com.bebshaos.app.data.mapper.toMetal
import com.bebshaos.app.data.mapper.withMetal
import com.bebshaos.app.util.Jewellery
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import com.bebshaos.app.data.mapper.toDomain
import com.bebshaos.app.data.mapper.toEntity
import com.bebshaos.app.data.mapper.toPackJson
import com.bebshaos.app.data.mapper.toUnitDtos
import com.bebshaos.app.domain.repository.MasterDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

import com.bebshaos.app.data.local.dao.SyncQueueDao
import com.bebshaos.app.data.local.entity.SyncQueueAction
import com.bebshaos.app.data.local.entity.SyncQueueEntity
import com.bebshaos.app.data.local.entity.SyncQueueEntityType
import com.bebshaos.app.data.local.entity.SyncQueueStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

class MasterDataRepositoryImpl(
    private val masterDataApiService: MasterDataApiService,
    private val categoryDao: CategoryDao,
    private val productDao: ProductDao,
    private val customerDao: CustomerDao,
    private val syncQueueDao: SyncQueueDao? = null,
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true },
    /** Current gold/silver rates, used to price those products. */
    private val metalRates: (organizationId: String) -> Flow<List<MetalRate>> = { flowOf(emptyList()) }
) : MasterDataRepository {

    private val cachedInventory = java.util.concurrent.ConcurrentHashMap<String, List<com.bebshaos.app.domain.model.InventoryItem>>()

    override fun observeCategories(organizationId: String, searchQuery: String?): Flow<List<Category>> {
        val flow = if (searchQuery.isNullOrBlank()) {
            categoryDao.getCategoriesFlow(organizationId)
        } else {
            categoryDao.searchCategoriesFlow(organizationId, searchQuery.trim())
        }
        return flow.onStart {
            categoryDao.cleanupDuplicateClientCategories(organizationId)
        }.map { list ->
            val serverSlugs = list.filter { !it.id.startsWith("cat_client_") }.map { it.slug }.toSet()
            val serverNames = list.filter { !it.id.startsWith("cat_client_") }.map { it.name.trim().lowercase() }.toSet()
            val deduplicated = list.filter { entity ->
                if (entity.id.startsWith("cat_client_")) {
                    !(entity.slug in serverSlugs || entity.name.trim().lowercase() in serverNames)
                } else {
                    true
                }
            }
            deduplicated.map { entity ->
                Category(
                    id = entity.id,
                    organizationId = entity.organizationId,
                    name = entity.name,
                    slug = entity.slug,
                    description = entity.description,
                    parentId = entity.parentId,
                    status = entity.status
                )
            }
        }
    }

    override fun observeProducts(
        organizationId: String,
        searchQuery: String?,
        categoryId: String?
    ): Flow<List<Product>> {
        val flow = when {
            !searchQuery.isNullOrBlank() -> productDao.searchProductsFlow(organizationId, searchQuery.trim())
            !categoryId.isNullOrBlank() -> productDao.getProductsByCategoryFlow(organizationId, categoryId)
            else -> productDao.getProductsFlow(organizationId)
        }
        return flow.onStart {
            productDao.cleanupDuplicateClientProducts(organizationId)
        }.map { list ->
            val serverSkus = list.filter { !it.id.startsWith("prod_client_") && !it.sku.isNullOrBlank() }.mapNotNull { it.sku }.toSet()
            val serverBarcodes = list.filter { !it.id.startsWith("prod_client_") && !it.barcode.isNullOrBlank() }.mapNotNull { it.barcode }.toSet()
            val serverNames = list.filter { !it.id.startsWith("prod_client_") }.map { it.name.trim().lowercase() }.toSet()

            val deduplicated = list.filter { entity ->
                if (entity.id.startsWith("prod_client_")) {
                    val matchesSku = !entity.sku.isNullOrBlank() && entity.sku in serverSkus
                    val matchesBarcode = !entity.barcode.isNullOrBlank() && entity.barcode in serverBarcodes
                    val matchesName = entity.name.trim().lowercase() in serverNames
                    !(matchesSku || matchesBarcode || matchesName)
                } else {
                    true
                }
            }
            deduplicated.map { entity -> entity.toDomain() }
        }.combine(metalRates(organizationId)) { products, rates ->
            products.map { Jewellery.withPrice(it, rates) }
        }
    }

    override fun observeCustomers(organizationId: String, searchQuery: String?): Flow<List<Customer>> {
        val flow = if (searchQuery.isNullOrBlank()) {
            customerDao.getCustomersFlow(organizationId)
        } else {
            customerDao.searchCustomersFlow(organizationId, searchQuery.trim())
        }
        return flow.onStart {
            customerDao.cleanupDuplicateClientCustomers(organizationId)
        }.map { list ->
            val serverPhones = list.filter { !it.id.startsWith("cust_client_") && !it.phone.isNullOrBlank() }.mapNotNull { it.phone }.toSet()
            val serverNames = list.filter { !it.id.startsWith("cust_client_") }.map { it.name.trim().lowercase() }.toSet()
            val deduplicated = list.filter { entity ->
                if (entity.id.startsWith("cust_client_")) {
                    val matchesPhone = !entity.phone.isNullOrBlank() && entity.phone in serverPhones
                    val matchesName = entity.name.trim().lowercase() in serverNames
                    !(matchesPhone || matchesName)
                } else {
                    true
                }
            }
            deduplicated.map { entity ->
                Customer(
                    id = entity.id,
                    organizationId = entity.organizationId,
                    branchId = entity.branchId,
                    customerCode = entity.customerCode,
                    name = entity.name,
                    avatar = entity.avatar,
                    phone = entity.phone,
                    alternatePhone = entity.alternatePhone,
                    email = entity.email,
                    address = entity.address,
                    openingBalance = entity.openingBalance,
                    creditLimit = entity.creditLimit,
                    notes = entity.notes,
                    status = entity.status
                )
            }
        }
    }

    override suspend fun refreshCategories(organizationId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = masterDataApiService.getCategories(page = 1, limit = 100)
            if (response.isSuccessful && response.body() != null) {
                val dtos = response.body()!!.data
                // Upsert to Room. Do not replace valid cached data with an empty response
                if (dtos.isNotEmpty()) {
                    val entities = dtos.map { dto ->
                        CategoryEntity(
                            id = dto.id,
                            organizationId = organizationId, // Enforce current tenant ID
                            name = dto.name,
                            slug = dto.slug,
                            description = dto.description,
                            parentId = dto.parentId,
                            status = dto.status,
                            createdAt = dto.createdAt,
                            updatedAt = dto.updatedAt
                        )
                    }
                    categoryDao.upsertCategories(entities)
                }
                categoryDao.cleanupDuplicateClientCategories(organizationId)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to fetch categories: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Records edited on this device that the server hasn't received yet; a refresh must not undo them. */
    private suspend fun unsyncedIds(organizationId: String, type: SyncQueueEntityType): Set<String> {
        val queue = syncQueueDao ?: return emptySet()
        return listOf(SyncQueueStatus.PENDING, SyncQueueStatus.PROCESSING)
            .flatMap { queue.getOperationsByStatus(organizationId, it, limit = 500) }
            .filter { it.entityType == type }
            .mapNotNull { it.serverId }
            .toSet()
    }

    override suspend fun refreshProducts(organizationId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = masterDataApiService.getProducts(page = 1, limit = 100)
            if (response.isSuccessful && response.body() != null) {
                val unsynced = unsyncedIds(organizationId, SyncQueueEntityType.PRODUCT)
                val dtos = response.body()!!.data.filterNot { it.id in unsynced }
                if (dtos.isNotEmpty()) {
                    val localPacks = productDao.getProductsList(organizationId).associate { it.id to it.unitsJson }
                    val entities = dtos.map { dto -> dto.toEntity(organizationId, existingUnitsJson = localPacks[dto.id]) }
                    productDao.upsertProducts(entities)
                }
                productDao.cleanupDuplicateClientProducts(organizationId)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to fetch products: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun refreshCustomers(organizationId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = masterDataApiService.getCustomers(organizationId = organizationId, page = 1, limit = 100)
            if (response.isSuccessful && response.body() != null) {
                val unsynced = unsyncedIds(organizationId, SyncQueueEntityType.CUSTOMER)
                val dtos = response.body()!!.data.filterNot { it.id in unsynced }
                if (dtos.isNotEmpty()) {
                    val entities = dtos.map { dto ->
                        CustomerEntity(
                            id = dto.id,
                            organizationId = organizationId, // Enforce current tenant ID
                            branchId = dto.branchId,
                            customerCode = dto.customerCode,
                            name = dto.name,
                            avatar = dto.avatar,
                            phone = dto.phone,
                            alternatePhone = dto.alternatePhone,
                            email = dto.email,
                            address = dto.address,
                            openingBalance = dto.openingBalance,
                            creditLimit = dto.creditLimit,
                            notes = dto.notes,
                            status = dto.status,
                            createdAt = dto.createdAt,
                            updatedAt = dto.updatedAt
                        )
                    }
                    customerDao.upsertCustomers(entities)
                }
                customerDao.cleanupDuplicateClientCustomers(organizationId)
                Result.success(Unit)
            } else {
                Result.failure(Exception("Failed to fetch customers: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun refreshAll(organizationId: String): Result<Unit> = withContext(Dispatchers.IO) {
        val catResult = refreshCategories(organizationId)
        val prodResult = refreshProducts(organizationId)
        val custResult = refreshCustomers(organizationId)

        if (catResult.isFailure && prodResult.isFailure && custResult.isFailure) {
            Result.failure(catResult.exceptionOrNull() ?: Exception("Failed to sync master data"))
        } else {
            Result.success(Unit)
        }
    }
 

    /** Builds the request body. Pharmacy text fields go as "" when empty so the server clears them. */
    private fun productRequest(
        name: String,
        categoryId: String?,
        sku: String?,
        barcode: String?,
        brand: String?,
        unit: String,
        purchasePrice: Double,
        sellingPrice: Double,
        taxRate: Double,
        minStock: Int,
        status: String,
        pharmacy: ProductPharmacyFields,
        sendUnits: Boolean,
        metalChange: ProductMetalChange?,
        trackStock: Boolean?,
        serial: ProductSerialFields?,
        wholesale: ProductWholesaleChange?
    ) = com.bebshaos.app.data.remote.dto.CreateProductRequestDto(
        name = name,
        categoryId = categoryId,
        sku = sku,
        barcode = barcode,
        brand = brand,
        unit = unit,
        purchasePrice = purchasePrice,
        sellingPrice = sellingPrice,
        taxRate = taxRate,
        minStock = minStock,
        status = status,
        trackBatch = pharmacy.trackBatch,
        genericName = pharmacy.genericName?.trim().orEmpty(),
        strength = pharmacy.strength?.trim().orEmpty(),
        dosageForm = pharmacy.dosageForm?.trim().orEmpty(),
        requiresPrescription = pharmacy.requiresPrescription,
        rack = pharmacy.rack?.trim().orEmpty(),
        shelfRow = pharmacy.shelfRow?.trim().orEmpty(),
        units = if (sendUnits) pharmacy.units.toUnitDtos() else null,
        metalType = metalChange?.let { change -> change.metal?.let { JsonPrimitive(it.type) } ?: JsonNull },
        metalPurity = metalChange?.metal?.purity,
        weightGrams = metalChange?.metal?.weightGrams,
        makingChargeType = metalChange?.metal?.makingChargeType,
        makingCharge = metalChange?.metal?.makingCharge,
        stonePrice = metalChange?.metal?.stonePrice,
        trackStock = trackStock,
        trackSerial = serial?.trackSerial,
        warrantyMonths = serial?.let { s -> s.warrantyMonths?.let { JsonPrimitive(it) } ?: JsonNull },
        wholesalePrice = wholesale?.let { w -> w.price?.let { JsonPrimitive(it) } ?: JsonNull }
    )

    private fun localProductEntity(
        id: String,
        organizationId: String,
        categoryId: String?,
        categoryName: String?,
        name: String,
        sku: String?,
        barcode: String?,
        brand: String?,
        unit: String,
        purchasePrice: Double,
        sellingPrice: Double,
        taxRate: Double,
        minStock: Int,
        status: String,
        pharmacy: ProductPharmacyFields,
        createdAt: String?,
        updatedAt: String?
    ) = ProductEntity(
        id = id,
        organizationId = organizationId,
        categoryId = categoryId,
        categoryName = categoryName,
        name = name,
        sku = sku,
        barcode = barcode,
        brand = brand,
        unit = unit,
        purchasePrice = purchasePrice,
        sellingPrice = sellingPrice,
        taxRate = taxRate,
        minStock = minStock,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt,
        trackBatch = pharmacy.trackBatch,
        genericName = pharmacy.genericName?.trim()?.ifBlank { null },
        strength = pharmacy.strength?.trim()?.ifBlank { null },
        dosageForm = pharmacy.dosageForm?.trim()?.ifBlank { null },
        requiresPrescription = pharmacy.requiresPrescription,
        rack = pharmacy.rack?.trim()?.ifBlank { null },
        shelfRow = pharmacy.shelfRow?.trim()?.ifBlank { null },
        unitsJson = pharmacy.units.toPackJson()
    )

    override suspend fun createProduct(
        organizationId: String,
        name: String,
        categoryId: String?,
        sku: String?,
        barcode: String?,
        brand: String?,
        unit: String,
        purchasePrice: Double,
        sellingPrice: Double,
        taxRate: Double,
        minStock: Int,
        status: String,
        pharmacy: ProductPharmacyFields?,
        metalChange: ProductMetalChange?,
        trackStock: Boolean?,
        serial: ProductSerialFields?,
        wholesale: ProductWholesaleChange?
    ): Result<Product> = withContext(Dispatchers.IO) {
        val clientId = "prod_client_" + UUID.randomUUID().toString()
        val idempotencyKey = UUID.randomUUID().toString()
        val fields = pharmacy ?: ProductPharmacyFields()
        val requestDto = productRequest(
            name, categoryId, sku, barcode, brand, unit, purchasePrice, sellingPrice, taxRate, minStock, status,
            fields, sendUnits = fields.units.isNotEmpty(), metalChange = metalChange?.takeIf { it.metal != null }, trackStock = trackStock, serial = serial,
            wholesale = wholesale?.takeIf { it.price != null }
        )

        // 1. Immediately save to local Room database so UI updates immediately
        val nowIso = java.time.Instant.now().toString()
        val localEntity = localProductEntity(
            clientId, organizationId, categoryId, null, name, sku, barcode, brand, unit,
            purchasePrice, sellingPrice, taxRate, minStock, status, fields, nowIso, nowIso
        ).withMetal(metalChange?.metal).copy(
            trackStock = trackStock ?: true, trackSerial = serial?.trackSerial ?: false, warrantyMonths = serial?.warrantyMonths,
            wholesalePrice = wholesale?.price
        )
        productDao.upsertProducts(listOf(localEntity))
        val localProduct = localEntity.toDomain()

        // 2. Enqueue into sync_queue
        val operationId = UUID.randomUUID().toString()
        try {
            val payloadJson = json.encodeToString(requestDto)
            syncQueueDao?.insertOperation(
                SyncQueueEntity(
                    operationId = operationId,
                    organizationId = organizationId,
                    entityType = SyncQueueEntityType.PRODUCT,
                    action = SyncQueueAction.CREATE,
                    clientId = clientId,
                    serverId = null,
                    idempotencyKey = idempotencyKey,
                    payloadJson = payloadJson,
                    status = SyncQueueStatus.PENDING,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            android.util.Log.e("MasterDataRepo", "Failed to enqueue product sync operation", e)
        }

        // 3. Attempt immediate remote sync if network is available
        try {
            val response = masterDataApiService.createProduct(requestDto)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.data
                if (dto != null) {
                    val serverEntity = dto.toEntity(organizationId)
                    // Replace temporary local entity with server data
                    productDao.deleteProductById(clientId)
                    productDao.upsertProducts(listOf(serverEntity))
                    productDao.cleanupDuplicateClientProducts(organizationId)
                    syncQueueDao?.markSynced(operationId, dto.id)
                    return@withContext Result.success(serverEntity.toDomain())
                }
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string()
                android.util.Log.e("MasterDataRepo", "createProduct HTTP $code: $errorBody")
                // If it's a 4xx validation or business logic error, fail immediately so user can correct input
                if (code in 400..499) {
                    syncQueueDao?.markFailed(operationId, SyncQueueStatus.REJECTED, errorBody)
                    return@withContext Result.failure(Exception("Validation error ($code): ${errorBody ?: ""}"))
                }
            }
        } catch (e: Exception) {
            // Network failure (UnknownHostException, SocketTimeout, IOException, etc.)
            android.util.Log.w("MasterDataRepo", "createProduct network failed; saved offline: ${e.message}")
        }

        // Return successfully with local entity so user is not blocked offline
        Result.success(localProduct)
    }

    override suspend fun updateProduct(
        organizationId: String,
        productId: String,
        name: String,
        categoryId: String?,
        sku: String?,
        barcode: String?,
        brand: String?,
        unit: String,
        purchasePrice: Double,
        sellingPrice: Double,
        taxRate: Double,
        minStock: Int,
        status: String,
        pharmacy: ProductPharmacyFields?,
        metalChange: ProductMetalChange?,
        trackStock: Boolean?,
        serial: ProductSerialFields?,
        wholesale: ProductWholesaleChange?
    ): Result<Product> = withContext(Dispatchers.IO) {
        val existingEntity = productDao.getProductById(productId, organizationId)
        val idempotencyKey = UUID.randomUUID().toString()
        // No pharmacy fields given: keep what the product already has, and leave its packs alone.
        val fields = pharmacy ?: (existingEntity?.toDomain()?.let {
            ProductPharmacyFields(
                trackBatch = it.trackBatch,
                genericName = it.genericName,
                strength = it.strength,
                dosageForm = it.dosageForm,
                requiresPrescription = it.requiresPrescription,
                rack = it.rack,
                shelfRow = it.shelfRow,
                units = it.units
            )
        } ?: ProductPharmacyFields())
        val requestDto = productRequest(
            name, categoryId, sku, barcode, brand, unit, purchasePrice, sellingPrice, taxRate, minStock, status,
            fields, sendUnits = pharmacy != null, metalChange = metalChange, trackStock = trackStock, serial = serial, wholesale = wholesale
        )

        val nowIso = java.time.Instant.now().toString()
        val updatedEntity = localProductEntity(
            productId, organizationId, categoryId, existingEntity?.categoryName, name, sku, barcode, brand, unit,
            purchasePrice, sellingPrice, taxRate, minStock, status, fields,
            existingEntity?.createdAt ?: nowIso, nowIso
        ).withMetal(if (metalChange != null) metalChange.metal else existingEntity?.toMetal())
            .copy(
                trackStock = trackStock ?: existingEntity?.trackStock ?: true,
                trackSerial = serial?.trackSerial ?: existingEntity?.trackSerial ?: false,
                warrantyMonths = if (serial != null) serial.warrantyMonths else existingEntity?.warrantyMonths,
                size = existingEntity?.size,
                color = existingEntity?.color,
                variantGroup = existingEntity?.variantGroup,
                wholesalePrice = if (wholesale != null) wholesale.price else existingEntity?.wholesalePrice
            )
        productDao.upsertProducts(listOf(updatedEntity))
        val localProduct = updatedEntity.toDomain()

        val operationId = UUID.randomUUID().toString()
        try {
            val payloadJson = json.encodeToString(requestDto)
            syncQueueDao?.insertOperation(
                SyncQueueEntity(
                    operationId = operationId,
                    organizationId = organizationId,
                    entityType = SyncQueueEntityType.PRODUCT,
                    action = SyncQueueAction.UPDATE,
                    clientId = productId,
                    serverId = if (productId.startsWith("prod_client_")) null else productId,
                    idempotencyKey = idempotencyKey,
                    payloadJson = payloadJson,
                    status = SyncQueueStatus.PENDING,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            android.util.Log.e("MasterDataRepo", "Failed to enqueue product update sync operation", e)
        }

        if (!productId.startsWith("prod_client_")) {
            try {
                val response = masterDataApiService.updateProduct(productId, requestDto)
                if (response.isSuccessful && response.body() != null) {
                    val dto = response.body()!!.data
                    if (dto != null) {
                        val serverEntity = dto.toEntity(organizationId)
                        productDao.upsertProducts(listOf(serverEntity))
                        syncQueueDao?.markSynced(operationId, dto.id)
                        return@withContext Result.success(serverEntity.toDomain())
                    }
                } else {
                    val code = response.code()
                    val errorBody = response.errorBody()?.string()
                    android.util.Log.e("MasterDataRepo", "updateProduct HTTP $code: $errorBody")
                    if (code in 400..499) {
                        if (existingEntity != null) {
                            productDao.upsertProducts(listOf(existingEntity))
                        }
                        syncQueueDao?.markFailed(operationId, SyncQueueStatus.REJECTED, errorBody)
                        return@withContext Result.failure(Exception("Validation error ($code): ${errorBody ?: ""}"))
                    }
                }
            } catch (e: Exception) {
                android.util.Log.w("MasterDataRepo", "updateProduct network failed; saved offline: ${e.message}")
            }
        }

        Result.success(localProduct)
    }

    override suspend fun createCategory(
        organizationId: String,
        name: String,
        description: String?
    ): Result<com.bebshaos.app.domain.model.Category> = withContext(Dispatchers.IO) {
        val clientId = "cat_client_" + UUID.randomUUID().toString()
        val idempotencyKey = UUID.randomUUID().toString()
        val slug = name.lowercase().trim().replace(Regex("[^a-z0-9]+"), "-").trim('-')
        val requestDto = com.bebshaos.app.data.remote.dto.CreateCategoryRequestDto(
            name = name,
            description = description
        )

        // 1. Immediately save to local Room database
        val localEntity = com.bebshaos.app.data.local.entity.CategoryEntity(
            id = clientId,
            organizationId = organizationId,
            name = name,
            slug = slug.ifBlank { clientId },
            description = description,
            parentId = null,
            status = "ACTIVE",
            createdAt = java.time.Instant.now().toString(),
            updatedAt = java.time.Instant.now().toString()
        )
        categoryDao.upsertCategories(listOf(localEntity))

        val localCategory = com.bebshaos.app.domain.model.Category(
            id = clientId,
            organizationId = organizationId,
            name = name,
            slug = localEntity.slug,
            description = description,
            parentId = null,
            status = "ACTIVE"
        )

        // 2. Enqueue into sync_queue
        val operationId = UUID.randomUUID().toString()
        try {
            val payloadJson = json.encodeToString(requestDto)
            syncQueueDao?.insertOperation(
                SyncQueueEntity(
                    operationId = operationId,
                    organizationId = organizationId,
                    entityType = SyncQueueEntityType.CATEGORY,
                    action = SyncQueueAction.CREATE,
                    clientId = clientId,
                    serverId = null,
                    idempotencyKey = idempotencyKey,
                    payloadJson = payloadJson,
                    status = SyncQueueStatus.PENDING,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            android.util.Log.e("MasterDataRepo", "Failed to enqueue category sync operation", e)
        }

        // 3. Attempt immediate remote sync
        try {
            val response = masterDataApiService.createCategory(requestDto)
            if (response.isSuccessful && response.body() != null) {
                val envelope = response.body()!!
                val dto = envelope.data
                if (dto != null) {
                    val serverCategory = com.bebshaos.app.domain.model.Category(
                        id = dto.id,
                        organizationId = dto.organizationId.ifBlank { organizationId },
                        name = dto.name,
                        slug = dto.slug,
                        description = dto.description,
                        parentId = dto.parentId,
                        status = dto.status
                    )
                    categoryDao.deleteCategoryById(clientId)
                    categoryDao.upsertCategories(
                        listOf(
                            com.bebshaos.app.data.local.entity.CategoryEntity(
                                id = dto.id,
                                organizationId = organizationId,
                                name = dto.name,
                                slug = dto.slug,
                                description = dto.description,
                                parentId = dto.parentId,
                                status = dto.status,
                                createdAt = dto.createdAt,
                                updatedAt = dto.updatedAt
                            )
                        )
                    )
                    categoryDao.cleanupDuplicateClientCategories(organizationId)
                    syncQueueDao?.markSynced(operationId, dto.id)
                    return@withContext Result.success(serverCategory)
                }
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string()
                android.util.Log.e("MasterDataRepo", "createCategory HTTP $code: $errorBody")
                if (code in 400..499) {
                    syncQueueDao?.markFailed(operationId, SyncQueueStatus.REJECTED, errorBody)
                    return@withContext Result.failure(Exception("Validation error ($code): ${errorBody ?: ""}"))
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("MasterDataRepo", "createCategory network failed; saved offline: ${e.message}")
        }

        Result.success(localCategory)
    }

    override suspend fun createCustomer(
        organizationId: String,
        name: String,
        phone: String?,
        alternatePhone: String?,
        email: String?,
        notes: String?,
        creditLimit: Double,
        openingBalance: Double
    ): Result<com.bebshaos.app.domain.model.Customer> = withContext(Dispatchers.IO) {
        val clientId = "cust_client_" + UUID.randomUUID().toString()
        val idempotencyKey = UUID.randomUUID().toString()
        val requestDto = com.bebshaos.app.data.remote.dto.CreateCustomerRequestDto(
            name = name,
            phone = phone,
            alternatePhone = alternatePhone,
            email = email,
            notes = notes,
            creditLimit = if (creditLimit > 0) creditLimit.toString() else null,
            openingBalance = if (openingBalance > 0) openingBalance.toString() else null
        )

        // 1. Immediately save to local Room database
        val localEntity = com.bebshaos.app.data.local.entity.CustomerEntity(
            id = clientId,
            organizationId = organizationId,
            branchId = null,
            customerCode = "CUST-OFFLINE",
            name = name,
            avatar = null,
            phone = phone,
            alternatePhone = alternatePhone,
            email = email,
            address = null,
            openingBalance = openingBalance,
            creditLimit = creditLimit,
            notes = notes,
            status = "ACTIVE",
            createdAt = java.time.Instant.now().toString(),
            updatedAt = java.time.Instant.now().toString()
        )
        customerDao.upsertCustomers(listOf(localEntity))

        val localCustomer = com.bebshaos.app.domain.model.Customer(
            id = clientId,
            organizationId = organizationId,
            branchId = null,
            customerCode = "CUST-OFFLINE",
            name = name,
            avatar = null,
            phone = phone,
            alternatePhone = alternatePhone,
            email = email,
            address = null,
            openingBalance = openingBalance,
            creditLimit = creditLimit,
            notes = notes,
            status = "ACTIVE"
        )

        // 2. Enqueue into sync_queue
        val operationId = UUID.randomUUID().toString()
        try {
            val payloadJson = json.encodeToString(requestDto)
            syncQueueDao?.insertOperation(
                SyncQueueEntity(
                    operationId = operationId,
                    organizationId = organizationId,
                    entityType = SyncQueueEntityType.CUSTOMER,
                    action = SyncQueueAction.CREATE,
                    clientId = clientId,
                    serverId = null,
                    idempotencyKey = idempotencyKey,
                    payloadJson = payloadJson,
                    status = SyncQueueStatus.PENDING,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            android.util.Log.e("MasterDataRepo", "Failed to enqueue customer sync operation", e)
        }

        // 3. Attempt immediate remote sync
        try {
            val response = masterDataApiService.createCustomer(
                organizationId = organizationId,
                request = requestDto
            )
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.data
                val serverCustomer = com.bebshaos.app.domain.model.Customer(
                    id = dto.id,
                    organizationId = dto.organizationId,
                    branchId = dto.branchId,
                    customerCode = dto.customerCode,
                    name = dto.name,
                    avatar = dto.avatar,
                    phone = dto.phone,
                    alternatePhone = dto.alternatePhone,
                    email = dto.email,
                    address = dto.address,
                    openingBalance = dto.openingBalance,
                    creditLimit = dto.creditLimit,
                    notes = dto.notes,
                    status = dto.status
                )
                customerDao.deleteCustomerById(clientId)
                customerDao.upsertCustomers(
                    listOf(
                        com.bebshaos.app.data.local.entity.CustomerEntity(
                            id = dto.id,
                            organizationId = dto.organizationId,
                            branchId = dto.branchId,
                            customerCode = dto.customerCode,
                            name = dto.name,
                            avatar = dto.avatar,
                            phone = dto.phone,
                            alternatePhone = dto.alternatePhone,
                            email = dto.email,
                            address = dto.address,
                            openingBalance = dto.openingBalance,
                            creditLimit = dto.creditLimit,
                            notes = dto.notes,
                            status = dto.status,
                            createdAt = dto.createdAt,
                            updatedAt = dto.updatedAt
                        )
                    )
                )
                customerDao.cleanupDuplicateClientCustomers(organizationId)
                syncQueueDao?.markSynced(operationId, dto.id)
                return@withContext Result.success(serverCustomer)
            } else {
                val code = response.code()
                val errorBody = response.errorBody()?.string()
                android.util.Log.e("MasterDataRepo", "createCustomer HTTP $code: $errorBody")
                if (code in 400..499) {
                    syncQueueDao?.markFailed(operationId, SyncQueueStatus.REJECTED, errorBody)
                    return@withContext Result.failure(Exception("Validation error ($code): ${errorBody ?: ""}"))
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("MasterDataRepo", "createCustomer network failed; saved offline: ${e.message}")
        }

        Result.success(localCustomer)
    }

    override suspend fun getInventory(
        organizationId: String,
        search: String?,
        branchId: String?
    ): Result<List<com.bebshaos.app.domain.model.InventoryItem>> = withContext(Dispatchers.IO) {
        try {
            val response = masterDataApiService.getInventory(
                search = search,
                branchId = branchId
            )
            if (response.isSuccessful && response.body() != null) {
                // Pre-fetch local products to populate sellingPrice/unit if backend omit them
                val localProducts: Map<String, com.bebshaos.app.data.local.entity.ProductEntity> = try {
                    productDao.getProductsList(organizationId).associateBy { it.id }
                } catch (e: Exception) {
                    emptyMap()
                }

                val items = response.body()!!.data.map { dto ->
                    val matchedProduct = localProducts[dto.productId]
                    val price = if (dto.product?.sellingPrice != null && dto.product.sellingPrice > 0.0) {
                        dto.product.sellingPrice
                    } else {
                        matchedProduct?.sellingPrice ?: 0.0
                    }
                    val unit = dto.product?.unit ?: matchedProduct?.unit ?: "pcs"
                    val catName = dto.product?.category?.name ?: matchedProduct?.categoryName
                    val barcode = dto.product?.barcode ?: matchedProduct?.barcode

                    com.bebshaos.app.domain.model.InventoryItem(
                        id = dto.id,
                        productId = dto.productId,
                        productName = dto.product?.name ?: matchedProduct?.name ?: "Product",
                        sku = dto.product?.sku ?: matchedProduct?.sku,
                        barcode = barcode,
                        branchId = dto.branchId,
                        branchName = dto.branch?.name,
                        quantity = dto.quantity,
                        unit = unit,
                        minStock = dto.product?.minStock ?: dto.minQuantity?.toInt() ?: matchedProduct?.minStock ?: 5,
                        sellingPrice = price,
                        categoryName = catName
                    )
                }
                if (items.isNotEmpty()) {
                    cachedInventory[organizationId] = items
                }
                Result.success(items)
            } else {
                cachedInventory[organizationId]?.let { cached ->
                    val filtered = if (search.isNullOrBlank()) cached
                    else cached.filter { it.productName.contains(search, ignoreCase = true) || (it.sku?.contains(search, ignoreCase = true) == true) }
                    return@withContext Result.success(filtered)
                }
                val fallback = synthesizeInventoryFromLocal(organizationId, search, branchId)
                Result.success(fallback)
            }
        } catch (e: Exception) {
            cachedInventory[organizationId]?.let { cached ->
                val filtered = if (search.isNullOrBlank()) cached
                else cached.filter { it.productName.contains(search, ignoreCase = true) || (it.sku?.contains(search, ignoreCase = true) == true) }
                return@withContext Result.success(filtered)
            }
            val fallback = synthesizeInventoryFromLocal(organizationId, search, branchId)
            Result.success(fallback)
        }
    }

    private suspend fun synthesizeInventoryFromLocal(
        organizationId: String,
        search: String?,
        branchId: String?
    ): List<com.bebshaos.app.domain.model.InventoryItem> {
        val prods = try {
            val list = productDao.getProductsList(organizationId)
            if (search.isNullOrBlank()) list
            else list.filter {
                it.name.contains(search, ignoreCase = true) ||
                    (it.sku?.contains(search, ignoreCase = true) == true) ||
                    (it.barcode?.contains(search, ignoreCase = true) == true)
            }
        } catch (_: Exception) {
            emptyList()
        }

        return prods.map { p ->
            com.bebshaos.app.domain.model.InventoryItem(
                id = "inv_local_${p.id}",
                productId = p.id,
                productName = p.name,
                sku = p.sku ?: "SKU-${p.id.take(6).uppercase()}",
                barcode = p.barcode,
                branchId = branchId ?: "main_branch",
                branchName = "Main Branch",
                quantity = 10.0,
                unit = p.unit.ifBlank { "pcs" },
                minStock = p.minStock.coerceAtLeast(5),
                sellingPrice = p.sellingPrice,
                categoryName = p.categoryName
            )
        }
    }

    override suspend fun getInventoryMovements(
        organizationId: String,
        branchId: String?,
        productId: String?,
        movementType: String?
    ): Result<List<com.bebshaos.app.domain.model.InventoryMovement>> = withContext(Dispatchers.IO) {
        try {
            val response = masterDataApiService.getMovements(
                branchId = branchId,
                productId = productId,
                movementType = movementType
            )
            if (response.isSuccessful && response.body() != null) {
                val movements = response.body()!!.data.map { dto ->
                    com.bebshaos.app.domain.model.InventoryMovement(
                        id = dto.id,
                        productId = dto.productId,
                        productName = dto.product?.name ?: "Product",
                        branchId = dto.branchId,
                        branchName = dto.branch?.name,
                        quantity = dto.quantity,
                        movementType = dto.movementType,
                        reason = dto.reason,
                        referenceType = dto.referenceType,
                        referenceId = dto.referenceId,
                        userName = dto.user?.name ?: dto.user?.email,
                        createdAt = dto.createdAt
                    )
                }
                Result.success(movements)
            } else {
                Result.failure(Exception("Failed to load movements (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun adjustInventory(
        organizationId: String,
        productId: String,
        branchId: String,
        quantity: Double,
        reason: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = masterDataApiService.adjustInventory(
                com.bebshaos.app.data.remote.dto.StockAdjustRequestDto(
                    productId = productId,
                    branchId = branchId,
                    newQuantity = quantity,
                    note = reason
                )
            )
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val errorMsg = response.errorBody()?.string() ?: "Stock adjustment failed (${response.code()})"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun stockIn(
        organizationId: String,
        productId: String,
        branchId: String,
        quantity: Double,
        note: String?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = masterDataApiService.stockIn(
                com.bebshaos.app.data.remote.dto.StockInRequestDto(
                    productId = productId,
                    branchId = branchId,
                    quantity = quantity,
                    note = note
                )
            )
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val errorMsg = response.errorBody()?.string() ?: "Stock in failed (${response.code()})"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
