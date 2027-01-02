package com.bebshaos.app.data.remote.api

import com.bebshaos.app.data.remote.dto.CatalogMedicineDto
import com.bebshaos.app.data.remote.dto.CategoryDto
import com.bebshaos.app.data.remote.dto.CustomerPageEnvelope
import com.bebshaos.app.data.remote.dto.PageDto
import com.bebshaos.app.data.remote.dto.ProductDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface MasterDataApiService {

    @GET("categories")
    suspend fun getCategories(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("search") search: String? = null
    ): Response<com.bebshaos.app.data.remote.dto.CategoryPageEnvelope>

    @GET("products")
    suspend fun getProducts(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("search") search: String? = null,
        @Query("categoryId") categoryId: String? = null
    ): Response<com.bebshaos.app.data.remote.dto.ProductPageEnvelope>

    /** Medicines sold in Bangladesh, not the shop's own products. */
    @GET("medicines")
    suspend fun searchMedicines(
        @Query("search") search: String,
        @Query("limit") limit: Int = 10
    ): Response<PageDto<CatalogMedicineDto>>

    @GET("organizations/{organizationId}/customers")
    suspend fun getCustomers(
        @Path("organizationId") organizationId: String,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("search") search: String? = null
    ): Response<CustomerPageEnvelope>

    @POST("organizations/{organizationId}/customers")
    suspend fun createCustomer(
        @Path("organizationId") organizationId: String,
        @Body request: com.bebshaos.app.data.remote.dto.CreateCustomerRequestDto
    ): Response<com.bebshaos.app.data.remote.dto.CustomerCreateResponseDto>

    @PATCH("organizations/{organizationId}/customers/{customerId}")
    suspend fun updateCustomer(
        @Path("organizationId") organizationId: String,
        @Path("customerId") customerId: String,
        @Body request: com.bebshaos.app.data.remote.dto.UpdateCustomerRequestDto
    ): Response<com.bebshaos.app.data.remote.dto.CustomerCreateResponseDto>

    @POST("products")
    suspend fun createProduct(
        @Body request: com.bebshaos.app.data.remote.dto.CreateProductRequestDto
    ): Response<com.bebshaos.app.data.remote.dto.ProductEnvelopeDto>

    @PATCH("products/{id}")
    suspend fun updateProduct(
        @Path("id") id: String,
        @Body request: com.bebshaos.app.data.remote.dto.CreateProductRequestDto
    ): Response<com.bebshaos.app.data.remote.dto.ProductEnvelopeDto>

    @POST("categories")
    suspend fun createCategory(
        @Body request: com.bebshaos.app.data.remote.dto.CreateCategoryRequestDto
    ): Response<com.bebshaos.app.data.remote.dto.CategoryEnvelopeDto>


    @GET("inventory")
    suspend fun getInventory(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("search") search: String? = null,
        @Query("branchId") branchId: String? = null
    ): Response<PageDto<com.bebshaos.app.data.remote.dto.InventoryItemDto>>

    @POST("inventory/adjust")
    suspend fun adjustInventory(
        @Body request: com.bebshaos.app.data.remote.dto.StockAdjustRequestDto
    ): Response<okhttp3.ResponseBody>

    @POST("inventory/stock-in")
    suspend fun stockIn(
        @Body request: com.bebshaos.app.data.remote.dto.StockInRequestDto
    ): Response<okhttp3.ResponseBody>

    @GET("inventory/movements")
    suspend fun getMovements(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("branchId") branchId: String? = null,
        @Query("productId") productId: String? = null,
        @Query("movementType") movementType: String? = null
    ): Response<PageDto<com.bebshaos.app.data.remote.dto.InventoryMovementDto>>
}
