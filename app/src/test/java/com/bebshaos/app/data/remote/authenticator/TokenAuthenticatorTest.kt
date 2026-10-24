package com.bebshaos.app.data.remote.authenticator

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.testutil.FakeSecureStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class TokenAuthenticatorTest {

    private lateinit var mockWebServer: MockWebServer
    private lateinit var secureStorage: SecureStorage
    private lateinit var tokenAuthenticator: TokenAuthenticator
    private lateinit var authenticatedClient: OkHttpClient

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        secureStorage = FakeSecureStorage()
        val rawClient = OkHttpClient.Builder().build()
        tokenAuthenticator = TokenAuthenticator(
            secureStorage = secureStorage,
            rawOkHttpClient = rawClient,
            baseUrl = mockWebServer.url("/").toString()
        )

        authenticatedClient = OkHttpClient.Builder()
            .authenticator(tokenAuthenticator)
            .build()
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun authenticate_refreshesTokenAndRetriesOn401() {
        // Initial token state:
        // Valid base64 jwt with payload {"sessionId":"sess_123"}
        val initialJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzZXNzaW9uSWQiOiJzZXNzXzEyMyJ9.sig"
        val refreshedJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzZXNzaW9uSWQiOiJzZXNzXzEyMyJ9.sig2"

        secureStorage.saveTokens(
            accessToken = initialJwt,
            refreshToken = "old_refresh",
            sessionId = "sess_123"
        )

        // 1. First call fails with 401
        mockWebServer.enqueue(MockResponse().setResponseCode(401))
        // 2. Token refresh request succeeds
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"accessToken":"$refreshedJwt","refreshToken":"new_refresh_abc"}""")
        )
        // 3. Retried call succeeds with 200
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"data":"success"}"""))

        val request = Request.Builder()
            .url(mockWebServer.url("/protected-resource"))
            .header("Authorization", "Bearer $initialJwt")
            .build()

        val response = authenticatedClient.newCall(request).execute()
        assertEquals(200, response.code)

        // Verify secure storage updated
        assertEquals(refreshedJwt, secureStorage.getAccessToken())
        assertEquals("new_refresh_abc", secureStorage.getRefreshToken())
    }

    @Test
    fun authenticate_clearsStorageWhenRefreshFails() {
        val initialJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzZXNzaW9uSWQiOiJzZXNzXzEyMyJ9.sig"
        secureStorage.saveTokens(
            accessToken = initialJwt,
            refreshToken = "expired_refresh",
            sessionId = "sess_123"
        )

        // 1. Protected call returns 401
        mockWebServer.enqueue(MockResponse().setResponseCode(401))
        // 2. Refresh call returns 401 (revoked session)
        mockWebServer.enqueue(MockResponse().setResponseCode(401).setBody("""{"message":"Session revoked"}"""))

        val request = Request.Builder()
            .url(mockWebServer.url("/protected-resource"))
            .header("Authorization", "Bearer $initialJwt")
            .build()

        val response = authenticatedClient.newCall(request).execute()
        assertEquals(401, response.code)

        // Verify storage was cleared
        assertNull(secureStorage.getAccessToken())
        assertNull(secureStorage.getRefreshToken())
        assertNull(secureStorage.getSessionId())
    }

    @Test
    fun authenticate_concurrentRequestsShareSingleRefresh() = runBlocking {
        val initialJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzZXNzaW9uSWQiOiJzZXNzXzEyMyJ9.sig"
        val refreshedJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzZXNzaW9uSWQiOiJzZXNzXzEyMyJ9.new_sig"

        secureStorage.saveTokens(
            accessToken = initialJwt,
            refreshToken = "valid_refresh",
            sessionId = "sess_123"
        )

        // 2 concurrent calls returning 401
        mockWebServer.enqueue(MockResponse().setResponseCode(401))
        mockWebServer.enqueue(MockResponse().setResponseCode(401))

        // Refresh request delayed slightly to hold the mutex
        mockWebServer.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"accessToken":"$refreshedJwt","refreshToken":"new_refresh_999"}""")
                .setBodyDelay(100, TimeUnit.MILLISECONDS)
        )

        // 2 retried calls succeed
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("ok1"))
        mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("ok2"))

        val task1 = async(Dispatchers.IO) {
            val req = Request.Builder()
                .url(mockWebServer.url("/resource-1"))
                .header("Authorization", "Bearer $initialJwt")
                .build()
            authenticatedClient.newCall(req).execute().code
        }

        val task2 = async(Dispatchers.IO) {
            val req = Request.Builder()
                .url(mockWebServer.url("/resource-2"))
                .header("Authorization", "Bearer $initialJwt")
                .build()
            authenticatedClient.newCall(req).execute().code
        }

        val results = awaitAll(task1, task2)
        assertEquals(200, results[0])
        assertEquals(200, results[1])

        // Verify new token persisted
        assertEquals(refreshedJwt, secureStorage.getAccessToken())
        assertEquals("new_refresh_999", secureStorage.getRefreshToken())
    }
}
