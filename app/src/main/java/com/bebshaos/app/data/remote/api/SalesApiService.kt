package com.bebshaos.app.data.remote.api

import com.bebshaos.app.data.remote.dto.BranchPageEnvelope
import com.bebshaos.app.data.remote.dto.CreateSaleRequestDto
import com.bebshaos.app.data.remote.dto.SaleDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface SalesApiService {

    @GET("organizations/{organizationId}/branches")
    suspend fun getBranches(
        @Path("organizationId") organizationId: String
    ): Response<BranchPageEnvelope>

    @POST("organizations/{organizationId}/branches")
    suspend fun createBranch(
        @Path("organizationId") organizationId: String,
        @Body request: com.bebshaos.app.data.remote.dto.CreateBranchRequestDto
    ): Response<com.bebshaos.app.data.remote.dto.BranchEnvelopeDto>

    @POST("organizations/{organizationId}/sales")
    suspend fun createSale(
        @Path("organizationId") organizationId: String,
        @Body request: CreateSaleRequestDto
    ): Response<com.bebshaos.app.data.remote.dto.SaleEnvelopeDto>

    @GET("organizations/{organizationId}/sales/{saleId}")
    suspend fun getSale(
        @Path("organizationId") organizationId: String,
        @Path("saleId") saleId: String
    ): Response<com.bebshaos.app.data.remote.dto.SaleEnvelopeDto>

    @retrofit2.http.GET("organizations/{organizationId}/sales")
    suspend fun getSales(
        @Path("organizationId") organizationId: String,
        @retrofit2.http.Query("page") page: Int = 1,
        @retrofit2.http.Query("limit") limit: Int = 20,
        @retrofit2.http.Query("search") search: String? = null,
        @retrofit2.http.Query("branchId") branchId: String? = null,
        @retrofit2.http.Query("status") status: String? = null,
        @retrofit2.http.Query("customerId") customerId: String? = null
    ): Response<com.bebshaos.app.data.remote.dto.SalesPageEnvelope>
}
