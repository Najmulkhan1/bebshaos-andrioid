package com.bebshaos.app.ui.inventory

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.OperationsRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StockOperationsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val operations: OperationsRepository = mockk(relaxed = true)
    private val masterData: MasterDataRepository = mockk(relaxed = true)
    private val sales: SalesRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    private val product = Product(
        id = "p-1", organizationId = "org-1", categoryId = null, categoryName = null, name = "Tea",
        sku = "TEA", barcode = null, brand = null, unit = "pcs", purchasePrice = 1.0, sellingPrice = 2.0,
        taxRate = 0.0, minStock = 0, status = "ACTIVE"
    )
    private val main = Branch("b-1", "org-1", "Main", "M", true)
    private val second = Branch("b-2", "org-1", "Second", "S", false)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        coEvery { sales.getBranches("org-1") } returns Result.success(listOf(main, second))
        every { masterData.observeProducts("org-1") } returns flowOf(listOf(product))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun vm() = StockOperationsViewModel(operations, masterData, sales, secureStorage) { "key" }

    @Test
    fun `default branch is preselected and the same product merges`() = runTest {
        val vm = vm()
        advanceUntilIdle()
        assertEquals("b-1", vm.uiState.value.fromBranchId)

        vm.selectProduct("p-1"); vm.onQuantityChange("2"); vm.addLine()
        vm.selectProduct("p-1"); vm.onQuantityChange("1.5"); vm.addLine()

        assertEquals(1, vm.uiState.value.lines.size)
        assertEquals(3.5, vm.uiState.value.lines.single().quantity, 0.0)
    }

    @Test
    fun `transfer to the same branch is refused`() = runTest {
        val vm = vm()
        advanceUntilIdle()
        vm.selectMode(StockOperationMode.TRANSFER)
        vm.selectToBranch("b-1")
        vm.selectProduct("p-1"); vm.onQuantityChange("1"); vm.addLine()
        vm.submit()
        advanceUntilIdle()

        assertEquals("একই শাখায় ট্রান্সফার করা যায় না", vm.uiState.value.errorMessage)
        coVerify(exactly = 0) { operations.transferStock(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `transfer sends all lines in one call`() = runTest {
        coEvery { operations.transferStock("b-1", "b-2", mapOf("p-1" to 4.0), "", "key") } returns Result.success("t-1")
        val vm = vm()
        advanceUntilIdle()
        vm.selectMode(StockOperationMode.TRANSFER)
        vm.selectToBranch("b-2")
        vm.selectProduct("p-1"); vm.onQuantityChange("4"); vm.addLine()
        vm.submit()
        advanceUntilIdle()

        assertEquals("স্টক ট্রান্সফার হয়েছে", vm.uiState.value.message)
        assertTrue(vm.uiState.value.lines.isEmpty())
    }

    @Test
    fun `stock out failure keeps the line so the user can retry`() = runTest {
        coEvery { operations.stockOut("b-1", "p-1", 9.0, "", "key") } returns Result.failure(Exception("Insufficient stock"))
        val vm = vm()
        advanceUntilIdle()
        vm.selectProduct("p-1"); vm.onQuantityChange("9"); vm.addLine()
        vm.submit()
        advanceUntilIdle()

        assertEquals("Insufficient stock", vm.uiState.value.errorMessage)
        assertEquals(1, vm.uiState.value.lines.size)
    }

    @Test
    fun `adding without a valid quantity shows an error`() = runTest {
        val vm = vm()
        advanceUntilIdle()
        vm.selectProduct("p-1"); vm.onQuantityChange("-1"); vm.addLine()

        assertEquals("সঠিক পরিমাণ লিখুন", vm.uiState.value.errorMessage)
    }
}
