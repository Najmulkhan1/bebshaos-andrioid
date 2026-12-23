package com.bebshaos.app.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DisplayDates {
    private val receiptFormat = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a", Locale.US)

    /** Formats a server ISO-8601 UTC timestamp (e.g. 2026-11-29T09:55:47.589Z) in the device's local time. */
    fun receiptDateTime(iso: String?, zone: ZoneId = ZoneId.systemDefault()): String? {
        if (iso.isNullOrBlank()) return null
        return runCatching { Instant.parse(iso).atZone(zone).format(receiptFormat) }
            .getOrElse { iso.take(16).replace('T', ' ') }
    }
}
