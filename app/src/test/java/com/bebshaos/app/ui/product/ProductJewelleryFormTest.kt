package com.bebshaos.app.ui.product

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.mapper.toDomain
import com.bebshaos.app.data.mapper.toEntity
import com.bebshaos.app.data.remote.dto.CreateProductRequestDto
import com.bebshaos.app.data.remote.dto.ProductDto
import com.bebshaos.app.domain.model.MetalRate
import com.bebshaos.app.domain.model.ProductMetal
import com.bebshaos.app.domain.model.ProductMetalChange
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.util.Jewellery
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductJewelleryFormTest {
    private val dispatcher = StandardTestDispatcher()
    private val repo: MasterDataRepository = mockk(relaxed = true)
    private val storage: SecureStorage = mockk(relaxed = true)
    private val ring = ProductMetal("GOLD", "K22", 3.159, "PER_GRAM", 500.0, 1500.0)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { storage.getActiveOrganizationId() } returns "org-1"
        every { repo.observeProducts("org-1", any(), any()) } returns flowOf(emptyList())
        every { repo.observeCategories("org-1", any()) } returns flowOf(emptyList())
        coEvery { repo.refreshProducts(any()) } returns Result.success(Unit)
        coEvery { repo.getInventory(any(), any(), any()) } returns Result.success(emptyList())
        coEvery { repo.createProduct(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns
            Result.success(ProductDto(id = "p1", name = "Ring").toEntity("org-1").toDomain())
    }

    @After fun tearDown() = Dispatchers.resetMain()

    private fun sent(change: ProductMetalChange?) = coVerify(exactly = 1) {
        repo.createProduct(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), change)
    }

    @Test
    fun `jewellery shop saves weight and making charge, and needs a weight`() = runTest {
        every { storage.isActiveOrganizationJewellery() } returns true
        val vm = ProductViewModel(repo, storage)
        vm.showAddProductDialog()
        vm.onProductFieldChanged(name = "Ring")
        vm.saveProduct()
        assertEquals("গহনার ওজন দিন।", vm.uiState.value.errorMessage)

        vm.onJewelleryFormChanged { it.copy(grams = "৩.১৫৯", makingCharge = "500", stonePrice = "1500") }
        vm.saveProduct()
        advanceUntilIdle()
        sent(ProductMetalChange(ring))
    }

    @Test
    fun `other shops don't touch gold details`() = runTest {
        every { storage.isActiveOrganizationJewellery() } returns false
        val vm = ProductViewModel(repo, storage)
        vm.showAddProductDialog()
        assertFalse(vm.uiState.value.showJewellerySection)
        vm.onProductFieldChanged(name = "Rice")
        vm.saveProduct()
        advanceUntilIdle()
        sent(null)
    }

    @Test
    fun `gold details are left out of a request unless set, also from the offline queue`() {
        for (json in listOf(Json, Json { encodeDefaults = true })) {
            fun keys(dto: CreateProductRequestDto) = json.parseToJsonElement(json.encodeToString(CreateProductRequestDto.serializer(), dto)).jsonObject
            assertFalse("metalType" in keys(CreateProductRequestDto(name = "Rice")))
            assertEquals(JsonNull, keys(CreateProductRequestDto(name = "Rice", metalType = JsonNull))["metalType"])
            assertEquals(JsonPrimitive("GOLD"), keys(CreateProductRequestDto(name = "Ring", metalType = JsonPrimitive("GOLD")))["metalType"])
        }
    }

    @Test
    fun `server product is priced from the rate, or keeps its own price without one`() {
        val json = """{"id":"p1","name":"Ring","sellingPrice":"0","metalType":"GOLD","metalPurity":"K22","weightGrams":"3.159","makingChargeType":"PER_GRAM","makingCharge":"500","stonePrice":"1500"}"""
        val product = Json { isLenient = true; ignoreUnknownKeys = true }
            .decodeFromString(ProductDto.serializer(), json).toEntity("org-1").toDomain()
        assertEquals(ring, product.metal)
        assertEquals(57246.17, Jewellery.withPrice(product, listOf(MetalRate("GOLD", "K22", "200000"))).currentPrice, 0.0)
        assertNull(Jewellery.withPrice(product, listOf(MetalRate("GOLD", "K21", "190000"))).metalPricing)
        assertNotNull(product)
    }
}
