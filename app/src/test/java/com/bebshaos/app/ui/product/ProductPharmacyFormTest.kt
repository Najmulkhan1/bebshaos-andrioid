package com.bebshaos.app.ui.product

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.ProductPack
import com.bebshaos.app.domain.model.ProductPharmacyFields
import com.bebshaos.app.domain.repository.MasterDataRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProductPharmacyFormTest {

    private val testDispatcher = StandardTestDispatcher()
    private val repo: MasterDataRepository = mockk(relaxed = true)
    private val storage: SecureStorage = mockk(relaxed = true)

    private val saved = Product(
        id = "p1", organizationId = "org-1", categoryId = null, categoryName = null, name = "Napa",
        sku = null, barcode = null, brand = null, unit = "pcs", purchasePrice = 2.0, sellingPrice = 2.5,
        taxRate = 0.0, minStock = 0, status = "ACTIVE"
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { storage.getActiveOrganizationId() } returns "org-1"
        every { repo.observeProducts("org-1", any(), any()) } returns flowOf(emptyList())
        every { repo.observeCategories("org-1", any()) } returns flowOf(emptyList())
        coEvery { repo.refreshProducts(any()) } returns Result.success(Unit)
        coEvery { repo.getInventory(any(), any(), any()) } returns Result.success(emptyList())
        coEvery { repo.createProduct(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns Result.success(saved)
        coEvery { repo.updateProduct(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) } returns Result.success(saved)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun pharmacy(isPharmacy: Boolean) {
        every { storage.getActiveOrganizationBusinessType() } returns if (isPharmacy) "PHARMACY" else "RETAIL"
        every { storage.isActiveOrganizationPharmacy() } returns isPharmacy
    }

    @Test
    fun `pharmacy saves medicine, shelf and packs`() = runTest {
        pharmacy(true)
        val vm = ProductViewModel(repo, storage)
        advanceUntilIdle()
        vm.showAddProductDialog()
        assertTrue(vm.uiState.value.pharmacyForm.trackBatch)
        vm.onProductFieldChanged(name = "Napa", sellingPrice = "2.5")
        vm.onPharmacyFormChanged {
            it.copy(
                genericName = " Paracetamol ", strength = "500mg", dosageForm = "TABLET", requiresPrescription = true,
                rack = "A", shelfRow = "3",
                packs = listOf(PackRow("বক্স", "100", "BOX-1"), PackRow("পাতা", "10"))
            )
        }
        vm.saveProduct()
        advanceUntilIdle()

        val fields = slot<ProductPharmacyFields>()
        coVerify { repo.createProduct(any(), "Napa", any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), capture(fields)) }
        assertEquals("Paracetamol", fields.captured.genericName)
        assertEquals("A", fields.captured.rack)
        assertTrue(fields.captured.requiresPrescription)
        assertEquals(listOf(ProductPack("পাতা", 10), ProductPack("বক্স", 100, "BOX-1")), fields.captured.units)
    }

    @Test
    fun `bad pack is refused before saving`() = runTest {
        pharmacy(true)
        val vm = ProductViewModel(repo, storage)
        advanceUntilIdle()
        vm.showAddProductDialog()
        vm.onProductFieldChanged(name = "Napa")
        vm.onPharmacyFormChanged { it.copy(packs = listOf(PackRow("পাতা", "1"))) }
        vm.saveProduct()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.errorMessage!!.contains("পাতা"))
        coVerify(exactly = 0) { repo.createProduct(any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun `duplicate pack sizes are refused`() = runTest {
        pharmacy(true)
        val vm = ProductViewModel(repo, storage)
        advanceUntilIdle()
        vm.showAddProductDialog()
        vm.onProductFieldChanged(name = "Napa")
        vm.onPharmacyFormChanged { it.copy(packs = listOf(PackRow("পাতা", "10"), PackRow("স্ট্রিপ", "10"))) }
        vm.saveProduct()
        advanceUntilIdle()

        assertEquals("একই সংখ্যার দুটি প্যাক দেওয়া যাবে না।", vm.uiState.value.errorMessage)
    }

    @Test
    fun `other business types leave pharmacy fields alone on edit`() = runTest {
        pharmacy(false)
        val vm = ProductViewModel(repo, storage)
        advanceUntilIdle()
        vm.showEditProductDialog(saved)
        assertFalse(vm.uiState.value.showPharmacySection)
        vm.saveProduct()
        advanceUntilIdle()

        coVerify { repo.updateProduct(any(), "p1", any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), isNull()) }
    }

    @Test
    fun `a product with a shelf location shows the section even outside a pharmacy`() = runTest {
        pharmacy(false)
        val vm = ProductViewModel(repo, storage)
        advanceUntilIdle()
        vm.showEditProductDialog(saved.copy(rack = "B"))
        assertTrue(vm.uiState.value.showPharmacySection)
        assertNull(vm.uiState.value.errorMessage)
    }
}
