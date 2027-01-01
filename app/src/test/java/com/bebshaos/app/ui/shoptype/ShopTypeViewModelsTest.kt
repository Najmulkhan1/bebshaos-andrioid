package com.bebshaos.app.ui.shoptype

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.mapper.toDomain
import com.bebshaos.app.data.mapper.toEntity
import com.bebshaos.app.data.remote.api.DataEnvelope
import com.bebshaos.app.data.remote.api.ShopTypeApiService
import com.bebshaos.app.data.remote.dto.ApiJson
import com.bebshaos.app.data.remote.dto.ProductDto
import com.bebshaos.app.data.repository.ShopTypeRepositoryImpl
import com.bebshaos.app.domain.model.Branch
import com.bebshaos.app.domain.model.Customer
import com.bebshaos.app.domain.model.FuelReadingInput
import com.bebshaos.app.domain.model.FuelShift
import com.bebshaos.app.domain.model.FuelStation
import com.bebshaos.app.domain.model.SerialRecord
import com.bebshaos.app.domain.repository.MasterDataRepository
import com.bebshaos.app.domain.repository.SalesRepository
import com.bebshaos.app.domain.repository.ShopTypeRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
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
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.math.BigDecimal
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class ShopTypeViewModelsTest {
    private val dispatcher = StandardTestDispatcher()
    private val repo: ShopTypeRepository = mockk()
    private val master: MasterDataRepository = mockk(relaxed = true)
    private val sales: SalesRepository = mockk(relaxed = true)
    private val storage: SecureStorage = mockk(relaxed = true) { every { getActiveOrganizationId() } returns "org-1" }

    private fun uuid(n: Int) = "00000000-0000-4000-8000-%012d".format(n)
    private val branch = Branch(uuid(1), "org-1", "Main", "MAIN", true)
    private val customer = Customer(uuid(2), "org-1", null, "C1", "Rahim", null, null, null, null, null, 0.0, 0.0, null, "ACTIVE")
    private fun product(n: Int, name: String, edit: (ProductDto) -> ProductDto = { it }) =
        edit(ProductDto(id = uuid(n), name = name, sellingPrice = 100.0)).toEntity("org-1").toDomain()

    /** As the server sends it: decimals are strings. */
    private val stationJson = """{"data":{"tanks":[{"id":"t1","name":"Tank 1","capacity":"10000","productId":"oct","product":{"id":"oct","name":"Octane","unit":"litre","sellingPrice":"125","stock":"5000"},
        "nozzles":[{"id":"n1","tankId":"t1","name":"N1","meter":"1000.5"},{"id":"n2","tankId":"t1","name":"N2","meter":"200"}]}],
        "shift":{"id":"s1","status":"OPEN","attendant":null,"openedAt":"2027-01-01T04:00:00.000Z","closedAt":null,"expectedCash":null,"countedCash":null,"note":null,"sale":null,"billed":{"oct":"10"},
        "readings":[{"id":"r1","nozzleId":"n1","nozzleName":"N1","productId":"oct","productName":"Octane","unitPrice":"125","opening":"1000.5","closing":null,"testLitres":"0"},
        {"id":"r2","nozzleId":"n2","nozzleName":"N2","productId":"oct","productName":"Octane","unitPrice":"125","opening":"200","closing":null,"testLitres":"0"}]}}}"""
    private val station = ApiJson.decodeFromString<DataEnvelope<FuelStation>>(stationJson).data

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        coEvery { sales.getBranches("org-1") } returns Result.success(listOf(branch))
        every { master.observeProducts("org-1", any(), any()) } returns flowOf(emptyList())
        every { master.observeCustomers("org-1", any()) } returns flowOf(listOf(customer))
        every { master.observeCategories("org-1", any()) } returns flowOf(emptyList())
        coEvery { master.stockIn(any(), any(), any(), any(), any()) } returns Result.success(Unit)
        coEvery { master.adjustInventory(any(), any(), any(), any(), any()) } returns Result.success(Unit)
        coEvery { repo.station(branch.id) } returns Result.success(station)
        coEvery { repo.shifts(any()) } returns Result.success(emptyList())
        coEvery { repo.dips(any()) } returns Result.failure(Exception("not allowed"))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun fuel() = FuelViewModel(repo, master, sales, storage)

    @Test
    fun `cash expected is litres pumped less test and counter bills`() = runTest {
        val vm = fuel(); advanceUntilIdle()
        vm.change { it.copy(close = CloseForm(closing = mapOf("n1" to "১,০৫০.৫", "n2" to "230"), test = mapOf("n2" to "5"))) }
        val state = vm.uiState.value
        // 50 + 30 - 5 pumped, 10 already billed
        assertEquals(0, state.fuelLines.single().pumped.compareTo(BigDecimal("75")))
        assertEquals(0, state.expectedCash.compareTo(BigDecimal("8125")))
        assertTrue(state.readingsComplete)
        vm.change { it.copy(close = it.close.copy(closing = it.close.closing + ("n1" to "1000"))) }
        assertFalse(vm.uiState.value.readingsComplete)
    }

    @Test
    fun `a refused close keeps the readings, a mistyped cash is not sent`() = runTest {
        val vm = fuel(); advanceUntilIdle()
        vm.change { it.copy(close = CloseForm(closing = mapOf("n1" to "1050.5", "n2" to "230"), cash = "12x")) }
        vm.closeShift(); advanceUntilIdle()
        coVerify(exactly = 0) { repo.closeShift(any(), any(), any(), any()) }

        coEvery { repo.closeShift(any(), any(), any(), any()) } returns Result.failure(Exception("স্টক কম"))
        vm.change { it.copy(close = it.close.copy(cash = "8750")) }
        vm.closeShift(); advanceUntilIdle()
        coVerify {
            repo.closeShift("s1", listOf(FuelReadingInput("n1", 1050.5, 0.0), FuelReadingInput("n2", 230.0, 0.0)), BigDecimal("8750.00"), null)
        }
        assertEquals("স্টক কম", vm.uiState.value.message)
        assertEquals("1050.5", vm.uiState.value.close.closing["n1"])
        assertFalse(vm.uiState.value.isWorking)
    }

    @Test
    fun `trying a credit bill again reuses its key, the next bill gets a new one`() = runTest {
        val keys = mutableListOf<String>()
        coEvery { repo.billOnCredit(any(), any(), any(), any(), any(), any(), any(), capture(keys)) } returnsMany
            listOf(Result.failure(Exception("no internet")), Result.success("SALE-1"), Result.success("SALE-2"))
        val vm = fuel(); advanceUntilIdle()
        fun fill() = vm.change { it.copy(credit = it.credit.copy(customer = customer, litres = "20")) }
        fill(); vm.billOnCredit(); advanceUntilIdle()
        assertEquals("20", vm.uiState.value.credit.litres)
        vm.billOnCredit(); advanceUntilIdle()
        assertEquals("", vm.uiState.value.credit.litres)
        fill(); vm.billOnCredit(); advanceUntilIdle()
        assertEquals(keys[0], keys[1])
        assertNotEquals(keys[1], keys[2])
    }

    @Test
    fun `variants are made once with their own price, and stock goes to the right one`() = runTest {
        coEvery { repo.createVariants("org-1", any(), any()) } returns Result.success(listOf(product(11, "Shirt - M / Red"), product(12, "Shirt - L / Red")))
        coEvery { master.stockIn(any(), uuid(12), any(), any(), any()) } returns Result.failure(Exception("x"))
        val vm = VariantsViewModel(null, repo, master, sales, storage); advanceUntilIdle()
        vm.change { it.copy(name = "Shirt", cost = "80", price = "100", sizes = "M, L, m, XL", colors = "Red") }
        assertEquals(listOf("M / Red", "L / Red", "XL / Red"), vm.uiState.value.rows.map { it.label })
        vm.edit(vm.uiState.value.rows[1]) { it.copy(price = "70", stock = "4") }
        vm.edit(vm.uiState.value.rows[2]) { it.copy(off = true) }
        vm.save(); advanceUntilIdle()
        assertTrue(vm.uiState.value.error!!.contains("কেনা দামের কম"))

        vm.edit(vm.uiState.value.rows[1]) { it.copy(price = "120") }
        vm.save(); advanceUntilIdle()
        coVerify(exactly = 1) {
            repo.createVariants("org-1", match { it.name == "Shirt" && it.variantGroup == null }, match { v ->
                v.map { it.size to it.sellingPrice } == listOf("M" to BigDecimal("100.00"), "L" to BigDecimal("120.00"))
            })
        }
        coVerify { master.adjustInventory("org-1", uuid(11), branch.id, 0.0, any()) }
        coVerify { master.stockIn("org-1", uuid(12), branch.id, 4.0, any()) }
        // The products exist, so the form says what is missing and never sends them again
        assertTrue(vm.uiState.value.isCreated)
        assertFalse(vm.uiState.value.isDone)
        assertTrue(vm.uiState.value.error!!.contains("L / Red"))
        vm.save(); advanceUntilIdle()
        coVerify(exactly = 1) { repo.createVariants(any(), any(), any()) }
    }

    @Test
    fun `more sizes go into the same design`() = runTest {
        val from = product(20, "Shirt - M / Red") { it.copy(size = "M", color = "Red", variantGroup = "g1", purchasePrice = 60.0) }
        every { master.observeProducts("org-1", any(), any()) } returns flowOf(listOf(from))
        coEvery { repo.createVariants(any(), any(), any()) } returns Result.success(listOf(product(21, "Shirt - XL / Red")))
        val vm = VariantsViewModel(from.id, repo, master, sales, storage); advanceUntilIdle()
        assertEquals("Shirt", vm.uiState.value.name)
        vm.change { it.copy(sizes = "XL", colors = "Red") }
        vm.save(); advanceUntilIdle()
        coVerify { repo.createVariants("org-1", match { it.variantGroup == "g1" && it.name == "Shirt" }, any()) }
        assertTrue(vm.uiState.value.isDone)
    }

    @Test
    fun `numbers are split however they were typed, and the warranty covers its last day`() {
        assertEquals(listOf("A1", "B2", "C3"), splitSerials("A1, B2\n\n C3 "))
        val row = ApiJson.decodeFromString<DataEnvelope<List<SerialRecord>>>(
            """{"data":[{"id":"1","serialNo":"A1","status":"SOLD","product":{"id":"p","name":"Phone","warrantyMonths":12},"branch":{"id":"b","name":"Main"},"soldAt":"2026-01-10T05:00:00.000Z",
               "warrantyUntil":"2027-01-10T00:00:00.000Z","sale":{"id":"s","saleNumber":"SALE-1","customer":null}}],"meta":{"page":1}}"""
        ).data.single()
        assertEquals(true, row.warrantyHolds(LocalDate.of(2027, 1, 10)))
        assertEquals(false, row.warrantyHolds(LocalDate.of(2027, 1, 11)))
        assertNull(row.copy(warrantyUntil = null).warrantyHolds(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun `refusals are shown in Bangla, and a plan limit is not called a missing permission`() = runBlocking {
        val api: ShopTypeApiService = mockk()
        val real = ShopTypeRepositoryImpl(api, mockk(), mockk())
        fun refusal(code: Int, text: String) = Response.error<DataEnvelope<FuelShift>>(code, """{"message":"$text"}""".toResponseBody())
        coEvery { api.openShift(any()) } returnsMany listOf(
            refusal(409, "আগে চলতি শিফট বন্ধ করুন (Close the running shift first)"),
            refusal(403, "Product catalog limit reached (30/30) for plan 'Free'."),
            refusal(403, "Forbidden resource")
        )
        assertEquals("আগে চলতি শিফট বন্ধ করুন", real.openShift("b", null).exceptionOrNull()!!.message)
        assertTrue(real.openShift("b", null).exceptionOrNull()!!.message!!.contains("প্যাকেজ"))
        assertEquals("এই কাজের অনুমতি নেই", real.openShift("b", null).exceptionOrNull()!!.message)
    }
}
