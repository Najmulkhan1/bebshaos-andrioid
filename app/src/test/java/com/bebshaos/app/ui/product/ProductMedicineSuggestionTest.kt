package com.bebshaos.app.ui.product

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.CatalogMedicine
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.util.PharmacyText
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
class ProductMedicineSuggestionTest {

    private val repo: MasterDataRepository = mockk(relaxed = true)
    private val storage: SecureStorage = mockk(relaxed = true)
    private val napa = CatalogMedicine("Napa", "Paracetamol", "500 mg", "TABLET", "Tablet", "Beximco Pharmaceuticals Ltd.")

    @Before
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        every { storage.getActiveOrganizationId() } returns "org-1"
        every { storage.isActiveOrganizationPharmacy() } returns true
        every { repo.observeProducts("org-1", any(), any()) } returns flowOf(emptyList())
        every { repo.observeCategories("org-1", any()) } returns flowOf(emptyList())
        coEvery { repo.refreshProducts(any()) } returns Result.success(Unit)
        coEvery { repo.getInventory(any(), any(), any()) } returns Result.success(emptyList())
        coEvery { repo.searchMedicines(any()) } returns Result.success(listOf(napa))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = ProductViewModel(repo, storage).apply { showAddProductDialog() }

    @Test
    fun `typing searches once it stops, with the last text`() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onProductNameTyped("na")
        advanceTimeBy(100)
        vm.onProductNameTyped("nap ")
        advanceUntilIdle()

        assertEquals("nap ", vm.uiState.value.newProductName)
        assertEquals(listOf(napa), vm.uiState.value.medicineSuggestions)
        coVerify(exactly = 1) { repo.searchMedicines(any()) }
        coVerify { repo.searchMedicines("nap") }
    }

    @Test
    fun `picking fills the medicine and leaves price, shelf and batch tracking`() = runTest {
        val vm = viewModel()
        vm.onProductFieldChanged(sellingPrice = "1.2")
        vm.onPharmacyFormChanged { it.copy(rack = "A") }
        vm.onProductNameTyped("napa")
        advanceUntilIdle()
        vm.onMedicinePicked(napa)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("Napa 500 mg", state.newProductName)
        assertEquals("Beximco Pharmaceuticals Ltd.", state.newProductBrand)
        assertEquals("1.2", state.newProductSellingPrice)
        assertEquals(
            PharmacyForm(trackBatch = true, genericName = "Paracetamol", strength = "500 mg", dosageForm = "TABLET", rack = "A"),
            state.pharmacyForm
        )
        assertTrue(state.medicineSuggestions.isEmpty())
    }

    @Test
    fun `offline shows no list and no error`() = runTest {
        coEvery { repo.searchMedicines(any()) } returns Result.failure(IOException("offline"))
        val vm = viewModel()
        vm.onProductNameTyped("napa")
        advanceUntilIdle()

        assertEquals("napa", vm.uiState.value.newProductName)
        assertTrue(vm.uiState.value.medicineSuggestions.isEmpty())
        assertEquals(null, vm.uiState.value.errorMessage)
    }

    @Test
    fun `short text, other shops and a closed form never search`() = runTest {
        val vm = viewModel()
        vm.onProductNameTyped("n")
        advanceUntilIdle()
        vm.onProductNameTyped("napa")
        vm.dismissAddProductDialog()
        advanceUntilIdle()
        every { storage.isActiveOrganizationPharmacy() } returns false
        vm.showAddProductDialog()
        vm.onProductNameTyped("napa")
        advanceUntilIdle()

        coVerify(exactly = 0) { repo.searchMedicines(any()) }
    }

    @Test
    fun `combined or missing strength stays out of the name`() {
        assertEquals("Napa Extra", PharmacyText.catalogProductName(napa.copy(name = "Napa Extra", strength = "500 mg+65 mg")))
        assertEquals("Napa", PharmacyText.catalogProductName(napa.copy(strength = null)))
        assertEquals("Tablet · Beximco Pharmaceuticals Ltd.", PharmacyText.catalogMedicineLine(napa.copy(genericName = null)))
    }
}
