package com.bebshaos.app.ui.receipt

import com.bebshaos.app.data.local.SecureStorage
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test

class ReceiptViewModelTest {
    private fun nameFor(saved: String?): String {
        val storage: SecureStorage = mockk(relaxed = true) { every { getActiveOrganizationName() } returns saved }
        return ReceiptViewModel(salesRepository = mockk(relaxed = true), printerManager = mockk(relaxed = true), secureStorage = storage)
            .uiState.value.organizationName
    }

    @Test
    fun `receipt carries the shop's own name`() {
        assertEquals("রহমান জুয়েলার্স", nameFor("রহমান জুয়েলার্স"))
        assertEquals("BebshaOS", nameFor(null))
        assertEquals("BebshaOS", nameFor(" "))
    }
}
