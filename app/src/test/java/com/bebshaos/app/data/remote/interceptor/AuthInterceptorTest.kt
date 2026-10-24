package com.bebshaos.app.data.remote.interceptor

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.testutil.FakeSecureStorage
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class AuthInterceptorTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var secureStorage: SecureStorage
    private lateinit var okHttpClient: OkHttpClient

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
        secureStorage = FakeSecureStorage()

        val authInterceptor = AuthInterceptor(secureStorage)
        okHttpClient = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .build()
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun interceptor_attachesBearerTokenAndOrganizationHeader() {
        secureStorage.saveTokens("test_jwt_access", "test_refresh", "session_1")
        secureStorage.saveActiveOrganizationId("org_tenant_999")

        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("{}"))

        val request = Request.Builder()
            .url(mockWebServer.url("/organizations/org_tenant_999/products"))
            .build()

        okHttpClient.newCall(request).execute().close()

        val recordedRequest = mockWebServer.takeRequest()
        assertEquals("Bearer test_jwt_access", recordedRequest.getHeader("Authorization"))
        assertEquals("org_tenant_999", recordedRequest.getHeader("x-organization-id"))
    }

    @Test
    fun interceptor_skipsHeadersForLoginAndRefresh() {
        secureStorage.saveTokens("test_jwt_access", "test_refresh", "session_1")
        secureStorage.saveActiveOrganizationId("org_tenant_999")

        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("{}"))

        val loginRequest = Request.Builder()
            .url(mockWebServer.url("/v1/auth/login"))
            .build()

        okHttpClient.newCall(loginRequest).execute().close()

        val recordedRequest = mockWebServer.takeRequest()
        assertNull(recordedRequest.getHeader("Authorization"))
        assertNull(recordedRequest.getHeader("x-organization-id"))
    }
}
