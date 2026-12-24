package com.bebshaos.app.data.repository

import com.bebshaos.app.data.remote.api.FinanceApiService
import com.bebshaos.app.data.remote.dto.CreateExpenseRequestDto
import com.bebshaos.app.data.remote.dto.decodeDataOrSelf
import com.bebshaos.app.data.remote.dto.CreatePaymentRequestDto
import com.bebshaos.app.data.remote.dto.CreatePurchaseItemRequestDto
import com.bebshaos.app.data.remote.dto.CreatePurchaseRequestDto
import com.bebshaos.app.data.remote.dto.CreateSupplierRequestDto
import com.bebshaos.app.data.remote.dto.PaymentAllocationRequestDto
import com.bebshaos.app.domain.model.CustomerKhata
import com.bebshaos.app.domain.model.DashboardSummary
import com.bebshaos.app.domain.model.ExpenseCategory
import com.bebshaos.app.domain.model.ExpenseRecord
import com.bebshaos.app.domain.model.KhataTransaction
import com.bebshaos.app.domain.model.LedgerAccount
import com.bebshaos.app.domain.model.PaymentRecord
import com.bebshaos.app.domain.model.PurchaseItemLine
import com.bebshaos.app.domain.model.PurchaseRecord
import com.bebshaos.app.domain.model.Supplier
import com.bebshaos.app.domain.model.TrialBalanceReport
import com.bebshaos.app.domain.model.TrialBalanceRow
import com.bebshaos.app.domain.repository.FinanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.math.BigDecimal
import java.math.RoundingMode

class FinanceRepositoryImpl(
    private val financeApiService: FinanceApiService
) : FinanceRepository {

    private fun parseErrorMessage(errorBody: String?): String? {
        if (errorBody.isNullOrBlank()) return null
        return try {
            val jsonElement = Json.parseToJsonElement(errorBody)
            if (jsonElement is JsonObject) {
                val messageElement = jsonElement["message"]
                if (messageElement is JsonPrimitive) {
                    messageElement.content
                } else if (jsonElement["error"] is JsonPrimitive) {
                    (jsonElement["error"] as JsonPrimitive).content
                } else null
            } else null
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun getCustomerKhata(
        organizationId: String,
        customerId: String,
        page: Int,
        limit: Int,
        dateFrom: String?,
        dateTo: String?
    ): Result<CustomerKhata> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getCustomerKhata(
                organizationId = organizationId,
                customerId = customerId,
                page = page,
                limit = limit,
                dateFrom = dateFrom,
                dateTo = dateTo
            )
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!
                val txs = dto.resolvedTransactions.map { tx ->
                    KhataTransaction(
                        id = tx.id,
                        date = tx.date,
                        entryNumber = tx.entryNumber,
                        description = tx.description,
                        sourceType = tx.sourceType,
                        sourceId = tx.sourceId,
                        account = tx.account,
                        debit = (tx.debit.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                        credit = (tx.credit.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                        runningBalance = (tx.runningBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
                    )
                }
                val cust = dto.resolvedCustomer
                val khata = CustomerKhata(
                    customerId = cust.id.ifBlank { customerId },
                    customerName = cust.name,
                    customerCode = cust.customerCode,
                    openingBalance = (dto.resolvedOpeningBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                    outstanding = (dto.resolvedOutstanding.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                    total = dto.resolvedTotal,
                    transactions = txs
                )
                Result.success(khata)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to load Customer Khata (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun collectCustomerPayment(
        organizationId: String,
        branchId: String,
        customerId: String,
        amount: BigDecimal,
        method: String,
        reference: String?,
        note: String?,
        saleId: String?,
        idempotencyKey: String,
        allocations: List<Pair<String, BigDecimal>>
    ): Result<PaymentRecord> = withContext(Dispatchers.IO) {
        try {
            val allocDtos = if (allocations.isNotEmpty()) {
                allocations.map { (sId, a) ->
                    PaymentAllocationRequestDto(
                        saleId = sId,
                        amount = a.setScale(4, RoundingMode.HALF_UP).toPlainString()
                    )
                }
            } else if (saleId != null) {
                listOf(
                    PaymentAllocationRequestDto(
                        saleId = saleId,
                        amount = amount.setScale(4, RoundingMode.HALF_UP).toPlainString()
                    )
                )
            } else {
                emptyList()
            }

            val request = CreatePaymentRequestDto(
                branchId = branchId,
                direction = "RECEIVED",
                customerId = customerId,
                supplierId = null,
                amount = amount.setScale(4, RoundingMode.HALF_UP).toPlainString(),
                method = method,
                reference = reference,
                note = note,
                allocations = allocDtos,
                idempotencyKey = idempotencyKey
            )

            val response = financeApiService.createPayment(organizationId, request)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!
                val record = PaymentRecord(
                    id = dto.resolvedId,
                    paymentNumber = dto.resolvedPaymentNumber,
                    direction = dto.resolvedDirection,
                    customerId = dto.resolvedCustomerId,
                    customerName = dto.resolvedCustomerName,
                    supplierId = dto.resolvedSupplierId,
                    supplierName = dto.resolvedSupplierName,
                    amount = BigDecimal.valueOf(dto.resolvedAmount).setScale(2, RoundingMode.HALF_UP),
                    method = dto.resolvedMethod,
                    status = dto.resolvedStatus,
                    reference = dto.resolvedReference,
                    note = dto.resolvedNote,
                    createdAt = dto.resolvedCreatedAt
                )
                Result.success(record)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Payment submission failed (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCustomerPayments(
        organizationId: String,
        customerId: String,
        page: Int,
        limit: Int
    ): Result<List<PaymentRecord>> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getPayments(
                organizationId = organizationId,
                customerId = customerId,
                direction = "RECEIVED",
                page = page,
                limit = limit
            )
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.data.map { dto ->
                    PaymentRecord(
                        id = dto.resolvedId,
                        paymentNumber = dto.resolvedPaymentNumber,
                        direction = dto.resolvedDirection,
                        customerId = dto.resolvedCustomerId,
                        customerName = dto.resolvedCustomerName,
                        supplierId = dto.resolvedSupplierId,
                        supplierName = dto.resolvedSupplierName,
                        amount = BigDecimal.valueOf(dto.resolvedAmount).setScale(2, RoundingMode.HALF_UP),
                        method = dto.resolvedMethod,
                        status = dto.resolvedStatus,
                        reference = dto.resolvedReference,
                        note = dto.resolvedNote,
                        createdAt = dto.resolvedCreatedAt
                    )
                }
                Result.success(list)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to load customer payments (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getSuppliers(
        organizationId: String,
        search: String?
    ): Result<List<Supplier>> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getSuppliers(
                organizationId = organizationId,
                search = search
            )
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.data.map { dto ->
                    Supplier(
                        id = dto.id,
                        organizationId = dto.organizationId,
                        name = dto.name,
                        phone = dto.phone,
                        email = dto.email,
                        contactPerson = dto.contactPerson,
                        address = dto.address,
                        openingBalance = BigDecimal.valueOf(dto.openingBalance).setScale(2, RoundingMode.HALF_UP),
                        notes = dto.notes,
                        status = dto.status
                    )
                }
                Result.success(list)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to load suppliers (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createSupplier(
        organizationId: String,
        name: String,
        phone: String?,
        email: String?,
        contactPerson: String?,
        address: String?,
        openingBalance: BigDecimal,
        notes: String?
    ): Result<Supplier> = withContext(Dispatchers.IO) {
        try {
            val request = CreateSupplierRequestDto(
                name = name,
                phone = phone,
                email = email,
                contactPerson = contactPerson,
                address = address,
                openingBalance = openingBalance.toDouble(),
                notes = notes
            )
            val response = financeApiService.createSupplier(organizationId, request)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.decodeDataOrSelf<com.bebshaos.app.data.remote.dto.SupplierDto>()
                val supplier = Supplier(
                    id = dto.id,
                    organizationId = dto.organizationId,
                    name = dto.name,
                    phone = dto.phone,
                    email = dto.email,
                    contactPerson = dto.contactPerson,
                    address = dto.address,
                    openingBalance = BigDecimal.valueOf(dto.openingBalance).setScale(2, RoundingMode.HALF_UP),
                    notes = dto.notes,
                    status = dto.status
                )
                Result.success(supplier)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to create supplier (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getPurchases(
        organizationId: String,
        supplierId: String?,
        branchId: String?,
        status: String?,
        search: String?,
        page: Int,
        limit: Int
    ): Result<List<PurchaseRecord>> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getPurchases(
                organizationId = organizationId,
                supplierId = supplierId,
                branchId = branchId,
                status = status,
                search = search,
                page = page,
                limit = limit
            )
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.data.map { dto ->
                    PurchaseRecord(
                        id = dto.id,
                        purchaseNumber = dto.purchaseNumber,
                        branchId = dto.branchId,
                        branchName = dto.branch?.name,
                        supplierId = dto.supplierId,
                        supplierName = dto.supplier?.name,
                        status = dto.status,
                        subtotal = BigDecimal.valueOf(dto.subtotal).setScale(2, RoundingMode.HALF_UP),
                        discount = BigDecimal.valueOf(dto.discount).setScale(2, RoundingMode.HALF_UP),
                        tax = BigDecimal.valueOf(dto.tax).setScale(2, RoundingMode.HALF_UP),
                        freight = BigDecimal.valueOf(dto.freight).setScale(2, RoundingMode.HALF_UP),
                        total = BigDecimal.valueOf(dto.total).setScale(2, RoundingMode.HALF_UP),
                        note = dto.note,
                        createdAt = dto.createdAt
                    )
                }
                Result.success(list)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to load purchases (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createPurchase(
        organizationId: String,
        branchId: String,
        supplierId: String?,
        items: List<PurchaseItemLine>,
        discount: BigDecimal,
        tax: BigDecimal,
        freight: BigDecimal,
        note: String?,
        idempotencyKey: String
    ): Result<PurchaseRecord> = withContext(Dispatchers.IO) {
        try {
            val itemsDto = items.map { item ->
                CreatePurchaseItemRequestDto(
                    productId = item.productId,
                    quantity = item.quantity.toDouble(),
                    unitCost = item.unitCost.toDouble(),
                    discount = item.discount.toDouble(),
                    tax = item.tax.toDouble(),
                    batchNo = item.batchNo?.trim()?.ifBlank { null },
                    expiryDate = item.expiryDate?.trim()?.ifBlank { null },
                    manufactureDate = item.manufactureDate?.trim()?.ifBlank { null },
                    unitFactor = item.unitFactor.takeIf { it > 1 }
                )
            }
            val request = CreatePurchaseRequestDto(
                branchId = branchId,
                supplierId = supplierId,
                items = itemsDto,
                discount = discount.toDouble(),
                tax = tax.toDouble(),
                freight = freight.toDouble(),
                note = note,
                idempotencyKey = idempotencyKey
            )
            val response = financeApiService.createPurchase(organizationId, request)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.decodeDataOrSelf<com.bebshaos.app.data.remote.dto.PurchaseDto>()
                val record = PurchaseRecord(
                    id = dto.id,
                    purchaseNumber = dto.purchaseNumber,
                    branchId = dto.branchId,
                    branchName = dto.branch?.name,
                    supplierId = dto.supplierId,
                    supplierName = dto.supplier?.name,
                    status = dto.status,
                    subtotal = BigDecimal.valueOf(dto.subtotal).setScale(2, RoundingMode.HALF_UP),
                    discount = BigDecimal.valueOf(dto.discount).setScale(2, RoundingMode.HALF_UP),
                    tax = BigDecimal.valueOf(dto.tax).setScale(2, RoundingMode.HALF_UP),
                    freight = BigDecimal.valueOf(dto.freight).setScale(2, RoundingMode.HALF_UP),
                    total = BigDecimal.valueOf(dto.total).setScale(2, RoundingMode.HALF_UP),
                    note = dto.note,
                    createdAt = dto.createdAt
                )
                Result.success(record)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Purchase creation failed (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getExpenseCategories(
        organizationId: String
    ): Result<List<ExpenseCategory>> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getExpenseCategories(organizationId)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.decodeDataOrSelf<List<com.bebshaos.app.data.remote.dto.ExpenseCategoryDto>>().map { dto ->
                    ExpenseCategory(
                        id = dto.id,
                        name = dto.name,
                        code = dto.code ?: "",
                        description = dto.description,
                        accountId = dto.accountId
                    )
                }
                Result.success(list)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to load expense categories (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getExpenses(
        organizationId: String,
        categoryId: String?,
        branchId: String?,
        dateFrom: String?,
        dateTo: String?,
        page: Int,
        limit: Int
    ): Result<List<ExpenseRecord>> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getExpenses(
                organizationId = organizationId,
                categoryId = categoryId,
                branchId = branchId,
                dateFrom = dateFrom,
                dateTo = dateTo,
                page = page,
                limit = limit
            )
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.items.map { dto ->
                    ExpenseRecord(
                        id = dto.id,
                        expenseNumber = dto.expenseNumber,
                        categoryName = dto.category?.name ?: "Expense",
                        amount = BigDecimal(dto.amount).setScale(2, RoundingMode.HALF_UP),
                        paymentMethod = dto.paymentMethod,
                        status = dto.status,
                        reference = dto.reference,
                        note = dto.note,
                        expenseDate = dto.expenseDate
                    )
                }
                Result.success(list)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to load expenses (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createExpense(
        organizationId: String,
        branchId: String,
        categoryId: String,
        amount: BigDecimal,
        paymentMethod: String,
        paymentAccountId: String,
        reference: String?,
        note: String?,
        expenseDate: String?,
        idempotencyKey: String
    ): Result<ExpenseRecord> = withContext(Dispatchers.IO) {
        try {
            val request = CreateExpenseRequestDto(
                branchId = branchId,
                categoryId = categoryId,
                amount = amount.setScale(4, RoundingMode.HALF_UP).toPlainString(),
                paymentMethod = paymentMethod,
                paymentAccountId = paymentAccountId,
                reference = reference,
                note = note,
                expenseDate = expenseDate,
                idempotencyKey = idempotencyKey
            )
            val response = financeApiService.createExpense(organizationId, request)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.decodeDataOrSelf<com.bebshaos.app.data.remote.dto.ExpenseDto>()
                val record = ExpenseRecord(
                    id = dto.id,
                    expenseNumber = dto.expenseNumber,
                    categoryName = dto.category?.name ?: "Expense",
                    amount = BigDecimal(dto.amount).setScale(2, RoundingMode.HALF_UP),
                    paymentMethod = dto.paymentMethod,
                    status = dto.status,
                    reference = dto.reference,
                    note = dto.note,
                    expenseDate = dto.expenseDate
                )
                Result.success(record)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Expense creation failed (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getLedgerAccounts(
        organizationId: String
    ): Result<List<LedgerAccount>> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getLedgerAccounts(organizationId)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.decodeDataOrSelf<List<com.bebshaos.app.data.remote.dto.LedgerAccountDto>>().map { dto ->
                    LedgerAccount(
                        id = dto.id,
                        code = dto.code,
                        name = dto.name,
                        type = dto.type,
                        category = dto.category,
                        isActive = dto.isActive
                    )
                }
                Result.success(list)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to load ledger accounts (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getTrialBalance(
        organizationId: String,
        asOfDate: String?,
        branchId: String?
    ): Result<TrialBalanceReport> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getTrialBalance(
                organizationId = organizationId,
                asOfDate = asOfDate,
                branchId = branchId
            )
            if (response.isSuccessful && response.body() != null) {
                val envelope = response.body()!!
                val dto = envelope.data ?: com.bebshaos.app.data.remote.dto.TrialBalanceResponseDto()
                val rows = dto.rows.map { row ->
                    TrialBalanceRow(
                        accountId = row.accountId,
                        accountCode = row.accountCode,
                        accountName = row.accountName,
                        accountType = row.accountType,
                        totalDebit = (row.totalDebit.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                        totalCredit = (row.totalCredit.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                        debitBalance = (row.debitBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                        creditBalance = (row.creditBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
                    )
                }
                val report = TrialBalanceReport(
                    asOfDate = dto.asOfDate,
                    branchId = dto.branchId,
                    totalDebit = (dto.totalDebit.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                    totalCredit = (dto.totalCredit.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                    totalDebitBalance = (dto.totalDebitBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                    totalCreditBalance = (dto.totalCreditBalance.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                    isBalanced = dto.isBalanced,
                    discrepancy = (dto.discrepancy.toBigDecimalOrNull() ?: BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP),
                    rows = rows
                )
                Result.success(report)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to load Trial Balance (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDashboardReport(
        organizationId: String,
        startDate: String?,
        endDate: String?,
        branchId: String?
    ): Result<DashboardSummary> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getDashboardReport(
                organizationId = organizationId,
                startDate = startDate,
                endDate = endDate,
                branchId = branchId
            )
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.data
                val summary = DashboardSummary(
                    totalSales = BigDecimal.valueOf(dto.totalSales ?: 0.0).setScale(2, RoundingMode.HALF_UP),
                    totalCollections = BigDecimal.valueOf(dto.totalCollections ?: 0.0).setScale(2, RoundingMode.HALF_UP),
                    totalReceivables = BigDecimal.valueOf(dto.totalReceivables ?: 0.0).setScale(2, RoundingMode.HALF_UP),
                    estimatedInventoryValue = BigDecimal.valueOf(dto.estimatedInventoryValue ?: 0.0).setScale(2, RoundingMode.HALF_UP),
                    totalExpenses = BigDecimal.valueOf(dto.totalExpenses ?: 0.0).setScale(2, RoundingMode.HALF_UP),
                    totalProfit = BigDecimal.valueOf(dto.totalProfit ?: 0.0).setScale(2, RoundingMode.HALF_UP)
                )
                Result.success(summary)
            } else {
                val msg = parseErrorMessage(response.errorBody()?.string())
                    ?: "Failed to load Dashboard report (${response.code()})"
                Result.failure(Exception(msg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
 

    override suspend fun getJournalEntries(
        organizationId: String,
        page: Int,
        limit: Int
    ): Result<List<com.bebshaos.app.domain.model.JournalEntry>> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getJournalEntries(organizationId, page, limit)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.decodeDataOrSelf<com.bebshaos.app.data.remote.dto.JournalEntriesPageDto>().entries.map { dto ->
                    com.bebshaos.app.domain.model.JournalEntry(
                        id = dto.id,
                        organizationId = dto.organizationId,
                        entryNumber = dto.entryNumber,
                        date = dto.shownDate,
                        description = dto.description,
                        status = dto.status,
                        lines = dto.lines.map { l ->
                            com.bebshaos.app.domain.model.JournalEntryLine(
                                id = l.id,
                                accountId = l.accountId,
                                accountName = l.shownName,
                                accountCode = l.shownCode,
                                debit = BigDecimal.valueOf(l.debit).setScale(2, RoundingMode.HALF_UP),
                                credit = BigDecimal.valueOf(l.credit).setScale(2, RoundingMode.HALF_UP),
                                description = l.description
                            )
                        }
                    )
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Failed to load journal entries (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getSubscriptionUsage(
        organizationId: String
    ): Result<com.bebshaos.app.domain.model.SubscriptionUsage> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getSubscriptionUsage(organizationId)
            if (response.isSuccessful && response.body() != null) {
                val dto = response.body()!!.decodeDataOrSelf<com.bebshaos.app.data.remote.dto.SubscriptionUsageDto>()
                val usage = com.bebshaos.app.domain.model.SubscriptionUsage(
                    branchCount = dto.branches?.value ?: 0,
                    maxBranches = dto.branches?.limit,
                    staffCount = dto.staff?.value ?: 0,
                    maxStaff = dto.staff?.limit,
                    productCount = dto.products?.value ?: 0,
                    maxProducts = dto.products?.limit
                )
                Result.success(usage)
            } else {
                Result.failure(Exception("Failed to load subscription usage (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getMembers(
        organizationId: String
    ): Result<List<com.bebshaos.app.domain.model.Member>> = withContext(Dispatchers.IO) {
        try {
            val response = financeApiService.getMembers(organizationId)
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.data.map { dto ->
                    com.bebshaos.app.domain.model.Member(
                        id = dto.id,
                        organizationId = dto.organizationId,
                        userId = dto.userId,
                        name = dto.user?.name ?: "User",
                        email = dto.user?.email ?: "",
                        roleName = dto.role?.name ?: "Member"
                    )
                }
                Result.success(list)
            } else {
                Result.failure(Exception("Failed to load team members (${response.code()})"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
