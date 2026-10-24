package com.bebshaos.app.domain.repository

import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.PosCart
import com.bebshaos.app.domain.model.SaleRecord

interface SalesRepository {

    suspend fun getBranches(organizationId: String): Result<List<Branch>>

    suspend fun createBranch(
        organizationId: String,
        name: String,
        code: String,
        address: String? = null,
        phone: String? = null,
        email: String? = null,
        isDefault: Boolean = false
    ): Result<Branch>

    suspend fun submitSale(
        organizationId: String,
        branchId: String,
        cart: PosCart,
        idempotencyKey: String
    ): Result<SaleRecord>

    suspend fun getSaleDetails(
        organizationId: String,
        saleId: String
    ): Result<SaleRecord>

    suspend fun getSales(
        organizationId: String,
        page: Int = 1,
        limit: Int = 20,
        search: String? = null,
        branchId: String? = null,
        status: String? = null,
        customerId: String? = null
    ): Result<List<SaleRecord>>
}
