package com.bebshaos.app.data.repository

import com.bebshaos.app.data.local.dao.CustomerDao
import com.bebshaos.app.data.local.dao.ProductDao
import com.bebshaos.app.data.local.entity.ProductEntity
import com.bebshaos.app.data.remote.api.OperationsApiService
import com.bebshaos.app.data.remote.dto.CheckoutSessionDto
import com.bebshaos.app.data.remote.dto.CreateJournalEntryRequestDto
import com.bebshaos.app.data.remote.dto.CreateSaleReturnRequestDto
import com.bebshaos.app.data.remote.dto.DataEnvelope
import com.bebshaos.app.data.remote.dto.JournalEntryRefDto
import com.bebshaos.app.data.remote.dto.ManualInvoicePaymentRequestDto
import com.bebshaos.app.data.remote.dto.PlanRecordDto
import com.bebshaos.app.data.remote.dto.ProfitLossDto
import com.bebshaos.app.data.remote.dto.ProfitLossLineDto
import com.bebshaos.app.data.remote.dto.ProfitLossSectionDto
import com.bebshaos.app.data.remote.dto.SaleDetailDto
import com.bebshaos.app.data.remote.dto.SaleDetailItemDto
import com.bebshaos.app.data.remote.dto.SaleItemProductDto
import com.bebshaos.app.data.remote.dto.SaleReturnResultDto
import com.bebshaos.app.data.remote.dto.StockTransferRequestDto
import com.bebshaos.app.data.remote.dto.SubscriptionHolderDto
import com.bebshaos.app.data.remote.dto.SubscriptionRecordDto
import com.bebshaos.app.data.remote.dto.UsageMetricDto
import com.bebshaos.app.data.remote.dto.UsageSummaryDto
import com.bebshaos.app.domain.model.BillingCycle
import com.bebshaos.app.domain.model.JournalLineInput
import com.bebshaos.app.domain.model.ManualPaymentProvider
import com.bebshaos.app.domain.model.ReturnSettlement
import com.bebshaos.app.domain.repository.ReportRange
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.math.BigDecimal

class OperationsRepositoryTest {

    private val api: OperationsApiService = mockk()
    private val productDao: ProductDao = mockk(relaxed = true)
    private val customerDao: CustomerDao = mockk(relaxed = true)
    private lateinit var repository: OperationsRepositoryImpl

    @Before
    fun setUp() {
        repository = OperationsRepositoryImpl(api, productDao, customerDao, Dispatchers.Unconfined)
    }

    private fun <T> ok(data: T) = Response.success(DataEnvelope(success = true, data = data))
    private fun <T> error(code: Int, body: String): Response<DataEnvelope<T>> =
        Response.error(code, body.toResponseBody("application/json".toMediaType()))

    private val sale = SaleDetailDto(
        id = "s-1",
        saleNumber = "SAL-0001",
        status = "COMPLETED",
        customerId = "c-1",
        totalAmount = 500.0,
        paidAmount = 200.0,
        items = listOf(
            SaleDetailItemDto(
                id = "si-1", productId = "p-1", quantity = 5.0, returnedQuantity = 2.0,
                unitPrice = 100.0, lineTotal = 500.0, product = SaleItemProductDto("p-1", "Tea")
            )
        )
    )

    @Test
    fun `getSaleDetail maps lines, due and returnable quantity`() = runTest {
        coEvery { api.getSaleDetail("org-1", "s-1") } returns ok(sale)

        val result = repository.getSaleDetail("org-1", "s-1").getOrThrow()

        assertEquals("SAL-0001", result.saleNumber)
        assertEquals(BigDecimal("300.00"), result.dueAmount)
        assertEquals(3.0, result.lines.single().returnableQuantity, 0.0)
        assertEquals("Tea", result.lines.single().productName)
        assertTrue(result.isReturnable)
    }

    @Test
    fun `returnSaleItems sends only positive quantities with settlement and key`() = runTest {
        val request = slot<CreateSaleReturnRequestDto>()
        coEvery { api.createSaleReturn("org-1", "s-1", capture(request)) } returns
            ok(SaleReturnResultDto(id = "r-1", returnNumber = "RET-1", totalAmount = 100.0))

        val result = repository.returnSaleItems(
            "org-1", "s-1", mapOf("si-1" to 1.0, "si-2" to 0.0), ReturnSettlement.KHATA_CREDIT, " ", "key-1"
        ).getOrThrow()

        assertEquals("RET-1", result.returnNumber)
        assertEquals(1, request.captured.items.size)
        assertEquals("si-1", request.captured.items.single().saleItemId)
        assertEquals("KHATA_CREDIT", request.captured.settlement)
        assertNull(request.captured.reason)
        assertEquals("key-1", request.captured.idempotencyKey)
    }

    @Test
    fun `returnSaleItems without any quantity fails before calling the server`() = runTest {
        val result = repository.returnSaleItems("org-1", "s-1", mapOf("si-1" to 0.0), ReturnSettlement.CASH_REFUND, null, "k")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { api.createSaleReturn(any(), any(), any()) }
    }

    @Test
    fun `server validation message list is joined into the error`() = runTest {
        coEvery { api.cancelSale("org-1", "s-1", any()) } returns
            error(400, """{"statusCode":400,"message":["sale already cancelled","second"]}""")

        val result = repository.cancelSale("org-1", "s-1", "x")

        assertEquals("sale already cancelled\nsecond", result.exceptionOrNull()?.message)
    }

    @Test
    fun `postJournalEntry rejects unbalanced lines`() = runTest {
        val result = repository.postJournalEntry(
            "org-1", null, "desc",
            listOf(
                JournalLineInput("a", BigDecimal("100"), BigDecimal.ZERO, null),
                JournalLineInput("b", BigDecimal.ZERO, BigDecimal("90"), null)
            ),
            "k"
        )

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { api.createJournalEntry(any(), any()) }
    }

    @Test
    fun `postJournalEntry sends balanced MANUAL entry and returns its number`() = runTest {
        val request = slot<CreateJournalEntryRequestDto>()
        coEvery { api.createJournalEntry("org-1", capture(request)) } returns ok(JournalEntryRefDto("je-1", "JE-00009", "POSTED"))

        val number = repository.postJournalEntry(
            "org-1", "br-1", "মূলধন",
            listOf(
                JournalLineInput("cash", BigDecimal("500"), BigDecimal.ZERO, null),
                JournalLineInput("equity", BigDecimal.ZERO, BigDecimal("500"), null)
            ),
            "key-9"
        ).getOrThrow()

        assertEquals("JE-00009", number)
        assertEquals("MANUAL", request.captured.sourceType)
        assertEquals(500.0, request.captured.lines[0].debit, 0.0)
        assertEquals(500.0, request.captured.lines[1].credit, 0.0)
        assertEquals("key-9", request.captured.idempotencyKey)
    }

    @Test
    fun `checkout only accepts an https PerPay URL`() = runTest {
        coEvery { api.createSubscriptionCheckout("org-1", any()) } returns ok(CheckoutSessionDto(checkoutUrl = "http://evil.test/pay"))
        assertTrue(repository.startPlanCheckout("org-1", "PRO", BillingCycle.MONTHLY).isFailure)

        coEvery { api.createSubscriptionCheckout("org-1", any()) } returns
            ok(CheckoutSessionDto(checkoutUrl = "https://checkout.perpay.example/s/1", amount = 990.0))
        val session = repository.startPlanCheckout("org-1", "PRO", BillingCycle.MONTHLY).getOrThrow()
        assertEquals("https://checkout.perpay.example/s/1", session.checkoutUrl)
    }

    @Test
    fun `manual invoice payment sends only provider and transaction id`() = runTest {
        val request = slot<ManualInvoicePaymentRequestDto>()
        coEvery { api.submitManualInvoicePayment("org-1", "inv-1", capture(request)) } returns ok(JsonNull)

        val result = repository.submitManualInvoicePayment("org-1", "inv-1", ManualPaymentProvider.NAGAD, "  TX12345 ")

        assertTrue(result.isSuccess)
        assertEquals("NAGAD", request.captured.provider)
        assertEquals("TX12345", request.captured.transactionId)
    }

    @Test
    fun `manual payment with a too short transaction id is rejected locally`() = runTest {
        val result = repository.submitManualPlanPayment("org-1", "PRO", BillingCycle.YEARLY, ManualPaymentProvider.BKASH, "ab")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { api.submitManualPlanPayment(any(), any()) }
    }

    @Test
    fun `archiveProduct marks the cached Room product as discontinued`() = runTest {
        val entity = ProductEntity(
            id = "p-1", organizationId = "org-1", categoryId = null, categoryName = null, name = "Tea",
            sku = null, barcode = null, brand = null, unit = "pcs", purchasePrice = 1.0, sellingPrice = 2.0,
            taxRate = 0.0, minStock = 0, status = "ACTIVE", createdAt = null, updatedAt = null
        )
        coEvery { api.archiveProduct("p-1") } returns ok(com.bebshaos.app.data.remote.dto.ArchivableRecordDto(id = "p-1"))
        coEvery { productDao.getProductById("p-1", "org-1") } returns entity

        assertTrue(repository.archiveProduct("org-1", "p-1").isSuccess)

        coVerify { productDao.upsertProducts(listOf(entity.copy(status = "DISCONTINUED"))) }
    }

    @Test
    fun `failed archive leaves the Room cache untouched`() = runTest {
        coEvery { api.archiveProduct("p-1") } returns error(403, """{"message":"forbidden"}""")

        assertFalse(repository.archiveProduct("org-1", "p-1").isSuccess)

        coVerify(exactly = 0) { productDao.upsertProducts(any()) }
    }

    @Test
    fun `transferStock refuses the same branch on both sides`() = runTest {
        val result = repository.transferStock("br-1", "br-1", mapOf("p-1" to 1.0), null, "k")

        assertTrue(result.isFailure)
        coVerify(exactly = 0) { api.transferStock(any()) }
    }

    @Test
    fun `transferStock drops zero lines`() = runTest {
        val request = slot<StockTransferRequestDto>()
        coEvery { api.transferStock(capture(request)) } returns
            ok(com.bebshaos.app.data.remote.dto.StockTransferResultDto(transferId = "t-1"))

        val id = repository.transferStock("br-1", "br-2", mapOf("p-1" to 2.0, "p-2" to 0.0), "", "k").getOrThrow()

        assertEquals("t-1", id)
        assertEquals(listOf("p-1"), request.captured.items.map { it.productId })
        assertNull(request.captured.note)
    }

    @Test
    fun `profit loss falls back to nested revenue and expense sections`() = runTest {
        // The server must get the end of the 28th, or it leaves out that day's sales
        val range = ReportRange("2026-11-01", "2026-11-28")
        coEvery { api.getProfitLoss("org-1", range.startInstant, range.endInstant, null) } returns ok(
            ProfitLossDto(
                revenue = ProfitLossSectionDto(1000.0, listOf(ProfitLossLineDto(name = "Sales", amount = 1000.0))),
                expense = ProfitLossSectionDto(400.0, emptyList()),
                netProfit = 600.0
            )
        )

        val report = repository.getProfitLoss("org-1", range).getOrThrow()

        assertEquals(BigDecimal("1000.00"), report.totalRevenue)
        assertEquals(BigDecimal("400.00"), report.totalExpense)
        assertEquals("Sales", report.revenues.single().label)
    }

    @Test
    fun `current subscription is read from either response shape`() = runTest {
        coEvery { api.getSubscription("org-1") } returns
            ok(SubscriptionHolderDto(subscription = SubscriptionRecordDto(planCode = "PRO", status = "ACTIVE")))
        assertEquals("PRO", repository.getCurrentSubscription("org-1").getOrThrow()?.planCode)

        coEvery { api.getSubscription("org-1") } returns ok(SubscriptionHolderDto(planCode = "BASIC", status = "TRIALING"))
        assertEquals("TRIALING", repository.getCurrentSubscription("org-1").getOrThrow()?.status)
    }

    @Test
    fun `getPlans keeps only active public plans in sort order`() = runTest {
        coEvery { api.getPlans() } returns ok(
            listOf(
                PlanRecordDto(code = "B", name = "B", sortOrder = 2),
                PlanRecordDto(code = "HIDDEN", name = "H", isPublic = false),
                PlanRecordDto(code = "A", name = "A", sortOrder = 1)
            )
        )

        assertEquals(listOf("A", "B"), repository.getPlans().getOrThrow().map { it.code })
    }

    @Test
    fun `usage reads the backend used field`() = runTest {
        coEvery { api.getUsage("org-1") } returns ok(
            UsageSummaryDto(branches = UsageMetricDto(used = 2, limit = 3), products = UsageMetricDto(used = 40, limit = null))
        )

        val usage = repository.getUsage("org-1").getOrThrow()

        assertEquals(2, usage.first().used)
        assertEquals(3, usage.first().limit)
        assertNull(usage[1].limit)
    }

    @Test
    fun `addMember validates email before calling the server`() = runTest {
        assertTrue(repository.addMember("org-1", "not-an-email", null, "role-1").isFailure)
        coVerify(exactly = 0) { api.addMember(any(), any()) }
    }
}
