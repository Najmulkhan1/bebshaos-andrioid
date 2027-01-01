package com.bebshaos.app.ui.pos

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.model.PaymentOption
import com.bebshaos.app.domain.model.Product
import com.bebshaos.app.domain.model.SaleRecord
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class PosViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val salesRepository: SalesRepository = mockk(relaxed = true)
    private val masterDataRepository: MasterDataRepository = mockk(relaxed = true)
    private val secureStorage: SecureStorage = mockk(relaxed = true)

    private val sampleBranch = Branch(
        id = "branch-1",
        organizationId = "org-1",
        name = "Main Branch",
        code = "MB",
        isDefault = true
    )

    private val sampleProduct = Product(
        id = "p-1",
        organizationId = "org-1",
        categoryId = "cat-1",
        categoryName = "Food",
        name = "Sugar 1kg",
        sku = "SUGAR-1",
        barcode = "890123",
        brand = "Fresh",
        unit = "KG",
        purchasePrice = 110.0,
        sellingPrice = 130.0,
        taxRate = 0.0,
        minStock = 2,
        status = "ACTIVE"
    )

    private val sampleCustomer = Customer(
        id = "cust-1",
        organizationId = "org-1",
        branchId = "branch-1",
        customerCode = "C-001",
        name = "Hasan Mahmud",
        avatar = null,
        phone = "01811223344",
        alternatePhone = null,
        email = null,
        address = null,
        openingBalance = 0.0,
        creditLimit = 5000.0,
        notes = null,
        status = "ACTIVE"
    )

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        coEvery { salesRepository.getBranches("org-1") } returns Result.success(listOf(sampleBranch))
        coEvery { masterDataRepository.observeProducts("org-1", any()) } returns flowOf(listOf(sampleProduct))
        coEvery { masterDataRepository.observeCustomers("org-1") } returns flowOf(listOf(sampleCustomer))
        coEvery { masterDataRepository.getInventory("org-1", any()) } returns Result.success(emptyList())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initialization loads branches and sets default branch`() = runTest(testDispatcher) {
        val viewModel = PosViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.branches.size)
        assertEquals("branch-1", state.selectedBranch?.id)
    }

    @Test
    fun `adding products updates cart and calculates correct subtotal`() = runTest(testDispatcher) {
        val viewModel = PosViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        viewModel.addProductToCart(sampleProduct)
        viewModel.addProductToCart(sampleProduct)

        val state = viewModel.uiState.value
        assertEquals(1, state.cart.items.size)
        assertEquals(BigDecimal(2), state.cart.items.first().quantity)
        assertEquals(BigDecimal("260.00"), state.cart.subtotal)
        assertEquals(BigDecimal("260.00"), state.cart.grandTotal)
    }

    @Test
    fun `a loose quantity is charged by weight and counts as one item`() = runTest(testDispatcher) {
        val viewModel = PosViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        viewModel.addProductToCart(sampleProduct)
        viewModel.updateItemQuantity("p-1", BigDecimal("0.25"))
        assertEquals(BigDecimal("32.50"), viewModel.uiState.value.cart.grandTotal)

        viewModel.addProductToCart(sampleProduct)
        assertEquals(BigDecimal("162.50"), viewModel.uiState.value.cart.grandTotal)
        assertEquals(1, viewModel.uiState.value.cart.itemCount)

        viewModel.updateItemQuantity("p-1", BigDecimal.ZERO)
        assertTrue(viewModel.uiState.value.cart.items.isEmpty())
    }

    @Test
    fun `one tap takes the rest when less than one kg is left`() = runTest(testDispatcher) {
        coEvery { masterDataRepository.getInventory("org-1", any()) } returns Result.success(
            listOf(mockk(relaxed = true) { every { productId } returns "p-1"; every { quantity } returns 0.4 })
        )
        val viewModel = PosViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        viewModel.addProductToCart(sampleProduct)
        assertEquals(0, BigDecimal("0.4").compareTo(viewModel.uiState.value.cart.items.single().quantity))
    }

    @Test
    fun `retains idempotency key on failure so retries reuse the same key`() = runTest(testDispatcher) {
        coEvery {
            salesRepository.submitSale(any(), any(), any(), any())
        } returns Result.failure(Exception("Network timeout"))

        val viewModel = PosViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        viewModel.addProductToCart(sampleProduct)

        // First attempt fails
        viewModel.submitCheckout()
        advanceUntilIdle()

        val firstFailedState = viewModel.uiState.value
        assertFalse(firstFailedState.isSubmitting)
        assertNotNull(firstFailedState.submissionError)
        val initialIdempotencyKey = firstFailedState.activeIdempotencyKey

        // Retry the checkout
        viewModel.submitCheckout()
        advanceUntilIdle()

        val secondFailedState = viewModel.uiState.value
        assertEquals("Idempotency key must be preserved across retries", initialIdempotencyKey, secondFailedState.activeIdempotencyKey)

        // Both calls should have passed the exact same idempotency key
        coVerify(exactly = 2) {
            salesRepository.submitSale("org-1", "branch-1", any(), eq(initialIdempotencyKey))
        }
    }

    @Test
    fun `successful checkout marks completed and clears cart`() = runTest(testDispatcher) {
        val sampleSaleRecord = SaleRecord(
            id = "sale-success-1",
            organizationId = "org-1",
            branchId = "branch-1",
            branchName = "Main Branch",
            customerId = null,
            customerName = null,
            customerPhone = null,
            saleNumber = "SAL-100",
            invoiceNumber = "INV-100",
            status = "COMPLETED",
            completedAt = "2026-10-11T12:00:00Z",
            subtotal = BigDecimal("130.00"),
            discountAmount = BigDecimal.ZERO,
            taxAmount = BigDecimal.ZERO,
            totalAmount = BigDecimal("130.00"),
            paidAmount = BigDecimal("130.00"),
            dueAmount = BigDecimal.ZERO,
            note = null,
            items = emptyList()
        )

        coEvery {
            salesRepository.submitSale(any(), any(), any(), any())
        } returns Result.success(sampleSaleRecord)

        val viewModel = PosViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        viewModel.addProductToCart(sampleProduct)
        viewModel.submitCheckout()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(sampleSaleRecord, state.completedSale)
        assertTrue(state.cart.items.isEmpty())
        assertFalse(state.isSubmitting)
        assertNull(state.submissionError)
    }

    @Test
    fun `requires customer for credit sale and blocks submission`() = runTest(testDispatcher) {
        val viewModel = PosViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()

        viewModel.addProductToCart(sampleProduct)
        viewModel.setPaymentOption(PaymentOption.CREDIT)
        // No customer selected
        viewModel.submitCheckout()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.submissionError)
        assertTrue(state.submissionError!!.contains("কাস্টমার সিলেক্ট করা আবশ্যক"))
        // No network call should have occurred
        coVerify(exactly = 0) {
            salesRepository.submitSale(any(), any(), any(), any())
        }
    }

    @Test
    fun `gold sells at the rate price and never for nothing`() = runTest {
        coEvery { salesRepository.getBranches(any()) } returns Result.success(listOf(sampleBranch))
        val viewModel = PosViewModel(masterDataRepository, salesRepository, secureStorage)
        advanceUntilIdle()
        val ring = sampleProduct.copy(
            id = "ring", sellingPrice = 0.0,
            metal = com.bebshaos.app.domain.model.ProductMetal("GOLD", "K22", 11.664)
        )
        viewModel.addProductToCart(ring)
        viewModel.submitCheckout()
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.submissionError)
        coVerify(exactly = 0) { salesRepository.submitSale(any(), any(), any(), any()) }

        viewModel.clearCart()
        val rates = listOf(com.bebshaos.app.domain.model.MetalRate("GOLD", "K22", "200000"))
        viewModel.addProductToCart(com.bebshaos.app.util.Jewellery.withPrice(ring, rates))
        assertEquals(BigDecimal("200000.00"), viewModel.uiState.value.cart.grandTotal)
    }

    @Test
    fun `opening the POS brings in products and customers`() = runTest {
        every { secureStorage.getActiveOrganizationId() } returns "org-1"
        coEvery { masterDataRepository.refreshProducts(any()) } returns Result.failure(java.io.IOException("offline"))
        coEvery { masterDataRepository.refreshCustomers(any()) } returns Result.success(Unit)
        val viewModel = PosViewModel(masterDataRepository, salesRepository, secureStorage)
        viewModel.refreshCatalog()
        advanceUntilIdle()
        coVerify(exactly = 1) { masterDataRepository.refreshProducts("org-1") }
        coVerify(exactly = 1) { masterDataRepository.refreshCustomers("org-1") }
        assertNull(viewModel.uiState.value.submissionError)
    }
}
