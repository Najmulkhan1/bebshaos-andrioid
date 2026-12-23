package com.bebshaos.app.data.repository

import com.bebshaos.app.data.local.dao.CategoryDao
import com.bebshaos.app.data.local.dao.CustomerDao
import com.bebshaos.app.data.local.dao.ProductDao
import com.bebshaos.app.data.local.entity.CategoryEntity
import com.bebshaos.app.data.local.entity.CustomerEntity
import com.bebshaos.app.data.local.entity.ProductEntity
import com.bebshaos.app.data.remote.api.MasterDataApiService
import com.bebshaos.app.data.remote.dto.CategoryDto
import com.bebshaos.app.data.remote.dto.CustomerDto
import com.bebshaos.app.data.remote.dto.CustomerPageEnvelope
import com.bebshaos.app.data.remote.dto.PageDto
import com.bebshaos.app.data.remote.dto.ProductCategoryDto
import com.bebshaos.app.data.remote.dto.ProductDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class MasterDataRepositoryTest {

    private lateinit var masterDataApiService: MasterDataApiService
    private lateinit var categoryDao: CategoryDao
    private lateinit var productDao: ProductDao
    private lateinit var customerDao: CustomerDao
    private lateinit var repository: MasterDataRepositoryImpl

    private val orgId = "org_123"

    @Before
    fun setUp() {
        masterDataApiService = mockk(relaxed = true)
        categoryDao = mockk(relaxed = true)
        productDao = mockk(relaxed = true)
        customerDao = mockk(relaxed = true)

        repository = MasterDataRepositoryImpl(
            masterDataApiService = masterDataApiService,
            categoryDao = categoryDao,
            productDao = productDao,
            customerDao = customerDao
        )
    }

    @Test
    fun refreshCategories_successful_upsertsCategoriesToRoom() = runTest {
        val dtos = listOf(
            CategoryDto(
                id = "cat_1",
                organizationId = orgId,
                name = "Beverages",
                slug = "beverages",
                description = "Drinks",
                status = "ACTIVE"
            )
        )
        coEvery { masterDataApiService.getCategories(page = 1, limit = 100) } returns Response.success(com.bebshaos.app.data.remote.dto.CategoryPageEnvelope(data = dtos))

        val result = repository.refreshCategories(orgId)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { categoryDao.upsertCategories(match { it.size == 1 && it[0].id == "cat_1" && it[0].organizationId == orgId }) }
    }

    @Test
    fun refreshCategories_emptyServerResponse_doesNotOverwriteCache() = runTest {
        coEvery { masterDataApiService.getCategories(page = 1, limit = 100) } returns Response.success(com.bebshaos.app.data.remote.dto.CategoryPageEnvelope(data = emptyList()))

        val result = repository.refreshCategories(orgId)

        assertTrue(result.isSuccess)
        // Does not overwrite or clear cache when empty
        coVerify(exactly = 0) { categoryDao.upsertCategories(any()) }
        coVerify(exactly = 0) { categoryDao.deleteCategoriesByOrg(any()) }
    }

    @Test
    fun refreshCategories_networkFailure_returnsFailureResultAndPreservesCache() = runTest {
        val errorResponse = Response.error<com.bebshaos.app.data.remote.dto.CategoryPageEnvelope>(
            500,
            """{"message":"Internal Server Error"}""".toResponseBody("application/json".toMediaType())
        )
        coEvery { masterDataApiService.getCategories(any(), any(), any()) } returns errorResponse

        val result = repository.refreshCategories(orgId)

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { categoryDao.upsertCategories(any()) }
    }

    @Test
    fun observeProducts_returnsCachedDataWhenAvailable() = runTest {
        val cachedEntities = listOf(
            ProductEntity(
                id = "p1",
                organizationId = orgId,
                categoryId = "c1",
                categoryName = "Electronics",
                name = "Smartphone",
                sku = "SKU-SP1",
                barcode = "880011",
                brand = "Samsung",
                unit = "pcs",
                purchasePrice = 15000.0,
                sellingPrice = 20000.0,
                taxRate = 15.0,
                minStock = 5,
                status = "ACTIVE",
                createdAt = null,
                updatedAt = null
            )
        )
        coEvery { productDao.getProductsFlow(orgId) } returns flowOf(cachedEntities)

        val products = repository.observeProducts(orgId).first()

        assertEquals(1, products.size)
        assertEquals("Smartphone", products[0].name)
        assertEquals(20000.0, products[0].sellingPrice, 0.001)
        assertEquals("Electronics", products[0].categoryName)
    }

    @Test
    fun refreshProducts_successful_mapsCategoryRelationAndUpserts() = runTest {
        val productDtos = listOf(
            ProductDto(
                id = "prod_9",
                organizationId = orgId,
                categoryId = "cat_9",
                name = "Ice Cream",
                sku = "SKU-IC-9",
                unit = "box",
                sellingPrice = 250.0,
                category = ProductCategoryDto(id = "cat_9", name = "Dairy", slug = "dairy")
            )
        )
        coEvery { masterDataApiService.getProducts(page = 1, limit = 100) } returns Response.success(com.bebshaos.app.data.remote.dto.ProductPageEnvelope(data = productDtos))

        val result = repository.refreshProducts(orgId)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            productDao.upsertProducts(match {
                it.size == 1 && it[0].id == "prod_9" && it[0].categoryName == "Dairy" && it[0].sellingPrice == 250.0
            })
        }
    }

    @Test
    fun refreshCustomers_successful_upsertsCustomerEntities() = runTest {
        val customerDtos = listOf(
            CustomerDto(
                id = "cust_55",
                organizationId = orgId,
                customerCode = "C-55",
                name = "Sultana Begum",
                phone = "01912345678",
                creditLimit = 15000.0
            )
        )
        coEvery {
            masterDataApiService.getCustomers(organizationId = orgId, page = 1, limit = 100)
        } returns Response.success(CustomerPageEnvelope(data = customerDtos))

        val result = repository.refreshCustomers(orgId)

        assertTrue(result.isSuccess)
        coVerify(exactly = 1) {
            customerDao.upsertCustomers(match {
                it.size == 1 && it[0].id == "cust_55" && it[0].creditLimit == 15000.0 && it[0].customerCode == "C-55"
            })
        }
    }

    @Test
    fun createProduct_offline_savesLocallyAndReturnsSuccess() = runTest {
        // Given network is offline (UnknownHostException)
        coEvery { masterDataApiService.createProduct(any()) } throws java.net.UnknownHostException("api.bebshaos.com")

        val result = repository.createProduct(
            organizationId = orgId,
            name = "Offline Pen",
            categoryId = null,
            sku = "SKU-PEN",
            barcode = null,
            unit = "pcs",
            purchasePrice = 5.0,
            sellingPrice = 10.0,
            minStock = 2
        )

        assertTrue("Offline product creation should succeed locally", result.isSuccess)
        val product = result.getOrNull()
        org.junit.Assert.assertNotNull(product)
        assertEquals("Offline Pen", product!!.name)
        assertEquals(10.0, product.sellingPrice, 0.001)

        coVerify(atLeast = 1) {
            productDao.upsertProducts(match { list ->
                list.any { it.name == "Offline Pen" && it.sellingPrice == 10.0 }
            })
        }
    }

    @Test
    fun refreshProducts_keepsEditsThatHaveNotSyncedYet() = runTest {
        val queue = io.mockk.mockk<com.bebshaos.app.data.local.dao.SyncQueueDao>(relaxed = true)
        val edit = com.bebshaos.app.data.local.entity.SyncQueueEntity(
            operationId = "op", organizationId = orgId,
            entityType = com.bebshaos.app.data.local.entity.SyncQueueEntityType.PRODUCT,
            action = com.bebshaos.app.data.local.entity.SyncQueueAction.UPDATE,
            clientId = "edited", serverId = "edited", idempotencyKey = "k", payloadJson = "{}",
            status = com.bebshaos.app.data.local.entity.SyncQueueStatus.PENDING, createdAt = 0, updatedAt = 0
        )
        coEvery { queue.getOperationsByStatus(orgId, any(), any()) } returns emptyList()
        coEvery { queue.getOperationsByStatus(orgId, com.bebshaos.app.data.local.entity.SyncQueueStatus.PENDING, any()) } returns listOf(edit)
        coEvery { masterDataApiService.getProducts(page = 1, limit = 100) } returns Response.success(
            com.bebshaos.app.data.remote.dto.ProductPageEnvelope(data = listOf(ProductDto(id = "edited", name = "Old"), ProductDto(id = "other", name = "New")))
        )
        val repo = MasterDataRepositoryImpl(masterDataApiService, categoryDao, productDao, customerDao, queue)

        assertTrue(repo.refreshProducts(orgId).isSuccess)
        coVerify(exactly = 1) { productDao.upsertProducts(match { rows -> rows.map { it.id } == listOf("other") }) }
    }
}
