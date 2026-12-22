package com.bebshaos.app.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.bebshaos.app.data.local.BebshaDatabase
import com.bebshaos.app.data.local.entity.ProductEntity
import com.bebshaos.app.data.mapper.toPackJson
import com.bebshaos.app.domain.model.ProductPack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProductPharmacySearchTest {

    private lateinit var database: BebshaDatabase
    private lateinit var productDao: ProductDao

    private fun product(id: String, name: String, generic: String?, packs: List<ProductPack> = emptyList(), org: String = "org-1") =
        ProductEntity(
            id = id, organizationId = org, categoryId = null, categoryName = null, name = name, sku = null,
            barcode = null, brand = null, unit = "pcs", purchasePrice = 0.0, sellingPrice = 1.0, taxRate = 0.0,
            minStock = 0, status = "ACTIVE", createdAt = null, updatedAt = null,
            genericName = generic, unitsJson = packs.toPackJson()
        )

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), BebshaDatabase::class.java)
            .allowMainThreadQueries().build()
        productDao = database.productDao()
        runBlocking {
            productDao.upsertProducts(
                listOf(
                    product("p1", "Napa", "Paracetamol", listOf(ProductPack("বক্স", 100, "BOX-NAPA"))),
                    product("p2", "Ace", "Paracetamol"),
                    product("p3", "Seclo", "Omeprazole"),
                    product("p4", "Napa Other Shop", "Paracetamol", org = "org-2")
                )
            )
        }
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `search by generic name finds every brand of the same tenant`() = runBlocking {
        val names = productDao.searchProductsFlow("org-1", "paracetamol").first().map { it.name }
        assertEquals(listOf("Ace", "Napa"), names)
    }

    @Test
    fun `search by a pack barcode finds its product`() = runBlocking {
        val names = productDao.searchProductsFlow("org-1", "BOX-NAPA").first().map { it.name }
        assertEquals(listOf("Napa"), names)
    }
}
