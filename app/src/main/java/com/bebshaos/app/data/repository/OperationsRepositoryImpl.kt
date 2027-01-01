package com.bebshaos.app.data.repository

import com.bebshaos.app.data.local.dao.CustomerDao
import com.bebshaos.app.data.local.dao.ProductDao
import com.bebshaos.app.data.remote.api.OperationsApiService
import com.bebshaos.app.data.remote.dto.AccountRecordDto
import com.bebshaos.app.data.remote.dto.AddMemberRequestDto
import com.bebshaos.app.data.remote.dto.BillingInvoiceDto
import com.bebshaos.app.data.remote.dto.CancelSubscriptionRequestDto
import com.bebshaos.app.data.remote.dto.CheckoutSessionDto
import com.bebshaos.app.data.remote.dto.CreateAccountRequestDto
import com.bebshaos.app.data.remote.dto.CreateExpenseCategoryRequestDto
import com.bebshaos.app.data.remote.dto.CreateJournalEntryRequestDto
import com.bebshaos.app.data.remote.dto.CreateSaleReturnRequestDto
import com.bebshaos.app.data.remote.dto.DataEnvelope
import com.bebshaos.app.data.remote.dto.ExpenseCategoryRecordDto
import com.bebshaos.app.data.remote.dto.InvoiceCheckoutRequestDto
import com.bebshaos.app.data.remote.dto.JournalEntryLineRequestDto
import com.bebshaos.app.data.remote.dto.ManualChangePlanRequestDto
import com.bebshaos.app.data.remote.dto.ManualInvoicePaymentRequestDto
import com.bebshaos.app.data.remote.dto.OrganizationRecordDto
import com.bebshaos.app.data.remote.dto.PlanRecordDto
import com.bebshaos.app.data.remote.dto.PurchaseDetailDto
import com.bebshaos.app.data.remote.dto.ReasonRequestDto
import com.bebshaos.app.data.remote.dto.SaleDetailDto
import com.bebshaos.app.data.remote.dto.SaleReturnItemRequestDto
import com.bebshaos.app.data.remote.dto.StockOutRequestDto
import com.bebshaos.app.data.remote.dto.StockTransferRequestDto
import com.bebshaos.app.data.remote.dto.SubscriptionCheckoutRequestDto
import com.bebshaos.app.data.remote.dto.SubscriptionRecordDto
import com.bebshaos.app.data.remote.dto.SupplierRecordDto
import com.bebshaos.app.data.remote.dto.TransferItemRequestDto
import com.bebshaos.app.data.remote.dto.UpdateAccountRequestDto
import com.bebshaos.app.data.remote.dto.UpdateBranchRequestDto
import com.bebshaos.app.data.remote.dto.UpdateExpenseCategoryRequestDto
import com.bebshaos.app.data.remote.dto.UpdateOrganizationRequestDto
import com.bebshaos.app.data.remote.dto.UpdateSupplierRequestDto
import com.bebshaos.app.domain.model.AccountBalance
import com.bebshaos.app.domain.model.AccountItem
import com.bebshaos.app.domain.model.AccountStatement
import com.bebshaos.app.domain.model.AccountStatementLine
import com.bebshaos.app.domain.model.BillingCycle
import com.bebshaos.app.domain.model.BillingInvoice
import com.bebshaos.app.domain.model.BillingPlan
import com.bebshaos.app.domain.model.CatalogItem
import com.bebshaos.app.domain.model.CheckoutSession
import com.bebshaos.app.domain.model.CurrentSubscription
import com.bebshaos.app.domain.model.ExpenseCategoryItem
import com.bebshaos.app.domain.model.ExpensesReport
import com.bebshaos.app.domain.model.InventoryReport
import com.bebshaos.app.domain.model.JournalLineInput
import com.bebshaos.app.domain.model.ManualPaymentProvider
import com.bebshaos.app.domain.model.OrganizationProfile
import com.bebshaos.app.domain.model.OutstandingReport
import com.bebshaos.app.domain.model.PartyLedgerLine
import com.bebshaos.app.domain.model.ProductProfitRow
import com.bebshaos.app.domain.model.ProductProfitabilityReport
import com.bebshaos.app.domain.model.ProfitLossReport
import com.bebshaos.app.domain.model.PurchaseDetail
import com.bebshaos.app.domain.model.PurchaseDetailLine
import com.bebshaos.app.domain.model.PurchasesReport
import com.bebshaos.app.domain.model.ReportLine
import com.bebshaos.app.domain.model.ReturnSettlement
import com.bebshaos.app.domain.model.RoleItem
import com.bebshaos.app.domain.model.SaleDetail
import com.bebshaos.app.domain.model.SaleDetailLine
import com.bebshaos.app.domain.model.SaleReturnResult
import com.bebshaos.app.domain.model.SupplierKhata
import com.bebshaos.app.domain.model.SupplierProfile
import com.bebshaos.app.domain.repository.OperationsRepository
import com.bebshaos.app.domain.repository.ReportRange
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import retrofit2.Response
import java.math.BigDecimal
import java.math.RoundingMode

internal fun Double.toMoney(): BigDecimal = BigDecimal.valueOf(this).setScale(2, RoundingMode.HALF_UP)

/** Reads the backend error body: `message` may be a string or a class-validator list. */
internal fun parseApiErrorMessage(errorBody: String?): String? {
    if (errorBody.isNullOrBlank()) return null
    return try {
        val root = Json.parseToJsonElement(errorBody) as? JsonObject ?: return null
        when (val message = root["message"]) {
            is JsonPrimitive -> message.content
            is JsonArray -> message.mapNotNull { (it as? JsonPrimitive)?.content }.joinToString("\n").ifBlank { null }
            else -> (root["error"] as? JsonPrimitive)?.content
        }
    } catch (_: Exception) {
        null
    }
}

class OperationsRepositoryImpl(
    private val api: OperationsApiService,
    private val productDao: ProductDao? = null,
    private val customerDao: CustomerDao? = null,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : OperationsRepository {

    private suspend fun <T, R> fetch(
        failureLabel: String,
        request: suspend () -> Response<DataEnvelope<T>>,
        transform: (T) -> R
    ): Result<R> = withContext(ioDispatcher) {
        try {
            val response = request()
            if (response.isSuccessful) {
                val data = response.body()?.data
                    ?: return@withContext Result.failure(Exception("$failureLabel: সার্ভার থেকে কোনো তথ্য আসেনি"))
                Result.success(transform(data))
            } else {
                val msg = parseApiErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(msg ?: "$failureLabel (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** For actions whose response body we do not need. */
    private suspend fun <T> perform(
        failureLabel: String,
        request: suspend () -> Response<DataEnvelope<T>>
    ): Result<Unit> = withContext(ioDispatcher) {
        try {
            val response = request()
            if (response.isSuccessful) {
                Result.success(Unit)
            } else {
                val msg = parseApiErrorMessage(response.errorBody()?.string())
                Result.failure(Exception(msg ?: "$failureLabel (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ─── Mapping ─────────────────────────────────────────────────────────────

    private fun SaleDetailDto.toDomain() = SaleDetail(
        id = id,
        saleNumber = saleNumber,
        status = status,
        customerId = customerId ?: customer?.id,
        customerName = customer?.name,
        branchName = branch?.name,
        totalAmount = totalAmount.toMoney(),
        paidAmount = paidAmount.toMoney(),
        createdAt = createdAt,
        lines = items.map { item ->
            SaleDetailLine(
                saleItemId = item.id,
                productId = item.productId,
                productName = item.product?.name ?: "পণ্য",
                quantity = item.quantity,
                returnedQuantity = item.returnedQuantity,
                unitPrice = item.unitPrice.toMoney(),
                lineTotal = item.lineTotal.toMoney(),
                serials = item.serials
            )
        }
    )

    private fun PurchaseDetailDto.toDomain() = PurchaseDetail(
        id = id,
        purchaseNumber = purchaseNumber,
        status = status,
        supplierName = supplier?.name,
        branchName = branch?.name,
        subtotal = subtotal.toMoney(),
        discount = discount.toMoney(),
        tax = tax.toMoney(),
        freight = freight.toMoney(),
        total = total.toMoney(),
        paidAmount = paidAmount.toMoney(),
        note = note,
        createdAt = createdAt,
        lines = items.map {
            PurchaseDetailLine(
                productName = it.product?.name ?: "পণ্য",
                quantity = it.quantity,
                unitCost = it.unitCost.toMoney(),
                lineTotal = it.lineTotal.toMoney()
            )
        }
    )

    private fun ExpenseCategoryRecordDto.toDomain() =
        ExpenseCategoryItem(id = id, name = name, code = code, description = description, isActive = isActive)

    private fun SupplierRecordDto.toDomain() = SupplierProfile(
        id = id,
        name = name,
        supplierCode = supplierCode,
        phone = phone,
        email = email,
        contactPerson = contactPerson,
        address = address,
        notes = notes,
        openingBalance = openingBalance.toMoney(),
        status = status
    )

    private fun AccountRecordDto.toDomain() = AccountItem(
        id = id,
        code = code,
        name = name,
        type = type,
        category = category,
        isActive = isActive,
        isSystem = isSystem
    )

    private fun PlanRecordDto.toDomain() = BillingPlan(
        code = code,
        name = name,
        description = description,
        priceMonthly = priceMonthly.toMoney(),
        priceSixMonths = priceSixMonths.toMoney(),
        priceYearly = priceYearly.toMoney(),
        currency = currency,
        maxBranches = maxBranches,
        maxStaff = maxStaff,
        maxProducts = maxProducts
    )

    private fun SubscriptionRecordDto.toDomain() = CurrentSubscription(
        planCode = planCode ?: plan?.code,
        planName = plan?.name,
        status = status,
        billingCycle = billingCycle,
        currentPeriodEnd = currentPeriodEnd,
        cancelAtPeriodEnd = cancelAtPeriodEnd,
        trialEnd = trialEnd
    )

    private fun BillingInvoiceDto.toDomain() = BillingInvoice(
        id = id,
        invoiceNumber = invoiceNumber,
        planName = planName ?: planCode,
        billingCycle = billingCycle,
        amount = amount.toMoney(),
        currency = currency,
        status = status,
        paidAt = paidAt,
        dueDate = dueDate,
        provider = provider,
        transactionId = transactionId,
        createdAt = createdAt
    )

    private fun CheckoutSessionDto.toDomain(): CheckoutSession {
        require(checkoutUrl.startsWith("https://")) { "পেমেন্ট লিংক পাওয়া যায়নি" }
        return CheckoutSession(checkoutUrl = checkoutUrl, invoiceNumber = invoiceNumber, amount = amount.toMoney())
    }

    private fun OrganizationRecordDto.toDomain() = OrganizationProfile(id = id, name = name, slug = slug, status = status)

    // ─── Sales ───────────────────────────────────────────────────────────────

    override suspend fun getSaleDetail(organizationId: String, saleId: String) =
        fetch("বিক্রির তথ্য লোড হয়নি", { api.getSaleDetail(organizationId, saleId) }) { it.toDomain() }

    override suspend fun getCustomerSales(organizationId: String, customerId: String) =
        fetch("গ্রাহকের বিক্রি লোড হয়নি", { api.getSalesForCustomer(organizationId, customerId) }) { list ->
            list.map { it.toDomain() }
        }

    override suspend fun cancelSale(organizationId: String, saleId: String, reason: String?) =
        perform("বিক্রি বাতিল হয়নি") { api.cancelSale(organizationId, saleId, ReasonRequestDto(reason?.ifBlank { null })) }

    override suspend fun returnSaleItems(
        organizationId: String,
        saleId: String,
        quantities: Map<String, Double>,
        settlement: ReturnSettlement,
        reason: String?,
        idempotencyKey: String,
        serials: Map<String, List<String>>
    ): Result<SaleReturnResult> {
        val items = quantities.filterValues { it > 0 }.map { (id, qty) -> SaleReturnItemRequestDto(id, qty, serials[id]?.ifEmpty { null }) }
        if (items.isEmpty()) return Result.failure(IllegalArgumentException("ফেরতের জন্য অন্তত একটি পণ্যের পরিমাণ দিন"))
        val request = CreateSaleReturnRequestDto(
            items = items,
            settlement = settlement.apiValue,
            reason = reason?.ifBlank { null },
            idempotencyKey = idempotencyKey
        )
        return fetch("ফেরত নেওয়া যায়নি", { api.createSaleReturn(organizationId, saleId, request) }) {
            SaleReturnResult(id = it.id, returnNumber = it.returnNumber, totalAmount = it.totalAmount.toMoney())
        }
    }

    // ─── Purchases ───────────────────────────────────────────────────────────

    override suspend fun getPurchaseDetail(organizationId: String, purchaseId: String) =
        fetch("ক্রয়ের তথ্য লোড হয়নি", { api.getPurchaseDetail(organizationId, purchaseId) }) { it.toDomain() }

    override suspend fun getSupplierPurchases(organizationId: String, supplierId: String) =
        fetch("সাপ্লায়ারের ক্রয় লোড হয়নি", { api.getPurchasesForSupplier(organizationId, supplierId) }) { list ->
            list.map { it.toDomain() }
        }

    override suspend fun cancelPurchase(organizationId: String, purchaseId: String, reason: String?) =
        perform("ক্রয় বাতিল হয়নি") { api.cancelPurchase(organizationId, purchaseId, ReasonRequestDto(reason?.ifBlank { null })) }

    // ─── Expenses ────────────────────────────────────────────────────────────

    override suspend fun getExpenseCategories(organizationId: String) =
        fetch("খরচের ক্যাটাগরি লোড হয়নি", { api.getExpenseCategories(organizationId) }) { list -> list.map { it.toDomain() } }

    override suspend fun createExpenseCategory(
        organizationId: String,
        name: String,
        code: String,
        description: String?,
        expenseAccountId: String
    ): Result<ExpenseCategoryItem> {
        if (name.isBlank() || code.isBlank()) {
            return Result.failure(IllegalArgumentException("নাম ও কোড দুটোই লাগবে"))
        }
        val request = CreateExpenseCategoryRequestDto(
            name = name.trim(),
            code = code.trim().uppercase(),
            description = description?.ifBlank { null },
            expenseAccountId = expenseAccountId
        )
        return fetch("ক্যাটাগরি তৈরি হয়নি", { api.createExpenseCategory(organizationId, request) }) { it.toDomain() }
    }

    override suspend fun setExpenseCategoryActive(organizationId: String, categoryId: String, isActive: Boolean) =
        perform("ক্যাটাগরি আপডেট হয়নি") {
            api.updateExpenseCategory(organizationId, categoryId, UpdateExpenseCategoryRequestDto(isActive = isActive))
        }

    override suspend fun cancelExpense(organizationId: String, expenseId: String, reason: String?) =
        perform("খরচ বাতিল হয়নি") { api.cancelExpense(organizationId, expenseId, ReasonRequestDto(reason?.ifBlank { null })) }

    // ─── Suppliers ───────────────────────────────────────────────────────────

    override suspend fun getSuppliersByStatus(organizationId: String, status: String) =
        fetch("সাপ্লায়ার লোড হয়নি", { api.getSuppliersByStatus(organizationId, status) }) { list -> list.map { it.toDomain() } }

    override suspend fun getSupplier(organizationId: String, supplierId: String) =
        fetch("সাপ্লায়ারের তথ্য লোড হয়নি", { api.getSupplier(organizationId, supplierId) }) { it.toDomain() }

    override suspend fun updateSupplier(
        organizationId: String,
        supplierId: String,
        name: String,
        phone: String?,
        email: String?,
        contactPerson: String?,
        address: String?,
        notes: String?
    ): Result<SupplierProfile> {
        if (name.isBlank()) return Result.failure(IllegalArgumentException("সাপ্লায়ারের নাম লাগবে"))
        val request = UpdateSupplierRequestDto(
            name = name.trim(),
            phone = phone?.ifBlank { null },
            email = email?.ifBlank { null },
            contactPerson = contactPerson?.ifBlank { null },
            address = address?.ifBlank { null },
            notes = notes?.ifBlank { null }
        )
        return fetch("সাপ্লায়ার আপডেট হয়নি", { api.updateSupplier(organizationId, supplierId, request) }) { it.toDomain() }
    }

    override suspend fun archiveSupplier(organizationId: String, supplierId: String) =
        perform("সাপ্লায়ার আর্কাইভ হয়নি") { api.archiveSupplier(organizationId, supplierId) }

    override suspend fun restoreSupplier(organizationId: String, supplierId: String) =
        perform("সাপ্লায়ার ফেরত আনা যায়নি") { api.restoreSupplier(organizationId, supplierId) }

    override suspend fun getSupplierKhata(organizationId: String, supplierId: String) =
        fetch("সাপ্লায়ারের খাতা লোড হয়নি", { api.getSupplierKhata(organizationId, supplierId) }) { dto ->
            SupplierKhata(
                outstanding = dto.outstanding.toMoney(),
                lines = dto.transactions.map {
                    PartyLedgerLine(
                        id = it.id,
                        date = it.date,
                        entryNumber = it.entryNumber,
                        description = it.description,
                        debit = it.debit.toMoney(),
                        credit = it.credit.toMoney(),
                        runningBalance = it.runningBalance.toMoney()
                    )
                }
            )
        }

    // ─── Customers & products ────────────────────────────────────────────────

    override suspend fun archiveCustomer(organizationId: String, customerId: String): Result<Unit> {
        val result = perform("গ্রাহক আর্কাইভ হয়নি") { api.archiveCustomer(organizationId, customerId) }
        if (result.isSuccess) {
            withContext(ioDispatcher) {
                customerDao?.getCustomerById(customerId, organizationId)?.let { entity ->
                    customerDao.upsertCustomers(listOf(entity.copy(status = "ARCHIVED")))
                }
            }
        }
        return result
    }

    override suspend fun getProductsByStatus(status: String, search: String?) =
        fetch("পণ্য লোড হয়নি", { api.getProductsByStatus(status, search?.ifBlank { null }) }) { list ->
            list.map {
                CatalogItem(
                    id = it.id,
                    name = it.name,
                    sku = it.sku,
                    barcode = it.barcode,
                    sellingPrice = it.sellingPrice.toMoney(),
                    unit = it.unit,
                    status = it.status
                )
            }
        }

    override suspend fun archiveProduct(organizationId: String, productId: String) =
        setLocalProductStatusAfter(organizationId, productId, "DISCONTINUED") {
            perform("পণ্য আর্কাইভ হয়নি") { api.archiveProduct(productId) }
        }

    override suspend fun restoreProduct(organizationId: String, productId: String) =
        setLocalProductStatusAfter(organizationId, productId, "ACTIVE") {
            perform("পণ্য ফেরত আনা যায়নি") { api.restoreProduct(productId) }
        }

    /** Keeps the offline product cache (Room) in step with the server after archive/restore. */
    private suspend fun setLocalProductStatusAfter(
        organizationId: String,
        productId: String,
        status: String,
        action: suspend () -> Result<Unit>
    ): Result<Unit> {
        val result = action()
        if (result.isSuccess) {
            withContext(ioDispatcher) {
                productDao?.getProductById(productId, organizationId)?.let { entity ->
                    productDao.upsertProducts(listOf(entity.copy(status = status)))
                }
            }
        }
        return result
    }

    // ─── Inventory ───────────────────────────────────────────────────────────

    override suspend fun getBatches(
        filter: com.bebshaos.app.domain.model.BatchFilter,
        withinDays: Int,
        search: String?
    ): Result<Pair<List<com.bebshaos.app.domain.model.ProductBatch>, com.bebshaos.app.domain.model.BatchSummary?>> =
        withContext(ioDispatcher) {
            try {
                val response = api.getBatches(
                    status = filter.serverValue,
                    withinDays = withinDays,
                    search = search?.trim()?.ifBlank { null }
                )
                val body = response.body()
                if (!response.isSuccessful || body == null) {
                    val msg = parseApiErrorMessage(response.errorBody()?.string())
                    return@withContext Result.failure(Exception(msg ?: "ব্যাচের তালিকা আনা যায়নি (${response.code()})"))
                }
                val batches = body.data.map { dto ->
                    com.bebshaos.app.domain.model.ProductBatch(
                        id = dto.id,
                        productId = dto.productId,
                        productName = dto.product?.name ?: "পণ্য",
                        unit = dto.product?.unit,
                        branchName = dto.branch?.name,
                        batchNo = dto.batchNo,
                        expiryDate = dto.expiryDate.take(10),
                        quantity = dto.quantity ?: 0.0,
                        unitCost = dto.unitCost ?: 0.0,
                        daysToExpiry = dto.daysToExpiry,
                        isExpired = dto.isExpired
                    )
                }
                val summary = body.meta?.summary?.let {
                    com.bebshaos.app.domain.model.BatchSummary(
                        withinDays = it.withinDays,
                        expiredCount = it.expiredCount,
                        expiredValue = it.expiredValue ?: 0.0,
                        expiringCount = it.expiringCount,
                        expiringValue = it.expiringValue ?: 0.0
                    )
                }
                Result.success(batches to summary)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    override suspend fun writeOffBatch(batchId: String, quantity: Double, note: String?, idempotencyKey: String): Result<Unit> {
        if (quantity <= 0) return Result.failure(IllegalArgumentException("সঠিক পরিমাণ লিখুন"))
        return perform("ব্যাচ বাদ দেওয়া যায়নি") {
            api.writeOffBatch(
                batchId,
                com.bebshaos.app.data.remote.dto.BatchWriteOffRequestDto(quantity, note?.trim()?.ifBlank { null }, idempotencyKey)
            )
        }
    }

    override suspend fun stockOut(
        branchId: String,
        productId: String,
        quantity: Double,
        note: String?,
        idempotencyKey: String
    ): Result<Unit> {
        if (quantity <= 0) return Result.failure(IllegalArgumentException("সঠিক পরিমাণ লিখুন"))
        return perform("স্টক আউট হয়নি") {
            api.stockOut(StockOutRequestDto(branchId, productId, quantity, note?.ifBlank { null }, idempotencyKey))
        }
    }

    override suspend fun transferStock(
        fromBranchId: String,
        toBranchId: String,
        items: Map<String, Double>,
        note: String?,
        idempotencyKey: String
    ): Result<String> {
        if (fromBranchId == toBranchId) return Result.failure(IllegalArgumentException("একই শাখায় ট্রান্সফার করা যায় না"))
        val lines = items.filterValues { it > 0 }.map { (id, qty) -> TransferItemRequestDto(id, qty) }
        if (lines.isEmpty()) return Result.failure(IllegalArgumentException("অন্তত একটি পণ্যের পরিমাণ দিন"))
        val request = StockTransferRequestDto(fromBranchId, toBranchId, lines, note?.ifBlank { null }, idempotencyKey)
        return fetch("স্টক ট্রান্সফার হয়নি", { api.transferStock(request) }) { it.transferId }
    }

    // ─── Branches ────────────────────────────────────────────────────────────

    override suspend fun updateBranch(
        organizationId: String,
        branchId: String,
        name: String,
        code: String?,
        address: String?,
        phone: String?
    ): Result<Unit> {
        if (name.isBlank()) return Result.failure(IllegalArgumentException("শাখার নাম লাগবে"))
        val request = UpdateBranchRequestDto(
            name = name.trim(),
            code = code?.ifBlank { null },
            address = address?.ifBlank { null },
            phone = phone?.ifBlank { null }
        )
        return perform("শাখা আপডেট হয়নি") { api.updateBranch(organizationId, branchId, request) }
    }

    override suspend fun archiveBranch(organizationId: String, branchId: String) =
        perform("শাখা বন্ধ করা যায়নি") { api.archiveBranch(organizationId, branchId) }

    // ─── Ledger ──────────────────────────────────────────────────────────────

    override suspend fun listAccounts(organizationId: String) =
        fetch("হিসাবের তালিকা লোড হয়নি", { api.listAccounts(organizationId) }) { list ->
            list.map { it.toDomain() }.sortedBy { it.code }
        }

    override suspend fun createAccount(
        organizationId: String,
        code: String,
        name: String,
        type: String,
        category: String
    ): Result<AccountItem> {
        if (code.isBlank() || name.isBlank()) return Result.failure(IllegalArgumentException("কোড ও নাম দুটোই লাগবে"))
        val request = CreateAccountRequestDto(code = code.trim(), name = name.trim(), type = type, category = category)
        return fetch("হিসাব তৈরি হয়নি", { api.createAccount(organizationId, request) }) { it.toDomain() }
    }

    override suspend fun updateAccount(organizationId: String, accountId: String, name: String?, isActive: Boolean?) =
        fetch("হিসাব আপডেট হয়নি", {
            api.updateAccount(organizationId, accountId, UpdateAccountRequestDto(name?.trim()?.ifBlank { null }, isActive))
        }) { it.toDomain() }

    override suspend fun getAccountBalance(organizationId: String, accountId: String) =
        fetch("ব্যালান্স লোড হয়নি", { api.getAccountBalance(organizationId, accountId) }) {
            AccountBalance(it.totalDebit.toMoney(), it.totalCredit.toMoney(), it.balance.toMoney())
        }

    override suspend fun getAccountStatement(
        organizationId: String,
        accountId: String,
        dateFrom: String?,
        dateTo: String?,
        page: Int
    ) = fetch("হিসাবের লেনদেন লোড হয়নি", {
        api.getAccountLedger(organizationId, accountId, page = page, dateFrom = dateFrom, dateTo = dateTo)
    }) { dto ->
        AccountStatement(
            total = dto.total,
            lines = dto.transactions.map {
                AccountStatementLine(
                    id = it.id,
                    date = it.date,
                    entryNumber = it.entryNumber,
                    description = it.lineDescription ?: it.description,
                    sourceType = it.sourceType,
                    debit = it.debit.toMoney(),
                    credit = it.credit.toMoney(),
                    runningBalance = it.runningBalance.toMoney(),
                    status = it.status
                )
            }
        )
    }

    override suspend fun postJournalEntry(
        organizationId: String,
        branchId: String?,
        description: String,
        lines: List<JournalLineInput>,
        idempotencyKey: String
    ): Result<String> {
        val totalDebit = lines.fold(BigDecimal.ZERO) { acc, l -> acc + l.debit }
        val totalCredit = lines.fold(BigDecimal.ZERO) { acc, l -> acc + l.credit }
        if (lines.size < 2 || totalDebit.signum() <= 0 || totalDebit.compareTo(totalCredit) != 0) {
            return Result.failure(IllegalArgumentException("ডেবিট ও ক্রেডিট সমান হতে হবে"))
        }
        val request = CreateJournalEntryRequestDto(
            branchId = branchId,
            description = description,
            idempotencyKey = idempotencyKey,
            lines = lines.map {
                JournalEntryLineRequestDto(
                    accountId = it.accountId,
                    debit = it.debit.toDouble(),
                    credit = it.credit.toDouble(),
                    description = it.description
                )
            }
        )
        return fetch("এন্ট্রি সংরক্ষণ হয়নি", { api.createJournalEntry(organizationId, request) }) { it.entryNumber }
    }

    override suspend fun reverseJournalEntry(organizationId: String, entryId: String, reason: String): Result<Unit> {
        if (reason.isBlank()) return Result.failure(IllegalArgumentException("রিভার্স করার কারণ লিখুন"))
        return perform("এন্ট্রি রিভার্স হয়নি") { api.reverseJournalEntry(organizationId, entryId, ReasonRequestDto(reason.trim())) }
    }

    // ─── Reports ─────────────────────────────────────────────────────────────

    override suspend fun getProfitLoss(organizationId: String, range: ReportRange) =
        fetch("লাভ-ক্ষতি লোড হয়নি", { api.getProfitLoss(organizationId, range.startInstant, range.endInstant, range.branchId) }) { dto ->
            val revenues = dto.revenues ?: dto.revenue?.breakdown.orEmpty()
            val expenses = dto.expenses ?: dto.expense?.breakdown.orEmpty()
            ProfitLossReport(
                totalRevenue = (dto.totalRevenue ?: dto.revenue?.total ?: 0.0).toMoney(),
                totalExpense = (dto.totalExpense ?: dto.expense?.total ?: 0.0).toMoney(),
                cogs = dto.cogs.toMoney(),
                grossProfit = dto.grossProfit.toMoney(),
                grossMarginPercent = dto.grossMarginPercent.toMoney(),
                netProfit = dto.netProfit.toMoney(),
                revenues = revenues.map { ReportLine(it.name, it.amount.toMoney()) },
                expenses = expenses.map { ReportLine(it.name, it.amount.toMoney()) }
            )
        }

    override suspend fun getPurchasesReport(organizationId: String, range: ReportRange) =
        fetch("ক্রয় রিপোর্ট লোড হয়নি", { api.getPurchasesReport(organizationId, range.startInstant, range.endInstant, range.branchId) }) { dto ->
            PurchasesReport(
                totalPurchases = dto.summary.totalPurchases.toMoney(),
                totalPaid = dto.summary.totalPaid.toMoney(),
                totalDue = dto.summary.totalDue.toMoney(),
                count = dto.summary.count,
                bySupplier = dto.breakdown.map { ReportLine(it.supplierName.ifBlank { "সাপ্লায়ার ছাড়া" }, it.total.toMoney(), it.due.toMoney()) }
            )
        }

    override suspend fun getExpensesReport(organizationId: String, range: ReportRange) =
        fetch("খরচ রিপোর্ট লোড হয়নি", { api.getExpensesReport(organizationId, range.startInstant, range.endInstant, range.branchId) }) { dto ->
            ExpensesReport(
                totalExpenses = dto.summary.totalExpenses.toMoney(),
                count = dto.summary.count,
                byCategory = dto.breakdown.map { ReportLine(it.categoryName, it.amount.toMoney()) }
            )
        }

    override suspend fun getInventoryReport(organizationId: String, branchId: String?) =
        fetch("স্টক রিপোর্ট লোড হয়নি", { api.getInventoryReport(organizationId, branchId) }) { dto ->
            InventoryReport(
                totalQuantity = dto.current.totalQuantity.toMoney(),
                estimatedValue = dto.current.estimatedValue.toMoney(),
                movements = dto.movements.map { ReportLine(it.type, it.quantity.toMoney(), BigDecimal(it.count)) }
            )
        }

    override suspend fun getOutstandingReport(organizationId: String, branchId: String?) =
        fetch("বকেয়া রিপোর্ট লোড হয়নি", { api.getOutstandingReport(organizationId, branchId) }) {
            OutstandingReport(it.customerOutstanding.toMoney(), it.supplierOutstanding.toMoney())
        }

    override suspend fun getProductProfitability(organizationId: String, range: ReportRange) =
        fetch("পণ্যভিত্তিক লাভ লোড হয়নি", {
            api.getProductProfitability(organizationId, range.startInstant, range.endInstant, range.branchId)
        }) { dto ->
            ProductProfitabilityReport(
                totalUnitsSold = dto.summary.totalUnitsSold,
                netRevenue = dto.summary.netRevenue.toMoney(),
                grossProfit = dto.summary.grossProfit.toMoney(),
                netProfit = dto.summary.netProfit.toMoney(),
                profitableCount = dto.summary.profitableCount,
                lossCount = dto.summary.lossCount,
                products = dto.products.map {
                    ProductProfitRow(
                        productName = it.productName,
                        unitsSold = it.unitsSold,
                        netRevenue = it.netRevenue.toMoney(),
                        grossProfit = it.grossProfit.toMoney(),
                        grossMarginPct = it.grossMarginPct.toMoney(),
                        netProfit = it.netProfit.toMoney()
                    )
                }.sortedByDescending { it.grossProfit }
            )
        }

    // ─── Billing ─────────────────────────────────────────────────────────────

    override suspend fun getUsage(organizationId: String) =
        fetch("ব্যবহারের তথ্য লোড হয়নি", { api.getUsage(organizationId) }) { dto ->
            listOfNotNull(
                dto.branches?.let { com.bebshaos.app.domain.model.UsageMetric("শাখা", it.value, it.limit) },
                dto.staff?.let { com.bebshaos.app.domain.model.UsageMetric("কর্মী", it.value, it.limit) },
                dto.products?.let { com.bebshaos.app.domain.model.UsageMetric("পণ্য", it.value, it.limit) },
                dto.transactions?.let { com.bebshaos.app.domain.model.UsageMetric("এই মেয়াদে বিক্রি", it.value, it.limit) }
            )
        }

    override suspend fun getPlans() =
        fetch("প্ল্যান লোড হয়নি", { api.getPlans() }) { list ->
            list.filter { it.isActive && it.isPublic }.sortedBy { it.sortOrder }.map { it.toDomain() }
        }

    override suspend fun getCurrentSubscription(organizationId: String): Result<CurrentSubscription?> =
        fetch("সাবস্ক্রিপশন লোড হয়নি", { api.getSubscription(organizationId) }) { holder ->
            val record = holder.subscription ?: if (holder.status != null) {
                SubscriptionRecordDto(
                    id = holder.id.orEmpty(),
                    planCode = holder.planCode,
                    status = holder.status,
                    billingCycle = holder.billingCycle,
                    currentPeriodEnd = holder.currentPeriodEnd,
                    cancelAtPeriodEnd = holder.cancelAtPeriodEnd,
                    trialEnd = holder.trialEnd,
                    plan = holder.plan
                )
            } else null
            record?.toDomain()
        }

    override suspend fun getBillingInvoices(organizationId: String) =
        fetch("ইনভয়েস লোড হয়নি", { api.getBillingInvoices(organizationId) }) { list -> list.map { it.toDomain() } }

    override suspend fun startPlanCheckout(organizationId: String, planCode: String, cycle: BillingCycle) =
        fetch("PerPay পেমেন্ট শুরু হয়নি", {
            api.createSubscriptionCheckout(organizationId, SubscriptionCheckoutRequestDto(planCode, cycle.apiValue))
        }) { it.toDomain() }

    override suspend fun startInvoiceCheckout(organizationId: String, invoiceId: String) =
        fetch("PerPay পেমেন্ট শুরু হয়নি", {
            api.createInvoiceCheckout(organizationId, invoiceId, InvoiceCheckoutRequestDto())
        }) { it.toDomain() }

    override suspend fun submitManualPlanPayment(
        organizationId: String,
        planCode: String,
        cycle: BillingCycle,
        provider: ManualPaymentProvider,
        transactionId: String
    ): Result<Unit> {
        val txn = transactionId.trim()
        if (txn.length < 4) return Result.failure(IllegalArgumentException("সঠিক ট্রানজেকশন আইডি লিখুন"))
        return perform("পেমেন্ট তথ্য জমা হয়নি") {
            api.submitManualPlanPayment(organizationId, ManualChangePlanRequestDto(planCode, cycle.apiValue, provider.apiValue, txn))
        }
    }

    override suspend fun submitManualInvoicePayment(
        organizationId: String,
        invoiceId: String,
        provider: ManualPaymentProvider,
        transactionId: String
    ): Result<Unit> {
        val txn = transactionId.trim()
        if (txn.length < 4) return Result.failure(IllegalArgumentException("সঠিক ট্রানজেকশন আইডি লিখুন"))
        return perform("পেমেন্ট তথ্য জমা হয়নি") {
            api.submitManualInvoicePayment(organizationId, invoiceId, ManualInvoicePaymentRequestDto(provider.apiValue, txn))
        }
    }

    override suspend fun cancelSubscription(organizationId: String, reason: String?) =
        perform("সাবস্ক্রিপশন বাতিল হয়নি") {
            api.cancelSubscription(organizationId, CancelSubscriptionRequestDto(immediately = false, reason = reason?.ifBlank { null }))
        }

    override suspend fun reactivateSubscription(organizationId: String) =
        perform("সাবস্ক্রিপশন চালু হয়নি") { api.reactivateSubscription(organizationId) }

    // ─── Organization & team ─────────────────────────────────────────────────

    override suspend fun getOrganization(organizationId: String) =
        fetch("প্রতিষ্ঠানের তথ্য লোড হয়নি", { api.getOrganization(organizationId) }) { it.toDomain() }

    override suspend fun renameOrganization(organizationId: String, name: String): Result<OrganizationProfile> {
        val trimmed = name.trim()
        if (trimmed.isBlank() || trimmed.length > 100) {
            return Result.failure(IllegalArgumentException("প্রতিষ্ঠানের নাম ১ থেকে ১০০ অক্ষরের মধ্যে দিন"))
        }
        return fetch("প্রতিষ্ঠানের নাম বদলানো যায়নি", {
            api.updateOrganization(organizationId, UpdateOrganizationRequestDto(trimmed))
        }) { it.toDomain() }
    }

    override suspend fun getRoles(organizationId: String) =
        fetch("রোল লোড হয়নি", { api.getRoles(organizationId) }) { list ->
            list.map { RoleItem(it.id, it.name, it.description, it.isSystem) }
        }

    override suspend fun addMember(organizationId: String, email: String, name: String?, roleId: String): Result<Unit> {
        val trimmed = email.trim()
        if (!trimmed.contains('@') || trimmed.length < 5) return Result.failure(IllegalArgumentException("সঠিক ইমেইল লিখুন"))
        if (roleId.isBlank()) return Result.failure(IllegalArgumentException("একটি রোল বেছে নিন"))
        return perform("সদস্য যোগ হয়নি") {
            api.addMember(organizationId, AddMemberRequestDto(email = trimmed, name = name?.ifBlank { null }, roleId = roleId))
        }
    }
}
