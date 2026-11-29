package com.bebshaos.app.data.repository

import com.bebshaos.app.data.remote.api.FinanceApiService
import com.bebshaos.app.data.remote.dto.LedgerAccountDto
import com.bebshaos.app.data.remote.dto.decodeDataOrSelf
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import java.math.BigDecimal

/**
 * The backend wraps every body as `{ success, data, meta }`. These calls used to decode the
 * body as if it were bare, so they failed or came back empty.
 */
class FinanceEnvelopeDecodingTest {

    private val financeApiService: FinanceApiService = mockk()
    private lateinit var repository: FinanceRepositoryImpl

    @Before
    fun setUp() {
        repository = FinanceRepositoryImpl(financeApiService)
    }

    private fun body(json: String) = Response.success(Json.parseToJsonElement(json))

    @Test
    fun `ledger accounts are read from the data wrapper`() = runTest {
        coEvery { financeApiService.getLedgerAccounts("org-1") } returns body(
            """{"success":true,"data":[{"id":"a1","code":"1000","name":"Cash","type":"ASSET","category":"CASH","isActive":true,"organizationId":"org-1"}],"meta":null}"""
        )

        val accounts = repository.getLedgerAccounts("org-1").getOrThrow()

        assertEquals(listOf("1000"), accounts.map { it.code })
    }

    @Test
    fun `a bare body still decodes`() = runTest {
        coEvery { financeApiService.getLedgerAccounts("org-1") } returns body(
            """[{"id":"a1","code":"1010","name":"Bank","type":"ASSET","category":"BANK"}]"""
        )

        assertEquals("Bank", repository.getLedgerAccounts("org-1").getOrThrow().single().name)
    }

    @Test
    fun `expense categories are read from the data wrapper`() = runTest {
        coEvery { financeApiService.getExpenseCategories("org-1") } returns body(
            """{"success":true,"data":[{"id":"c1","name":"Rent","code":"RENT","accountId":"a9"}]}"""
        )

        val categories = repository.getExpenseCategories("org-1").getOrThrow()

        assertEquals("RENT", categories.single().code)
        assertEquals("a9", categories.single().accountId)
    }

    @Test
    fun `journal entries are read from the data wrapper`() = runTest {
        coEvery { financeApiService.getJournalEntries("org-1", 1, 20) } returns body(
            """{"success":true,"data":{"total":1,"page":1,"limit":20,"entries":[
                {"id":"j1","organizationId":"org-1","entryNumber":"JE-00001","status":"POSTED",
                 "lines":[{"id":"l1","accountId":"a1","debit":"100.0000","credit":"0.0000"}]}]}}"""
        )

        val entries = repository.getJournalEntries("org-1").getOrThrow()

        assertEquals("JE-00001", entries.single().entryNumber)
        assertEquals(BigDecimal("100.00"), entries.single().lines.single().debit)
    }

    @Test
    fun `subscription usage reads the backend used field`() = runTest {
        coEvery { financeApiService.getSubscriptionUsage("org-1") } returns body(
            """{"success":true,"data":{"branches":{"used":2,"limit":3},"staff":{"used":4,"limit":null},"products":{"used":50,"limit":100}}}"""
        )

        val usage = repository.getSubscriptionUsage("org-1").getOrThrow()

        assertEquals(2, usage.branchCount)
        assertEquals(3, usage.maxBranches)
        assertEquals(4, usage.staffCount)
        assertNull(usage.maxStaff)
        assertEquals(50, usage.productCount)
    }

    @Test
    fun `created supplier is returned instead of failing after the server saved it`() = runTest {
        coEvery { financeApiService.createSupplier("org-1", any()) } returns body(
            """{"success":true,"data":{"id":"s1","organizationId":"org-1","name":"Rahim Traders","openingBalance":"0.0000","status":"ACTIVE"}}"""
        )

        val result = repository.createSupplier("org-1", "Rahim Traders", null, null, null, null, BigDecimal.ZERO, null)

        assertTrue(result.isSuccess)
        assertEquals("s1", result.getOrThrow().id)
    }

    @Test
    fun `created expense keeps its number and amount`() = runTest {
        coEvery { financeApiService.createExpense("org-1", any()) } returns body(
            """{"success":true,"data":{"id":"e1","expenseNumber":"EXP-00007","amount":"450.00","paymentMethod":"CASH","status":"COMPLETED","category":{"id":"c1","name":"Rent"}}}"""
        )

        val record = repository.createExpense(
            "org-1", "b1", "c1", BigDecimal("450"), "CASH", "a1", null, null, null, "key"
        ).getOrThrow()

        assertEquals("EXP-00007", record.expenseNumber)
        assertEquals(BigDecimal("450.00"), record.amount)
        assertEquals("Rent", record.categoryName)
    }

    @Test
    fun `an object that only has a data field is not mistaken for the wrapper`() {
        val element = Json.parseToJsonElement("""{"id":"a1","code":"1","name":"n","type":"ASSET","category":"CASH","data":"x"}""")

        assertEquals("a1", element.decodeDataOrSelf<LedgerAccountDto>().id)
    }
}
