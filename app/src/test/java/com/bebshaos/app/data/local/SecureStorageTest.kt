package com.bebshaos.app.data.local

import com.bebshaos.app.testutil.FakeSecureStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class SecureStorageTest {

    private lateinit var secureStorage: SecureStorage

    @Before
    fun setUp() {
        secureStorage = FakeSecureStorage()
    }

    @Test
    fun saveTokens_storesAndRetrievesTokensCorrectly() {
        secureStorage.saveTokens(
            accessToken = "access_123",
            refreshToken = "refresh_456",
            sessionId = "session_789"
        )

        assertEquals("access_123", secureStorage.getAccessToken())
        assertEquals("refresh_456", secureStorage.getRefreshToken())
        assertEquals("session_789", secureStorage.getSessionId())
    }

    @Test
    fun saveActiveOrganizationId_storesAndRetrievesOrgId() {
        secureStorage.saveActiveOrganizationId("org_abc_123")
        assertEquals("org_abc_123", secureStorage.getActiveOrganizationId())

        secureStorage.saveActiveOrganizationId(null)
        assertNull(secureStorage.getActiveOrganizationId())
    }

    @Test
    fun clear_removesAllTokensAndOrganization() {
        secureStorage.saveTokens("tokenA", "tokenB", "sessionC")
        secureStorage.saveActiveOrganizationId("org123")

        secureStorage.clear()

        assertNull(secureStorage.getAccessToken())
        assertNull(secureStorage.getRefreshToken())
        assertNull(secureStorage.getSessionId())
        assertNull(secureStorage.getActiveOrganizationId())
    }
}
