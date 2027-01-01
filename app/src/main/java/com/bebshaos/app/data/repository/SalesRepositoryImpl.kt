package com.bebshaos.app.data.repository

import android.content.Context
import com.bebshaos.app.data.local.dao.SyncQueueDao
import com.bebshaos.app.data.local.entity.SyncQueueAction
import com.bebshaos.app.data.local.entity.SyncQueueEntity
import com.bebshaos.app.data.local.entity.SyncQueueEntityType
import com.bebshaos.app.data.local.entity.SyncQueueStatus
import com.bebshaos.app.data.remote.api.SalesApiService
import com.bebshaos.app.data.remote.dto.CreateSaleItemRequestDto
import com.bebshaos.app.data.remote.dto.CreateSaleRequestDto
import com.bebshaos.app.data.remote.dto.SaleDto
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.PosCart
import com.bebshaos.app.domain.model.SaleMetal
import com.bebshaos.app.domain.model.SaleRecord
import com.bebshaos.app.domain.model.saleMetal
import com.bebshaos.app.domain.model.SaleRecordItem
import com.bebshaos.app.domain.repository.SalesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class SalesRepositoryImpl(
    private val salesApiService: SalesApiService,
    private val syncQueueDao: SyncQueueDao? = null,
    private val context: Context? = null,
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }
) : SalesRepository {

    private val cachedBranches = ConcurrentHashMap<String, List<Branch>>()
    private val localSaleRecords = ConcurrentHashMap<String, SaleRecord>()

    override suspend fun getBranches(organizationId: String): Result<List<Branch>> = withContext(Dispatchers.IO) {
        val prefs = context?.getSharedPreferences("bebshaos_branches", Context.MODE_PRIVATE)
        try {
            val response = salesApiService.getBranches(organizationId)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.data.map { dto ->
                    Branch(
                        id = dto.id,
                        organizationId = dto.organizationId,
                        name = dto.name,
                        code = dto.code,
                        isDefault = dto.isDefault
                    )
                }
                if (list.isNotEmpty()) {
                    cachedBranches[organizationId] = list
                    try {
                        prefs?.edit()?.putString("branches_$organizationId", json.encodeToString(list))?.apply()
                    } catch (_: Exception) {}
                }
                Result.success(list)
            } else {
                cachedBranches[organizationId]?.let { return@withContext Result.success(it) }
                getPersistedBranches(prefs, organizationId)?.let { return@withContext Result.success(it) }
                val fallback = listOf(
                    Branch(
                        id = "main_branch",
                        organizationId = organizationId,
                        name = "Main Branch",
                        code = "MAIN",
                        isDefault = true
                    )
                )
                Result.success(fallback)
            }
        } catch (e: Exception) {
            cachedBranches[organizationId]?.let { return@withContext Result.success(it) }
            getPersistedBranches(prefs, organizationId)?.let { return@withContext Result.success(it) }
            val fallback = listOf(
                Branch(
                    id = "main_branch",
                    organizationId = organizationId,
                    name = "Main Branch",
                    code = "MAIN",
                    isDefault = true
                )
            )
            Result.success(fallback)
        }
    }

    private fun getPersistedBranches(prefs: android.content.SharedPreferences?, organizationId: String): List<Branch>? {
        val raw = prefs?.getString("branches_$organizationId", null) ?: return null
        return try {
            val list = json.decodeFromString<List<Branch>>(raw)
            if (list.isNotEmpty()) {
                cachedBranches[organizationId] = list
                list
            } else null
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun createBranch(
        organizationId: String,
        name: String,
        code: String,
        address: String?,
        phone: String?,
        email: String?,
        isDefault: Boolean
    ): Result<Branch> = withContext(Dispatchers.IO) {
        try {
            val response = salesApiService.createBranch(
                organizationId = organizationId,
                request = com.bebshaos.app.data.remote.dto.CreateBranchRequestDto(
                    name = name,
                    code = code,
                    address = address,
                    phone = phone,
                    email = email,
                    isDefault = isDefault
                )
            )
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.data
                val branch = Branch(
                    id = dto.id,
                    organizationId = dto.organizationId,
                    name = dto.name,
                    code = dto.code,
                    isDefault = dto.isDefault
                )
                Result.success(branch)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to create branch (${response.code()})"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun submitSale(
        organizationId: String,
        branchId: String,
        cart: PosCart,
        idempotencyKey: String
    ): Result<SaleRecord> = withContext(Dispatchers.IO) {
        val itemsDto = cart.items.map { item ->
            CreateSaleItemRequestDto(
                productId = item.product.id,
                quantity = item.quantity.toDouble(),
                unitPrice = item.unitPrice.toDouble(),
                discountAmount = item.discount.toDouble(),
                taxAmount = item.lineTax.toDouble(),
                serials = item.filledSerials.ifEmpty { null }
            )
        }

        val request = CreateSaleRequestDto(
            branchId = branchId,
            customerId = cart.selectedCustomer?.id,
            items = itemsDto,
            discountAmount = cart.overallDiscount.toDouble(),
            taxAmount = cart.overallTax.toDouble(),
            paidAmount = cart.effectivePaidAmount.toDouble(),
            note = cart.note,
            idempotencyKey = idempotencyKey
        )

        try {
            val response = salesApiService.createSale(organizationId, request)
            if (response.isSuccessful && response.body() != null) {
                val saleRecord = mapDtoToRecord(response.body()!!.data)
                localSaleRecords[saleRecord.id] = saleRecord
                Result.success(saleRecord)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Sale creation failed (${response.code()})"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            val isNetworkFailure = e is java.io.IOException ||
                e is java.net.UnknownHostException ||
                e is java.net.SocketTimeoutException ||
                e is java.net.ConnectException

            if (isNetworkFailure && syncQueueDao != null) {
                val offlineSaleId = "sale_offline_${UUID.randomUUID()}"
                val offlineNumber = "OFFLINE-${(System.currentTimeMillis() % 1_000_000)}"
                val payloadJson = json.encodeToString(request)

                val syncEntity = SyncQueueEntity(
                    operationId = UUID.randomUUID().toString(),
                    organizationId = organizationId,
                    entityType = SyncQueueEntityType.SALE,
                    action = SyncQueueAction.CREATE,
                    clientId = offlineSaleId,
                    serverId = null,
                    idempotencyKey = idempotencyKey,
                    payloadJson = payloadJson,
                    status = SyncQueueStatus.PENDING,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                syncQueueDao.insertOperation(syncEntity)

                context?.let { ctx ->
                    try {
                        com.bebshaos.app.sync.SyncWorker.triggerImmediateSync(ctx)
                    } catch (_: Exception) {}
                }

                val offlineRecord = SaleRecord(
                    id = offlineSaleId,
                    organizationId = organizationId,
                    branchId = branchId,
                    branchName = cachedBranches[organizationId]?.find { it.id == branchId }?.name ?: "Main Branch",
                    customerId = cart.selectedCustomer?.id,
                    customerName = cart.selectedCustomer?.name,
                    customerPhone = cart.selectedCustomer?.phone,
                    saleNumber = offlineNumber,
                    invoiceNumber = offlineNumber,
                    status = "COMPLETED",
                    completedAt = java.time.Instant.now().toString(),
                    subtotal = cart.subtotal,
                    discountAmount = cart.overallDiscount,
                    taxAmount = cart.overallTax,
                    totalAmount = cart.grandTotal,
                    paidAmount = cart.effectivePaidAmount,
                    dueAmount = cart.dueAmount,
                    note = cart.note,
                    items = cart.items.map { item ->
                        SaleRecordItem(
                            productId = item.product.id,
                            productName = item.product.name,
                            sku = item.product.sku,
                            quantity = item.quantity.toDouble(),
                            unitPrice = item.unitPrice,
                            lineTotal = item.lineTotal,
                            unit = item.product.unit,
                            metal = item.product.saleMetal(),
                            serials = item.filledSerials,
                            warrantyMonths = item.product.warrantyMonths
                        )
                    }
                )
                localSaleRecords[offlineSaleId] = offlineRecord
                return@withContext Result.success(offlineRecord)
            }

            Result.failure(e)
        }
    }

    override suspend fun getSaleDetails(
        organizationId: String,
        saleId: String
    ): Result<SaleRecord> = withContext(Dispatchers.IO) {
        localSaleRecords[saleId]?.let { return@withContext Result.success(it) }

        if (syncQueueDao != null) {
            val syncOp = syncQueueDao.getOperationByClientId(saleId)
            if (syncOp != null && syncOp.entityType == SyncQueueEntityType.SALE) {
                try {
                    val req = json.decodeFromString<CreateSaleRequestDto>(syncOp.payloadJson)
                    val offlineNumber = "OFFLINE-${(syncOp.createdAt % 1_000_000)}"
                    val dueAmount = BigDecimal.valueOf(
                        req.items.sumOf { it.quantity * (it.unitPrice ?: 0.0) } - (req.discountAmount ?: 0.0) + (req.taxAmount ?: 0.0) - (req.paidAmount ?: 0.0)
                    ).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
                    val record = SaleRecord(
                        id = syncOp.clientId ?: syncOp.operationId,
                        organizationId = syncOp.organizationId,
                        branchId = req.branchId,
                        branchName = cachedBranches[syncOp.organizationId]?.find { it.id == req.branchId }?.name ?: "Offline Branch",
                        customerId = req.customerId,
                        customerName = null,
                        customerPhone = null,
                        saleNumber = offlineNumber,
                        invoiceNumber = offlineNumber,
                        status = if (syncOp.status == SyncQueueStatus.SYNCED) "COMPLETED" else "OFFLINE_PENDING",
                        completedAt = java.time.Instant.ofEpochMilli(syncOp.createdAt).toString(),
                        subtotal = BigDecimal.valueOf(req.items.sumOf { it.quantity * (it.unitPrice ?: 0.0) }).setScale(2, RoundingMode.HALF_UP),
                        discountAmount = BigDecimal.valueOf(req.discountAmount ?: 0.0).setScale(2, RoundingMode.HALF_UP),
                        taxAmount = BigDecimal.valueOf(req.taxAmount ?: 0.0).setScale(2, RoundingMode.HALF_UP),
                        totalAmount = BigDecimal.valueOf(
                            req.items.sumOf { it.quantity * (it.unitPrice ?: 0.0) } - (req.discountAmount ?: 0.0) + (req.taxAmount ?: 0.0)
                        ).setScale(2, RoundingMode.HALF_UP),
                        paidAmount = BigDecimal.valueOf(req.paidAmount ?: 0.0).setScale(2, RoundingMode.HALF_UP),
                        dueAmount = dueAmount,
                        note = req.note,
                        items = req.items.map { item ->
                            SaleRecordItem(
                                productId = item.productId,
                                productName = "Product",
                                sku = null,
                                quantity = item.quantity,
                                unitPrice = BigDecimal.valueOf(item.unitPrice ?: 0.0).setScale(2, RoundingMode.HALF_UP),
                                lineTotal = BigDecimal.valueOf(item.quantity * (item.unitPrice ?: 0.0)).setScale(2, RoundingMode.HALF_UP),
                                unit = "pcs",
                                serials = item.serials.orEmpty()
                            )
                        }
                    )
                    localSaleRecords[saleId] = record
                    return@withContext Result.success(record)
                } catch (_: Exception) {}
            }
        }

        try {
            val response = salesApiService.getSale(organizationId, saleId)
            if (response.isSuccessful && response.body() != null) {
                val record = mapDtoToRecord(response.body()!!.data)
                localSaleRecords[record.id] = record
                Result.success(record)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to fetch sale details (${response.code()})"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getSales(
        organizationId: String,
        page: Int,
        limit: Int,
        search: String?,
        branchId: String?,
        status: String?,
        customerId: String?
    ): Result<List<SaleRecord>> = withContext(Dispatchers.IO) {
        val offlineSales = localSaleRecords.values.filter { it.organizationId == organizationId }
        try {
            val response = salesApiService.getSales(
                organizationId = organizationId,
                page = page,
                limit = limit,
                search = search,
                branchId = branchId,
                status = status,
                customerId = customerId
            )
            if (response.isSuccessful && response.body() != null) {
                val records = response.body()!!.data.map { mapDtoToRecord(it) }
                val remoteIds = records.map { it.id }.toSet()
                val pendingOffline = offlineSales.filter { it.id !in remoteIds }
                Result.success(pendingOffline + records)
            } else {
                if (offlineSales.isNotEmpty()) {
                    Result.success(offlineSales.toList())
                } else {
                    val errorMsg = parseErrorMessage(response.errorBody()?.string())
                        ?: "Failed to load sales list (${response.code()})"
                    Result.failure(Exception(errorMsg))
                }
            }
        } catch (e: Exception) {
            if (offlineSales.isNotEmpty()) {
                Result.success(offlineSales.toList())
            } else {
                Result.failure(e)
            }
        }
    }

    private fun mapDtoToRecord(dto: SaleDto): SaleRecord {
        val total = BigDecimal.valueOf(dto.totalAmount).setScale(2, RoundingMode.HALF_UP)
        val paid = BigDecimal.valueOf(dto.paidAmount).setScale(2, RoundingMode.HALF_UP)
        val due = total.subtract(paid).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)

        return SaleRecord(
            id = dto.id,
            organizationId = dto.organizationId,
            branchId = dto.branchId,
            branchName = dto.branch?.name,
            customerId = dto.customerId,
            customerName = dto.customer?.name,
            customerPhone = dto.customer?.phone,
            saleNumber = dto.saleNumber,
            invoiceNumber = dto.invoiceNumber,
            status = dto.status,
            completedAt = dto.completedAt ?: dto.createdAt,
            subtotal = BigDecimal.valueOf(dto.subtotal).setScale(2, RoundingMode.HALF_UP),
            discountAmount = BigDecimal.valueOf(dto.discountAmount).setScale(2, RoundingMode.HALF_UP),
            taxAmount = BigDecimal.valueOf(dto.taxAmount).setScale(2, RoundingMode.HALF_UP),
            totalAmount = total,
            paidAmount = paid,
            dueAmount = due,
            note = dto.note,
            items = dto.items.map { item ->
                SaleRecordItem(
                    productId = item.productId,
                    productName = item.product?.name ?: "Item",
                    sku = item.product?.sku,
                    quantity = item.quantity,
                    unitPrice = BigDecimal.valueOf(item.unitPrice).setScale(2, RoundingMode.HALF_UP),
                    lineTotal = BigDecimal.valueOf(item.lineTotal).setScale(2, RoundingMode.HALF_UP),
                    unit = item.product?.unit ?: "pcs",
                    metal = item.metalDetails?.let { m ->
                        SaleMetal(
                            m.metalType, m.metalPurity, m.weightGrams.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                            m.ratePerBhori?.toBigDecimalOrNull(), m.makingCharge?.toBigDecimalOrNull(), m.stonePrice?.toBigDecimalOrNull()
                        )
                    },
                    serials = item.serials,
                    warrantyMonths = item.warrantyMonths
                )
            }
        )
    }

    private fun parseErrorMessage(errorBody: String?): String? {
        if (errorBody.isNullOrBlank()) return null
        return try {
            val json = Json { ignoreUnknownKeys = true }
            val element = json.parseToJsonElement(errorBody)
            val obj = element as? JsonObject
            obj?.get("message")?.let {
                if (it is JsonPrimitive) {
                    it.content
                } else if (it is JsonArray) {
                    it.joinToString(", ") { item -> (item as? JsonPrimitive)?.content ?: "" }
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
