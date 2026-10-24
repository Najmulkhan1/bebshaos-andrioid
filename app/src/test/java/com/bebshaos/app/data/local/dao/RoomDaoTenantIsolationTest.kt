package com.bebshaos.app.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.bebshaos.app.data.local.BebshaDatabase
import com.bebshaos.app.data.local.entity.CategoryEntity
import com.bebshaos.app.data.local.entity.CustomerEntity
import com.bebshaos.app.data.local.entity.ProductEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomDaoTenantIsolationTest {

    private lateinit var database: BebshaDatabase
    private lateinit var categoryDao: CategoryDao
    private lateinit var productDao: ProductDao
    private lateinit var customerDao: CustomerDao

    private val orgA = "org_alpha"
    private val orgB = "org_beta"

    @Before
    fun initDb() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BebshaDatabase::class.java
        ).allowMainThreadQueries().build()

        categoryDao = database.categoryDao()
        productDao = database.productDao()
        customerDao = database.customerDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun categoryDao_enforcesTenantIsolationAndSearch() = runBlocking {
        val catA1 = CategoryEntity("cat_1", orgA, "Groceries", "groceries", "Daily items", null, "ACTIVE", null, null)
        val catA2 = CategoryEntity("cat_2", orgA, "Electronics", "electronics", "Gadgets", null, "ACTIVE", null, null)
        val catB1 = CategoryEntity("cat_3", orgB, "Clothing", "clothing", "Apparel", null, "ACTIVE", null, null)

        categoryDao.upsertCategories(listOf(catA1, catA2, catB1))

        // Query Org A
        val orgACategories = categoryDao.getCategoriesFlow(orgA).first()
        assertEquals(2, orgACategories.size)
        assertTrue(orgACategories.any { it.name == "Groceries" })
        assertTrue(orgACategories.any { it.name == "Electronics" })
        assertTrue(orgACategories.none { it.id == "cat_3" })

        // Query Org B
        val orgBCategories = categoryDao.getCategoriesFlow(orgB).first()
        assertEquals(1, orgBCategories.size)
        assertEquals("Clothing", orgBCategories[0].name)

        // Search in Org A
        val searchResult = categoryDao.searchCategoriesFlow(orgA, "Groc").first()
        assertEquals(1, searchResult.size)
        assertEquals("Groceries", searchResult[0].name)
    }

    @Test
    fun productDao_enforcesTenantIsolationAndSKU() = runBlocking {
        val prodA1 = ProductEntity(
            id = "p1",
            organizationId = orgA,
            categoryId = "c1",
            categoryName = "Beverages",
            name = "Mango Juice",
            sku = "SKU-MJ-1",
            barcode = "111222",
            brand = "Pran",
            unit = "pcs",
            purchasePrice = 25.0,
            sellingPrice = 35.0,
            taxRate = 5.0,
            minStock = 10,
            status = "ACTIVE",
            createdAt = null,
            updatedAt = null
        )

        val prodB1 = ProductEntity(
            id = "p2",
            organizationId = orgB,
            categoryId = "c2",
            categoryName = "Snacks",
            name = "Potato Chips",
            sku = "SKU-PC-1",
            barcode = "333444",
            brand = "Ruchi",
            unit = "pcs",
            purchasePrice = 15.0,
            sellingPrice = 20.0,
            taxRate = 0.0,
            minStock = 5,
            status = "ACTIVE",
            createdAt = null,
            updatedAt = null
        )

        productDao.upsertProducts(listOf(prodA1, prodB1))

        val orgAProducts = productDao.getProductsFlow(orgA).first()
        assertEquals(1, orgAProducts.size)
        assertEquals("Mango Juice", orgAProducts[0].name)
        assertEquals(35.0, orgAProducts[0].sellingPrice, 0.001)

        val orgBProducts = productDao.getProductsFlow(orgB).first()
        assertEquals(1, orgBProducts.size)
        assertEquals("Potato Chips", orgBProducts[0].name)

        // Search by SKU in Org A
        val skuSearchResult = productDao.searchProductsFlow(orgA, "SKU-MJ").first()
        assertEquals(1, skuSearchResult.size)
        assertEquals("Mango Juice", skuSearchResult[0].name)

        // Org A search should never find Org B's SKU
        val crossSearch = productDao.searchProductsFlow(orgA, "SKU-PC").first()
        assertTrue(crossSearch.isEmpty())
    }

    @Test
    fun customerDao_enforcesTenantIsolationAndCustomerCode() = runBlocking {
        val custA1 = CustomerEntity(
            id = "cust_1",
            organizationId = orgA,
            branchId = null,
            customerCode = "CUST-001",
            name = "Rahim Mia",
            avatar = null,
            phone = "01711000000",
            alternatePhone = null,
            email = "rahim@example.com",
            address = "Dhaka",
            openingBalance = 0.0,
            creditLimit = 5000.0,
            notes = "Regular customer",
            status = "ACTIVE",
            createdAt = null,
            updatedAt = null
        )

        val custB1 = CustomerEntity(
            id = "cust_2",
            organizationId = orgB,
            branchId = null,
            customerCode = "CUST-002",
            name = "Karim Uddin",
            avatar = null,
            phone = "01811000000",
            alternatePhone = null,
            email = "karim@example.com",
            address = "Chittagong",
            openingBalance = 100.0,
            creditLimit = 10000.0,
            notes = null,
            status = "ACTIVE",
            createdAt = null,
            updatedAt = null
        )

        customerDao.upsertCustomers(listOf(custA1, custB1))

        val orgACustomers = customerDao.getCustomersFlow(orgA).first()
        assertEquals(1, orgACustomers.size)
        assertEquals("Rahim Mia", orgACustomers[0].name)
        assertEquals("01711000000", orgACustomers[0].phone)

        val orgBCustomers = customerDao.getCustomersFlow(orgB).first()
        assertEquals(1, orgBCustomers.size)
        assertEquals("Karim Uddin", orgBCustomers[0].name)

        // Verify switching back to Org A returns only Org A's record
        val returnToOrgA = customerDao.getCustomersFlow(orgA).first()
        assertEquals(1, returnToOrgA.size)
        assertEquals("CUST-001", returnToOrgA[0].customerCode)
    }

    @Test
    fun transaction_replaceOrganizationPreservesOtherTenant() = runBlocking {
        val catA1 = CategoryEntity("c1", orgA, "Cat A1", "cat-a1", null, null, "ACTIVE", null, null)
        val catB1 = CategoryEntity("c2", orgB, "Cat B1", "cat-b1", null, null, "ACTIVE", null, null)
        categoryDao.upsertCategories(listOf(catA1, catB1))

        // Replace Org A with new category
        val catA2 = CategoryEntity("c3", orgA, "Cat A2 New", "cat-a2-new", null, null, "ACTIVE", null, null)
        categoryDao.replaceOrganizationCategories(orgA, listOf(catA2))

        val orgACats = categoryDao.getCategoriesFlow(orgA).first()
        assertEquals(1, orgACats.size)
        assertEquals("Cat A2 New", orgACats[0].name)

        // Org B must remain completely intact
        val orgBCats = categoryDao.getCategoriesFlow(orgB).first()
        assertEquals(1, orgBCats.size)
        assertEquals("Cat B1", orgBCats[0].name)
    }

    @Test
    fun cleanupDuplicateClientProducts_removesClientEntityWhenServerEntityMatches() = runBlocking {
        val clientProduct = ProductEntity(
            id = "prod_client_12345",
            organizationId = orgA,
            categoryId = null,
            categoryName = null,
            name = "Antiscar",
            sku = "SKU-298490",
            barcode = "8940001298490",
            brand = null,
            unit = "pcs",
            purchasePrice = 200.0,
            sellingPrice = 300.0,
            taxRate = 0.0,
            minStock = 10,
            status = "ACTIVE",
            createdAt = null,
            updatedAt = null
        )

        val serverProduct = ProductEntity(
            id = "server_id_67890",
            organizationId = orgA,
            categoryId = null,
            categoryName = null,
            name = "Antiscar",
            sku = "SKU-298490",
            barcode = "8940001298490",
            brand = null,
            unit = "pcs",
            purchasePrice = 200.0,
            sellingPrice = 300.0,
            taxRate = 0.0,
            minStock = 10,
            status = "ACTIVE",
            createdAt = null,
            updatedAt = null
        )

        val unSyncedClientProduct = ProductEntity(
            id = "prod_client_offline_999",
            organizationId = orgA,
            categoryId = null,
            categoryName = null,
            name = "Unsynced Offline Product",
            sku = "SKU-999999",
            barcode = "8940009999999",
            brand = null,
            unit = "pcs",
            purchasePrice = 50.0,
            sellingPrice = 100.0,
            taxRate = 0.0,
            minStock = 5,
            status = "ACTIVE",
            createdAt = null,
            updatedAt = null
        )

        productDao.upsertProducts(listOf(clientProduct, serverProduct, unSyncedClientProduct))

        // Before cleanup, 3 items exist in Org A
        assertEquals(3, productDao.getProductsList(orgA).size)

        // Run cleanup
        productDao.cleanupDuplicateClientProducts(orgA)

        val remaining = productDao.getProductsList(orgA)
        assertEquals(2, remaining.size)

        // Duplicate client product is removed, server product remains
        assertTrue(remaining.none { it.id == "prod_client_12345" })
        assertTrue(remaining.any { it.id == "server_id_67890" })

        // Genuinely unsynced offline product remains intact!
        assertTrue(remaining.any { it.id == "prod_client_offline_999" })
    }
}
