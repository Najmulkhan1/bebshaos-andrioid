package com.bebshaos.app.data.repository

import com.bebshaos.app.data.remote.api.SalesApiService
import com.bebshaos.app.data.remote.dto.SaleBranchDto
import com.bebshaos.app.data.remote.dto.SaleCustomerDto
import com.bebshaos.app.data.remote.dto.SaleDto
import com.bebshaos.app.data.remote.dto.SaleItemDto
import com.bebshaos.app.data.remote.dto.SaleItemProductDto
import com.bebshaos.app.domain.model.CartItem
import com.bebshaos.app.domain.model.PaymentOption
import com.bebshaos.app.domain.model.PosCart
import com.bebshaos.app.domain.model.Product
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.math.BigDecimal

class SalesRepositoryTest {

    private val salesApiService: SalesApiService = mockk()
    private lateinit var repository: SalesRepositoryImpl

    private val sampleSaleDto = SaleDto(
        id = "sale-999",
        organizationId = "org-1",
        branchId = "branch-1",
        saleNumber = "SAL-00999",
        invoiceNumber = "INV-999",
        customerId = "cust-1",
        status = "COMPLETED",
        subtotal = 200.0,
        discountAmount = 0.0,
        taxAmount = 0.0,
        totalAmount = 200.0,
        paidAmount = 200.0,
        items = listOf(
            SaleItemDto(
                id = "item-1",
                productId = "prod-1",
                quantity = 2.0,
                unitPrice = 100.0,
                lineTotal = 200.0,
                product = SaleItemProductDto(
                    id = "prod-1",
                    name = "Product 1",
                    sku = "SKU-1",
                    unit = "PCS"
                )
            )
        ),
        branch = SaleBranchDto(id = "branch-1", name = "Main Branch"),
        customer = SaleCustomerDto(id = "cust-1", name = "Karim")
    )

    @Before
    fun setup() {
        repository = SalesRepositoryImpl(salesApiService)
    }

    @Test
    fun `successful sale submission returns mapped SaleRecord`() = runTest {
        coEvery { salesApiService.createSale("org-1", any()) } returns Response.success(
            com.bebshaos.app.data.remote.dto.SaleEnvelopeDto(data = sampleSaleDto)
        )

        val product = Product(
            id = "prod-1",
            organizationId = "org-1",
            categoryId = "cat-1",
            categoryName = "General",
            name = "Product 1",
            sku = "SKU-1",
            barcode = "111",
            brand = "Brand",
            unit = "PCS",
            purchasePrice = 60.0,
            sellingPrice = 100.0,
            taxRate = 0.0,
            minStock = 1,
            status = "ACTIVE"
        )
        val cart = PosCart(
            items = listOf(CartItem(product = product, quantity = 2, unitPrice = BigDecimal("100.00"))),
            paymentOption = PaymentOption.CASH,
            customPaidAmount = BigDecimal("200.00")
        )

        val loose = cart.copy(items = listOf(CartItem(product.copy(unit = "KG"), BigDecimal("1.333"), BigDecimal("85.50"))), customPaidAmount = null)
        repository.submitSale("org-1", "branch-1", loose, "idem-key-loose")
        io.mockk.coVerify {
            salesApiService.createSale("org-1", match { it.items.single().quantity == 1.333 && it.paidAmount == null })
        }

        val result = repository.submitSale("org-1", "branch-1", cart, "idem-key-123")

        assertTrue(result.isSuccess)
        val sale = result.getOrNull()!!
        assertEquals("sale-999", sale.id)
        assertEquals("INV-999", sale.invoiceNumber)
        assertEquals(BigDecimal("200.00"), sale.totalAmount)
        assertEquals("Karim", sale.customerName)
    }

    @Test
    fun `insufficient stock error from backend is captured accurately`() = runTest {
        val errorJson = """{"message":"Insufficient stock for Product 1. Available: 0"}"""
        val errorBody = errorJson.toResponseBody("application/json".toMediaType())

        coEvery { salesApiService.createSale("org-1", any()) } returns Response.error(409, errorBody)

        val cart = PosCart()
        val result = repository.submitSale("org-1", "branch-1", cart, "idem-key-123")

        assertTrue(result.isFailure)
        val errorMsg = result.exceptionOrNull()?.message
        assertTrue(errorMsg!!.contains("Insufficient stock"))
    }

    @Test
    fun `getSales returns mapped list of SaleRecords`() = runTest {
        val pageEnvelope = com.bebshaos.app.data.remote.dto.SalesPageEnvelope(
            success = true,
            data = listOf(sampleSaleDto)
        )
        coEvery { salesApiService.getSales("org-1", any(), any(), any(), any(), any()) } returns Response.success(pageEnvelope)

        val result = repository.getSales("org-1")

        assertTrue(result.isSuccess)
        val list = result.getOrNull()!!
        assertEquals(1, list.size)
        assertEquals("SAL-00999", list[0].saleNumber)
        assertEquals(BigDecimal("200.00"), list[0].totalAmount)
    }

    @Test
    fun `createBranch successfully posts and returns mapped branch`() = runTest {
        val branchDto = com.bebshaos.app.data.remote.dto.BranchDto(
            id = "branch-new",
            organizationId = "org-1",
            name = "Mirpur Branch",
            code = "MIR-01",
            isDefault = true
        )
        val responseEnvelope = com.bebshaos.app.data.remote.dto.BranchEnvelopeDto(
            success = true,
            data = branchDto
        )
        coEvery { salesApiService.createBranch("org-1", any()) } returns Response.success(responseEnvelope)

        val result = repository.createBranch(
            organizationId = "org-1",
            name = "Mirpur Branch",
            code = "MIR-01",
            isDefault = true
        )

        assertTrue(result.isSuccess)
        val branch = result.getOrNull()!!
        assertEquals("branch-new", branch.id)
        assertEquals("Mirpur Branch", branch.name)
        assertEquals("MIR-01", branch.code)
        assertTrue(branch.isDefault)
    }

    @Test
    fun `offline sale submission enqueues to sync queue and returns offline SaleRecord`() = runTest {
        val syncQueueDao: com.bebshaos.app.data.local.dao.SyncQueueDao = mockk(relaxed = true)
        val offlineRepo = SalesRepositoryImpl(
            salesApiService = salesApiService,
            syncQueueDao = syncQueueDao
        )

        coEvery { salesApiService.createSale("org-1", any()) } throws java.net.UnknownHostException("Unable to resolve host")

        val product = Product(
            id = "prod-1",
            organizationId = "org-1",
            categoryId = "cat-1",
            categoryName = "General",
            name = "Product 1",
            sku = "SKU-1",
            barcode = "111",
            brand = "Brand",
            unit = "PCS",
            purchasePrice = 60.0,
            sellingPrice = 100.0,
            taxRate = 0.0,
            minStock = 1,
            status = "ACTIVE"
        )
        val cart = PosCart(
            items = listOf(CartItem(product = product, quantity = 2, unitPrice = BigDecimal("100.00"))),
            paymentOption = PaymentOption.CASH,
            customPaidAmount = BigDecimal("200.00")
        )

        val result = offlineRepo.submitSale("org-1", "branch-1", cart, "offline-client-id-123")

        assertTrue(result.isSuccess)
        val sale = result.getOrNull()!!
        assertTrue(sale.id.startsWith("sale_offline_"))
        assertTrue(sale.saleNumber.startsWith("OFFLINE-"))
        assertEquals(BigDecimal("200.00"), sale.totalAmount)
        io.mockk.coVerify { syncQueueDao.insertOperation(any()) }
    }
}

