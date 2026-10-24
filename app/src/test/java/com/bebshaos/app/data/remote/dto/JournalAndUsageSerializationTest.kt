package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class JournalAndUsageSerializationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `test JournalEntriesPageDto deserialization`() {
        val payload = """
            {
                "total": 1,
                "page": 1,
                "limit": 20,
                "entries": [
                    {
                        "id": "je-1",
                        "organizationId": "org-1",
                        "entryNumber": "JE-0001",
                        "date": "2026-10-13T00:00:00.000Z",
                        "description": "Opening balance entry",
                        "status": "POSTED",
                        "lines": [
                            {
                                "id": "line-1",
                                "accountId": "acc-cash",
                                "accountName": "Cash on Hand",
                                "accountCode": "1001",
                                "debit": 50000.0,
                                "credit": 0.0
                            },
                            {
                                "id": "line-2",
                                "accountId": "acc-equity",
                                "accountName": "Owner Equity",
                                "accountCode": "3001",
                                "debit": 0.0,
                                "credit": 50000.0
                            }
                        ]
                    }
                ]
            }
        """.trimIndent()

        val dto = json.decodeFromString<JournalEntriesPageDto>(payload)
        assertEquals(1, dto.total)
        assertEquals(1, dto.entries.size)
        assertEquals("JE-0001", dto.entries[0].entryNumber)
        assertEquals(2, dto.entries[0].lines.size)
        assertEquals(50000.0, dto.entries[0].lines[0].debit, 0.001)
    }

    @Test
    fun `test SubscriptionUsageDto deserialization`() {
        val payload = """
            {
                "branches": { "current": 2, "limit": 5 },
                "staff": { "current": 4, "limit": 10 },
                "products": { "current": 120, "limit": null }
            }
        """.trimIndent()

        val dto = json.decodeFromString<SubscriptionUsageDto>(payload)
        assertEquals(2, dto.branches?.current)
        assertEquals(5, dto.branches?.limit)
        assertEquals(120, dto.products?.current)
        assertEquals(null, dto.products?.limit)
    }

    @Test
    fun `test DashboardReportEnvelope deserialization with numbers and strings`() {
        // Backend real response with numbers
        val payloadNumbers = """
            {"success":true,"data":{"totalSales":606,"totalCollections":0,"totalReceivables":0,"estimatedInventoryValue":2185},"meta":null}
        """.trimIndent()

        val envelope1 = json.decodeFromString<DashboardReportEnvelope>(payloadNumbers)
        assertEquals(true, envelope1.success)
        assertEquals(606.0, envelope1.data.totalSales ?: 0.0, 0.001)
        assertEquals(0.0, envelope1.data.totalCollections ?: 0.0, 0.001)
        assertEquals(0.0, envelope1.data.totalReceivables ?: 0.0, 0.001)
        assertEquals(2185.0, envelope1.data.estimatedInventoryValue ?: 0.0, 0.001)

        // Backend response with strings
        val payloadStrings = """
            {"success":true,"data":{"totalSales":"150000.00","totalCollections":"120000.00","totalReceivables":"30000.00","estimatedInventoryValue":"50000.00"}}
        """.trimIndent()

        val envelope2 = json.decodeFromString<DashboardReportEnvelope>(payloadStrings)
        assertEquals(150000.0, envelope2.data.totalSales ?: 0.0, 0.001)
    }

    @Test
    fun `test ExpensesEnvelopeDto deserialization with real backend payload`() {
        val payload = """
            {"success":true,"data":{"total":1,"page":1,"limit":20,"expenses":[{"id":"clx001","expenseNumber":"EXP-00001","organizationId":"org-1","branchId":"br-1","categoryId":"cat-1","amount":"500.00","paymentMethod":"CASH","status":"COMPLETED","reference":"REF-123","note":"Office electricity","expenseDate":"2026-10-16T10:00:00.000Z","category":{"id":"cat-1","organizationId":"org-1","name":"Utilities","code":"UTL"}}]}}
        """.trimIndent()

        val envelope = json.decodeFromString<ExpensesEnvelopeDto>(payload)
        assertEquals(true, envelope.success)
        assertEquals(1, envelope.data?.total)
        assertEquals(1, envelope.items.size)
        assertEquals("EXP-00001", envelope.items[0].expenseNumber)
        assertEquals("Utilities", envelope.items[0].category?.name)
    }
}
