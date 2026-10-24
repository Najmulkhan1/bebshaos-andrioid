package com.bebshaos.app.ui.purchase

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.PurchaseRecord
import com.bebshaos.app.domain.model.Supplier
import com.bebshaos.app.domain.repository.FinanceRepository
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.SalesRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class PurchaseViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val financeRepository: FinanceRepository = mockk(relaxed = true)
    private val masterDataRepository: MasterDataRepository = mockk(relaxed = true)
    private val salesRepository: SalesRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    private val sampleBranch = Branch(
        id = "branch-1",
        organizationId = "org-1",
        name = "Main Branch",
        code = "MB",
        isDefault = true
    )

    private val sampleProduct = Product(
        id = "prod-1",
        organizationId = "org-1",
        categoryId = "cat-1",
        categoryName = "Beverage",
        name = "Tea Bags",
        sku = "TEA-1",
        barcode = null,
        brand = null,
        unit = "box",
        purchasePrice = 80.0,
        sellingPrice = 100.0,
        taxRate = 0.0,
        minStock = 5,
        status = "ACTIVE"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        coEvery { salesRepository.getBranches("org-1") } returns Result.success(listOf(sampleBranch))
        coEvery { financeRepository.getSuppliers("org-1") } returns Result.success(emptyList())
        every { masterDataRepository.observeProducts("org-1") } returns kotlinx.coroutines.flow.flowOf(listOf(sampleProduct))
        coEvery { financeRepository.getPurchases("org-1") } returns Result.success(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `calculates decimal monetary totals accurately`() = runTest {
        val viewModel = PurchaseViewModel(
            financeRepository, masterDataRepository, salesRepository, secureStorage
        )
        advanceUntilIdle()

        viewModel.showCreatePurchaseDialog()
        viewModel.addProductItem(sampleProduct, quantity = 5.0, unitCost = 80.0) // 400.00
        viewModel.onDiscountChanged("20.00") // -20.00
        viewModel.onFreightChanged("50.00") // +50.00
        viewModel.onTaxChanged("10.00") // +10.00

        val state = viewModel.uiState.value
        assertEquals(BigDecimal("400.00"), state.subtotal)
        // Grand total: 400 - 20 + 10 + 50 = 440.00
        assertEquals(BigDecimal("440.00"), state.grandTotal)
    }

    @Test
    fun `submitPurchase creates record and triggers product master data refresh`() = runTest {
        val viewModel = PurchaseViewModel(
            financeRepository, masterDataRepository, salesRepository, secureStorage
        )
        advanceUntilIdle()

        val createdPurchase = PurchaseRecord(
            id = "pur-1",
            purchaseNumber = "PUR-000001",
            branchId = "branch-1",
            branchName = "Main Branch",
            supplierId = null,
            supplierName = null,
            status = "COMPLETED",
            subtotal = BigDecimal("400.00"),
            discount = BigDecimal.ZERO,
            tax = BigDecimal.ZERO,
            freight = BigDecimal.ZERO,
            total = BigDecimal("400.00"),
            note = null,
            createdAt = "2026-10-11T12:00:00Z"
        )

        coEvery {
            financeRepository.createPurchase(any(), any(), any(), any(), any(), any(), any(), any(), any())
        } returns Result.success(createdPurchase)

        viewModel.showCreatePurchaseDialog()
        viewModel.addProductItem(sampleProduct, quantity = 5.0, unitCost = 80.0)
        viewModel.submitPurchase()

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isCreatePurchaseDialogVisible)
        assertNotNull(state.purchaseSuccessMessage)
        assertTrue(state.purchaseSuccessMessage!!.contains("PUR-000001"))

        // Assert product inventory refreshed
        coVerify(exactly = 1) { masterDataRepository.refreshProducts("org-1") }
    }
}
