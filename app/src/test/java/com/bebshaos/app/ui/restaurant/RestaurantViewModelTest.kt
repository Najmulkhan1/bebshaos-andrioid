package com.bebshaos.app.ui.restaurant

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.DataEnvelope
import com.bebshaos.app.data.remote.api.RestaurantApiService
import com.bebshaos.app.data.remote.dto.ApiJson
import com.bebshaos.app.data.remote.dto.ProductDto
import com.bebshaos.app.data.mapper.toDomain
import com.bebshaos.app.data.mapper.toEntity
import com.bebshaos.app.data.repository.RestaurantRepositoryImpl
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.FoodBill
import com.bebshaos.app.domain.model.FoodItemStatus
import com.bebshaos.app.domain.model.FoodOrder
import com.bebshaos.app.domain.model.FoodOrderItem
import com.bebshaos.app.domain.model.FoodOrderLine
import com.bebshaos.app.domain.model.FoodOrderSale
import com.bebshaos.app.domain.model.FoodOrderType
import com.bebshaos.app.domain.model.InventoryItem
import com.bebshaos.app.domain.model.RestaurantTable
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.RestaurantRepository
import com.bebshaos.app.domain.repository.SalesRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class RestaurantViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repo: RestaurantRepository = mockk()
    private val master: MasterDataRepository = mockk(relaxed = true)
    private val sales: SalesRepository = mockk(relaxed = true)
    private val storage: SecureStorage = mockk(relaxed = true) { every { getActiveOrganizationId() } returns "org-1" }

    private fun product(id: String, price: Double, trackStock: Boolean) =
        ProductDto(id = id, name = id, sellingPrice = price, trackStock = trackStock).toEntity("org-1").toDomain()
    private val biryani = product("biryani", 350.0, false)
    private val water = product("water", 20.0, true)
    private val table = RestaurantTable("t1", "T1")
    private fun item(id: String, qty: Int, status: String = FoodItemStatus.NEW, round: Int = 1, at: String = "2026-12-24T10:00:00.000Z") =
        FoodOrderItem(id, "biryani", "Biryani", "350", qty, round = round, status = status, createdAt = at)
    private fun order(vararg items: FoodOrderItem, status: String = "OPEN", sale: FoodOrderSale? = null) =
        FoodOrder("o1", 1, FoodOrderType.DINE_IN, status, "t1", "T1", sale = sale, items = items.toList())

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        every { master.observeProducts("org-1", any(), any()) } returns flowOf(listOf(biryani, water, product("prod_client_x", 5.0, false)))
        every { master.observeCustomers("org-1", any()) } returns flowOf(emptyList())
        coEvery { master.getInventory("org-1", any(), any()) } returns
            Result.success(listOf(InventoryItem("i", "water", "water", null, branchId = "b1", quantity = 2.0, unit = "pcs")))
        coEvery { sales.getBranches("org-1") } returns Result.success(listOf(Branch("b1", "org-1", "Main", null, true)))
        coEvery { repo.tables("b1") } returns Result.success(listOf(table))
        coEvery { repo.orders("b1") } returns Result.success(emptyList())
    }

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `takes an order, sends it once and bills it`() = runTest {
        val sent = order(item("i1", 2))
        coEvery { repo.createOrder("b1", FoodOrderType.DINE_IN, "t1", null, null, null, any()) } returns Result.success(sent)
        coEvery { repo.checkout("o1", null, any(), any(), any()) } returns
            Result.success(order(item("i1", 2, FoodItemStatus.SERVED), status = "PAID", sale = FoodOrderSale("s1")))
        val vm = RestaurantViewModel(repo, master, sales, storage)
        advanceUntilIdle()
        assertEquals(listOf("biryani", "water"), vm.uiState.value.menu.map { it.id })

        vm.openTable(table)
        repeat(2) { vm.changeDraft(biryani, 1) }
        vm.setNote("biryani", " ঝাল কম ")
        vm.sendToKitchen()
        vm.sendToKitchen()
        advanceUntilIdle()
        coVerify(exactly = 1) { repo.createOrder(any(), any(), any(), any(), any(), any(), listOf(FoodOrderLine("biryani", 2, "ঝাল কম"))) }
        assertTrue(vm.uiState.value.draft.isEmpty())
        assertEquals(sent, vm.uiState.value.tables.single().order)

        vm.openBill()
        vm.onBill { it.copy(discount = "৭০", vatPercent = "5", received = "500") }
        assertNotNull(vm.uiState.value.billProblem)
        vm.onBill { it.copy(received = "1000") }
        vm.pay()
        advanceUntilIdle()
        // 700 - 70 = 630, VAT 31.50
        coVerify(exactly = 1) { repo.checkout("o1", null, BigDecimal("70.00"), BigDecimal("31.50"), BigDecimal("661.50")) }
        val state = vm.uiState.value
        assertEquals("s1", state.paidSaleId)
        assertNull(state.current)
        assertNull(state.tables.single().order)
    }

    @Test
    fun `credit needs a customer`() = runTest {
        val vm = RestaurantViewModel(repo, master, sales, storage)
        advanceUntilIdle()
        vm.openTable(table.copy(order = order(item("i1", 1))))
        vm.openBill()
        vm.onBill { it.copy(onCredit = true, received = "100") }
        assertNotNull(vm.uiState.value.billProblem)
        vm.pay()
        advanceUntilIdle()
        coVerify(exactly = 0) { repo.checkout(any(), any(), any(), any(), any()) }
        vm.onBill { it.copy(received = "350") }
        assertNull(vm.uiState.value.billProblem)
    }

    @Test
    fun `cooked food never runs out but bottled water does`() = runTest {
        val vm = RestaurantViewModel(repo, master, sales, storage)
        advanceUntilIdle()
        vm.startOrder(FoodOrderType.TAKEAWAY)
        repeat(5) { vm.changeDraft(water, 1); vm.changeDraft(biryani, 1) }
        assertEquals(mapOf("water" to 2, "biryani" to 5), vm.uiState.value.draft.associate { it.product.id to it.quantity })
    }

    @Test
    fun `a refresh that started before a change does not undo it`() = runTest {
        val vm = RestaurantViewModel(repo, master, sales, storage)
        advanceUntilIdle()
        val slow = CompletableDeferred<Result<List<RestaurantTable>>>()
        coEvery { repo.tables("b1") } coAnswers { slow.await() }
        coEvery { repo.createOrder(any(), any(), any(), any(), any(), any(), any()) } returns Result.success(order(item("i1", 1)))
        launch { vm.refresh() }
        advanceUntilIdle()
        vm.openTable(table)
        vm.changeDraft(biryani, 1)
        vm.sendToKitchen()
        advanceUntilIdle()
        slow.complete(Result.success(listOf(table)))
        advanceUntilIdle()
        assertNotNull(vm.uiState.value.tables.single().order)
    }

    @Test
    fun `kitchen splits rounds, oldest first, and signals only new tickets`() = runTest {
        val later = item("i2", 1, round = 2, at = "2026-12-24T10:20:00.000Z")
        coEvery { repo.kitchen("b1") } returns Result.success(listOf(order(later, item("i1", 1))))
        coEvery { repo.setItemStatus("o1", any(), any()) } returns Result.success(order())
        val vm = KitchenViewModel(repo, sales, storage)
        vm.refresh()
        assertEquals(listOf(1, 2), vm.uiState.value.tickets.map { it.round })
        assertEquals(0, vm.uiState.value.newTickets)
        coEvery { repo.kitchen("b1") } returns Result.success(listOf(order(later, item("i1", 1), item("i3", 1, round = 3, at = "2026-12-24T10:30:00.000Z"))))
        vm.refresh()
        vm.refresh()
        assertEquals(1, vm.uiState.value.newTickets)
        vm.advance(vm.uiState.value.tickets.first(), item("i1", 1))
        advanceUntilIdle()
        coVerify { repo.setItemStatus("o1", "i1", FoodItemStatus.PREPARING) }
    }

    @Test
    fun `changing the kitchen's branch shows that branch without a new-order sound`() = runTest {
        val second = Branch("b2", "org-1", "Second", null, false)
        coEvery { sales.getBranches("org-1") } returns Result.success(listOf(Branch("b1", "org-1", "Main", null, true), second))
        coEvery { repo.kitchen("b1") } returns Result.success(emptyList())
        coEvery { repo.kitchen("b2") } returns Result.success(listOf(order(item("i1", 1))))
        val vm = KitchenViewModel(repo, sales, storage)
        vm.refresh()
        vm.selectBranch(second)
        advanceUntilIdle()
        assertEquals(1, vm.uiState.value.tickets.size)
        assertEquals(0, vm.uiState.value.newTickets)
    }

    @Test
    fun `reads the server's answer and shows only the Bangla part of an error`() = runBlocking {
        val json = """{"success":true,"data":[{"id":"o1","orderNumber":7,"type":"DELIVERY","status":"PAID","customerName":"রহিম","businessDay":"2026-12-24T00:00:00.000Z",
            "sale":{"id":"s1","saleNumber":"SALE-1","totalAmount":"737.1","paidAmount":"700"},"createdAt":"2026-12-24T10:00:00.000Z",
            "items":[{"id":"i1","productId":"p","name":"Biryani","unitPrice":"350","quantity":2,"note":null,"round":1,"status":"CANCELLED","createdAt":"x"},
                     {"id":"i2","productId":"p","name":"Biryani","unitPrice":"350.5","quantity":2,"round":1,"status":"NEW","createdAt":"x"}]}]}"""
        val order = ApiJson.decodeFromString<DataEnvelope<List<FoodOrder>>>(json).data.single()
        assertEquals("ডেলিভারি • রহিম", order.title)
        assertEquals(BigDecimal("701.00"), order.total)
        assertFalse(order.isOpen)

        val api: RestaurantApiService = mockk()
        coEvery { api.tables(any()) } returns
            Response.error(409, """{"message":"এই টেবিলে আগেই একটি অর্ডার চলছে (This table already has an open order)"}""".toResponseBody())
        assertEquals("এই টেবিলে আগেই একটি অর্ডার চলছে", RestaurantRepositoryImpl(api).tables("b").exceptionOrNull()?.message)
    }

    @Test
    fun `vat is worked out after the discount`() {
        val bill = FoodBill.of(BigDecimal("780"), BigDecimal("78"), BigDecimal("5"))
        assertEquals(BigDecimal("737.10"), bill.total)
    }
}
