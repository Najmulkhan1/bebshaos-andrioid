package com.bebshaos.app.ui.inventory

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.InventoryItem
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.SalesRepository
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
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InventoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val masterDataRepository: MasterDataRepository = mockk(relaxed = true)
    private val salesRepository: SalesRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    private val sampleBranch = Branch(
        id = "550e8400-e29b-41d4-a716-446655440000",
        organizationId = "org-1",
        name = "Main Branch",
        code = "MB",
        isDefault = true
    )

    private val sampleProduct = Product(
        id = "prod-uuid-1",
        organizationId = "org-1",
        categoryId = "cat-1",
        categoryName = "Pharmacy",
        name = "Betamenson-N cream",
        sku = "SKU-284387",
        barcode = "8940001284387",
        brand = null,
        unit = "pcs",
        purchasePrice = 20.0,
        sellingPrice = 25.0,
        taxRate = 0.0,
        minStock = 5,
        status = "ACTIVE"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        coEvery { salesRepository.getBranches("org-1") } returns Result.success(listOf(sampleBranch))
        coEvery { masterDataRepository.observeProducts("org-1") } returns flowOf(listOf(sampleProduct))
        coEvery { masterDataRepository.observeCategories("org-1") } returns flowOf(emptyList())
        coEvery { masterDataRepository.getInventory(eq("org-1"), any(), any()) } returns Result.success(emptyList())
        coEvery { masterDataRepository.getInventoryMovements(eq("org-1"), any(), any(), any()) } returns Result.success(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when product has no remote inventory record, initial quantity is 0 and branchId is valid branch UUID`() = runTest {
        val viewModel = InventoryViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.items.size)
        val item = state.items.first()

        // Real data: 0.0, NOT 25.0 or 15.0 (minStock * 3)
        assertEquals(0.0, item.quantity, 0.001)
        assertEquals(sampleBranch.id, item.branchId)
        assertNotEquals("main", item.branchId)
        assertEquals(sampleBranch.name, item.branchName)
    }

    @Test
    fun `stockIn resolves branch UUID and triggers repository successfully`() = runTest {
        coEvery {
            masterDataRepository.stockIn(
                organizationId = "org-1",
                productId = "prod-uuid-1",
                branchId = sampleBranch.id,
                quantity = 15.0,
                note = "Quick restock"
            )
        } returns Result.success(Unit)

        val viewModel = InventoryViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        viewModel.stockIn("prod-uuid-1", sampleBranch.id, 15.0, "Quick restock")
        advanceUntilIdle()

        coVerify {
            masterDataRepository.stockIn(
                organizationId = "org-1",
                productId = "prod-uuid-1",
                branchId = sampleBranch.id,
                quantity = 15.0,
                note = "Quick restock"
            )
        }
        assertEquals("স্টক সফলভাবে যোগ করা হয়েছে", viewModel.uiState.value.successMessage)
    }

    @Test
    fun `adjustStock resolves branch UUID and triggers repository successfully`() = runTest {
        coEvery {
            masterDataRepository.adjustInventory(
                organizationId = "org-1",
                productId = "prod-uuid-1",
                branchId = sampleBranch.id,
                quantity = 50.0,
                reason = "Manual Inventory Audit"
            )
        } returns Result.success(Unit)

        val viewModel = InventoryViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        viewModel.adjustStock("prod-uuid-1", sampleBranch.id, 50.0, "Manual Inventory Audit")
        advanceUntilIdle()

        coVerify {
            masterDataRepository.adjustInventory(
                organizationId = "org-1",
                productId = "prod-uuid-1",
                branchId = sampleBranch.id,
                quantity = 50.0,
                reason = "Manual Inventory Audit"
            )
        }
        assertEquals("স্টক সফলভাবে আপডেট করা হয়েছে", viewModel.uiState.value.successMessage)
    }

    @Test
    fun `when remote inventory exists, real remote quantity is preserved`() = runTest {
        val remoteItem = InventoryItem(
            id = "inv-real-1",
            productId = "prod-uuid-1",
            productName = "Betamenson-N cream",
            sku = "SKU-284387",
            barcode = "8940001284387",
            branchId = sampleBranch.id,
            branchName = sampleBranch.name,
            quantity = 42.0,
            unit = "pcs",
            minStock = 5,
            sellingPrice = 25.0
        )
        coEvery { masterDataRepository.getInventory(eq("org-1"), any(), any()) } returns Result.success(listOf(remoteItem))

        val viewModel = InventoryViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.items.size)
        assertEquals(42.0, state.items.first().quantity, 0.001)
        assertEquals(42.0, state.totalStockQuantity, 0.001)
        assertEquals(1, state.inStockCount)
        assertEquals(0, state.outOfStockCount)
    }
}
