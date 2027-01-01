package com.bebshaos.app.ui.product

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.mapper.toDomain
import com.bebshaos.app.data.mapper.toEntity
import com.bebshaos.app.data.remote.dto.CreateProductRequestDto
import com.bebshaos.app.data.remote.dto.ProductDto
import com.bebshaos.app.domain.model.ProductWholesaleChange
import com.bebshaos.app.domain.repository.MasterDataRepository
import io.mockk.MockKMatcherScope
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductWholesaleFormTest {

    private val repo: MasterDataRepository = mockk(relaxed = true)
    private val storage: SecureStorage = mockk(relaxed = true)
    private val saved = ProductDto(id = "p1", name = "Rice", purchasePrice = 80.0, sellingPrice = 100.0, wholesalePrice = 90.5)
        .toEntity("org-1").toDomain()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { storage.getActiveOrganizationId() } returns "org-1"
        every { repo.observeProducts("org-1", any(), any()) } returns flowOf(emptyList())
        every { repo.observeCategories("org-1", any()) } returns flowOf(emptyList())
        coEvery { repo.refreshProducts(any()) } returns Result.success(Unit)
        coEvery { repo.getInventory(any(), any(), any()) } returns Result.success(emptyList())
        coEvery { create { any() } } returns Result.success(saved)
        coEvery { update { any() } } returns Result.success(saved)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private suspend fun MockKMatcherScope.create(change: MockKMatcherScope.() -> ProductWholesaleChange?) = repo.createProduct(
        any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), change()
    )

    private suspend fun MockKMatcherScope.update(change: MockKMatcherScope.() -> ProductWholesaleChange?) = repo.updateProduct(
        any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), change()
    )

    private fun wholesaleShop(on: Boolean) = every { storage.isActiveOrganizationWholesale() } returns on

    @Test
    fun `a wholesale shop saves the wholesale price`() {
        wholesaleShop(true)
        val vm = ProductViewModel(repo, storage)
        vm.showAddProductDialog()
        vm.onProductFieldChanged(name = "Rice", sellingPrice = "100", wholesalePrice = "৯০.৫")
        vm.saveProduct()
        coVerify { create { ProductWholesaleChange(90.5) } }
    }

    @Test
    fun `clearing the field removes the price`() {
        wholesaleShop(true)
        val vm = ProductViewModel(repo, storage)
        vm.showEditProductDialog(saved)
        assertEquals("90.5", vm.uiState.value.newProductWholesalePrice)
        vm.onProductFieldChanged(wholesalePrice = "")
        vm.saveProduct()
        coVerify { update { ProductWholesaleChange(null) } }
    }

    @Test
    fun `a wrong number is refused`() {
        wholesaleShop(true)
        val vm = ProductViewModel(repo, storage)
        vm.showAddProductDialog()
        vm.onProductFieldChanged(name = "Rice", wholesalePrice = "9o")
        vm.saveProduct()
        assertNotNull(vm.uiState.value.errorMessage)
        coVerify(exactly = 0) { create { any() } }
    }

    @Test
    fun `other shops don't see it and leave it alone`() {
        wholesaleShop(false)
        val vm = ProductViewModel(repo, storage)
        vm.showEditProductDialog(saved.copy(wholesalePrice = null))
        assertFalse(vm.uiState.value.showWholesalePrice)
        vm.saveProduct()
        coVerify { update { null } }
    }

    @Test
    fun `the request leaves the price out unless it changes`() {
        val json = Json { encodeDefaults = true }
        assertFalse(json.encodeToString(CreateProductRequestDto(name = "Rice")).contains("wholesalePrice"))
        assertTrue(json.encodeToString(CreateProductRequestDto(name = "Rice", wholesalePrice = JsonNull)).contains("\"wholesalePrice\":null"))
    }
}
