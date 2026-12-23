package com.bebshaos.app.ui.product

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.repository.MasterDataRepository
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
class ProductBarcodeAddTest {

    private val testDispatcher = StandardTestDispatcher()
    private val masterDataRepository: MasterDataRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-test-1"
        every { masterDataRepository.observeProducts("org-test-1") } returns flowOf(emptyList())
        every { masterDataRepository.observeCategories("org-test-1") } returns flowOf(emptyList())
        coEvery { masterDataRepository.refreshProducts(any()) } returns Result.success(Unit)
        coEvery { masterDataRepository.getInventory(any(), any(), any()) } returns Result.success(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `showAddProductDialog with barcode sets initial barcode and auto-generates SKU`() = runTest {
        val viewModel = ProductViewModel(masterDataRepository, secureStorage)
        advanceUntilIdle()

        val scannedBarcode = "890123456789"
        viewModel.showAddProductDialog(initialBarcode = scannedBarcode)

        val state = viewModel.uiState.value
        assertTrue(state.isAddProductDialogVisible)
        assertEquals(scannedBarcode, state.newProductBarcode)
        assertEquals("SKU-456789", state.newProductSku)
    }

    @Test
    fun `onProductFieldChanged updates barcode field`() = runTest {
        val viewModel = ProductViewModel(masterDataRepository, secureStorage)
        advanceUntilIdle()

        viewModel.showAddProductDialog()
        viewModel.onProductFieldChanged(barcode = "11223344")

        assertEquals("11223344", viewModel.uiState.value.newProductBarcode)
    }

    @Test
    fun `saveProduct saves product with scanned barcode to repository`() = runTest {
        val createdProduct = Product(
            id = "p-1",
            organizationId = "org-test-1",
            categoryId = null,
            categoryName = null,
            name = "Test Scanned Item",
            sku = "SKU-998877",
            barcode = "998877665544",
            brand = null,
            unit = "pcs",
            purchasePrice = 100.0,
            sellingPrice = 150.0,
            taxRate = 0.0,
            minStock = 5,
            status = "active"
        )
        coEvery {
            masterDataRepository.createProduct(
                organizationId = "org-test-1",
                name = "Test Scanned Item",
                sku = "SKU-998877",
                barcode = "998877665544",
                categoryId = null,
                purchasePrice = 100.0,
                sellingPrice = 150.0,
                minStock = 5,
                unit = "pcs"
            )
        } returns Result.success(createdProduct)

        val viewModel = ProductViewModel(masterDataRepository, secureStorage)
        advanceUntilIdle()

        viewModel.showAddProductDialog(initialBarcode = "998877665544")
        viewModel.onProductFieldChanged(
            name = "Test Scanned Item",
            sellingPrice = "150",
            purchasePrice = "100",
            minStock = "5",
            sku = "SKU-998877"
        )
        viewModel.saveProduct()
        advanceUntilIdle()

        coVerify {
            masterDataRepository.createProduct(
                organizationId = "org-test-1",
                name = "Test Scanned Item",
                sku = "SKU-998877",
                barcode = "998877665544",
                categoryId = null,
                purchasePrice = 100.0,
                sellingPrice = 150.0,
                minStock = 5,
                unit = "pcs"
            )
        }
    }
}
