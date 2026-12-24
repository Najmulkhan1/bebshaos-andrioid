package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class JournalEntryDtoTest {
    private fun line(code: String, name: String, debit: Double, credit: Double) =
        """{"accountId":"$code","account":{"code":"$code","name":"$name"},"debit":$debit,"credit":$credit}"""

    private fun entry(vararg lines: String) = Json { ignoreUnknownKeys = true }.decodeFromString<JournalEntryDto>(
        """{"id":"e","organizationId":"o","entryNumber":"JE-1","entryDate":"2026-12-24T00:00:00.000Z","lines":[${lines.joinToString(",")}]}"""
    )

    @Test fun `reads the nested account name and the entry date`() {
        val e = entry(line("1000", "Cash", 350.0, 0.0), line("4000", "Sales Revenue", 0.0, 350.0))
        assertEquals("Cash", e.lines[0].shownName)
        assertEquals("2026-12-24", e.shownDate?.take(10))
        assertEquals(350.0, e.amount, 0.001)
    }

    @Test fun `a sale's amount leaves out the cost of the goods`() = assertEquals(
        737.1,
        entry(line("1000", "Cash", 737.1, 0.0), line("4000", "Sales Revenue", 0.0, 737.1), line("5100", "COGS", 14.0, 0.0), line("1200", "Inventory", 0.0, 14.0)).amount, 0.001
    )

    @Test fun `a part-paid sale is counted once`() = assertEquals(
        40.0,
        entry(line("1100", "Accounts Receivable", 40.0, 0.0), line("4000", "Sales Revenue", 0.0, 40.0), line("1000", "Cash", 15.0, 0.0), line("1100", "Accounts Receivable", 0.0, 15.0)).amount, 0.001
    )
}
