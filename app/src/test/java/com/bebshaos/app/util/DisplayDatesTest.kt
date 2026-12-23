package com.bebshaos.app.util

import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DisplayDatesTest {
    private val dhaka = ZoneId.of("Asia/Dhaka")

    @Test
    fun `formats UTC timestamp in local time`() {
        assertEquals("29 Nov 2026, 03:55 PM", DisplayDates.receiptDateTime("2026-11-29T09:55:47.589Z", dhaka))
    }

    @Test
    fun `falls back for unparseable input and handles null`() {
        assertEquals("2026-11-29 09:55", DisplayDates.receiptDateTime("2026-11-29T09:55:47", dhaka))
        assertNull(DisplayDates.receiptDateTime(null, dhaka))
    }
}
