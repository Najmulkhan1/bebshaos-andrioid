package com.bebshaos.app.data.repository

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.AuthApiService
import com.bebshaos.app.data.remote.dto.ApiEnvelope
import com.bebshaos.app.data.remote.dto.AuthResponseDto
import com.bebshaos.app.data.remote.dto.LoginRequestDto
import com.bebshaos.app.data.remote.dto.MessageResponseDto
import com.bebshaos.app.data.remote.dto.OrganizationDto
import com.bebshaos.app.data.remote.dto.OrganizationMemberDto
import com.bebshaos.app.data.remote.dto.RegisterResponseDto
import com.bebshaos.app.data.remote.dto.RoleDto
import com.bebshaos.app.data.remote.dto.UserMeDto
import com.bebshaos.app.domain.model.Organization
import com.bebshaos.app.testutil.FakeSecureStorage
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class AuthRepositoryTest {

    private lateinit var authApiService: AuthApiService
    private lateinit var secureStorage: SecureStorage
    private lateinit var sessionRevokedEvents: MutableSharedFlow<Unit>
    private lateinit var repository: AuthRepositoryImpl

    @Before
    fun setUp() {
        authApiService = mockk(relaxed = true)
        secureStorage = FakeSecureStorage()
        sessionRevokedEvents = MutableSharedFlow()

        repository = AuthRepositoryImpl(
            authApiService = authApiService,
            secureStorage = secureStorage,
            sessionRevokedEvents = sessionRevokedEvents,
            coroutineScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined)
        )
    }

    @Test
    fun login_successful_savesTokensAndUpdatesSession() = runTest {
        val testJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzZXNzaW9uSWQiOiJzZXNzXzEyMyJ9.sig"
        val loginResponse = AuthResponseDto(
            message = "Login successful",
            accessToken = testJwt,
            refreshToken = "refresh_tok_1"
        )
        val userMeResponse = UserMeDto(
            id = "user_1",
            name = "Test User",
            email = "user@bebshaos.com",
            status = "ACTIVE"
        )
        val orgsResponse = ApiEnvelope(
            data = listOf(
                OrganizationDto(
                    id = "org_1",
                    name = "Bebsha Store",
                    slug = "bebsha-store",
                    status = "ACTIVE",
                    members = listOf(
                        OrganizationMemberDto(
                            status = "ACTIVE",
                            role = RoleDto(id = "role_1", name = "OWNER")
                        )
                    )
                )
            )
        )

        coEvery { authApiService.login(any()) } returns Response.success(ApiEnvelope(data = loginResponse))
        coEvery { authApiService.getMe() } returns Response.success(ApiEnvelope(data = userMeResponse))
        coEvery { authApiService.getOrganizations() } returns Response.success(orgsResponse)

        val result = repository.login("user@bebshaos.com", "Secret123")

        assertTrue(result.isSuccess)
        val session = result.getOrNull()
        assertNotNull(session)
        assertEquals(testJwt, session?.accessToken)
        assertEquals("refresh_tok_1", session?.refreshToken)
        assertEquals("sess_123", session?.sessionId)

        // Verify storage
        assertEquals(testJwt, secureStorage.getAccessToken())
        assertEquals("refresh_tok_1", secureStorage.getRefreshToken())
        assertEquals("sess_123", secureStorage.getSessionId())
        assertEquals("org_1", secureStorage.getActiveOrganizationId())
    }

    @Test
    fun login_failure_returnsErrorResultAndDoesNotSaveTokens() = runTest {
        val errorBody = """{"message":"Invalid credentials."}""".toResponseBody("application/json".toMediaType())
        coEvery { authApiService.login(any()) } returns Response.error(401, errorBody)

        val result = repository.login("wrong@bebshaos.com", "WrongPassword")

        assertTrue(result.isFailure)
        assertEquals("Invalid credentials.", result.exceptionOrNull()?.message)
        assertNull(secureStorage.getAccessToken())
        assertNull(repository.sessionState.value)
    }

    @Test
    fun logout_clearsSecureStorageAndSessionState() = runTest {
        secureStorage.saveTokens("token1", "refresh1", "sess1")
        secureStorage.saveActiveOrganizationId("org1")
        coEvery { authApiService.logout() } returns Response.success(ApiEnvelope(data = MessageResponseDto(message = "Logged out")))

        val result = repository.logout()

        assertTrue(result.isSuccess)
        assertNull(secureStorage.getAccessToken())
        assertNull(secureStorage.getRefreshToken())
        assertNull(secureStorage.getSessionId())
        assertNull(secureStorage.getActiveOrganizationId())
        assertNull(repository.sessionState.value)
        assertNull(repository.activeOrganizationState.value)
    }

    @Test
    fun selectOrganization_clearsPreviousOrgDataAndUpdatesActiveOrg() = runTest {
        val org1 = Organization(id = "org_1", name = "Store 1", slug = "store-1", status = "ACTIVE")
        val org2 = Organization(id = "org_2", name = "Store 2", slug = "store-2", status = "ACTIVE")

        repository.selectOrganization(org1)
        assertEquals("org_1", repository.activeOrganizationState.value?.id)
        assertEquals("org_1", secureStorage.getActiveOrganizationId())

        // Switch to org 2
        repository.selectOrganization(org2)
        assertEquals("org_2", repository.activeOrganizationState.value?.id)
        assertEquals("org_2", secureStorage.getActiveOrganizationId())
    }

    @Test
    fun sessionRevokedEvent_clearsLocalSession() = runTest {
        secureStorage.saveTokens("tok", "ref", "sess")
        secureStorage.saveActiveOrganizationId("org_active")

        sessionRevokedEvents.emit(Unit)

        assertNull(secureStorage.getAccessToken())
        assertNull(secureStorage.getActiveOrganizationId())
        assertNull(repository.sessionState.value)
    }

    @Test
    fun register_successful_returnsRegisterResponse() = runTest {
        val registerResponse = RegisterResponseDto("Success", "u123")
        coEvery {
            authApiService.register(any())
        } returns Response.success(ApiEnvelope(success = true, data = registerResponse))

        val result = repository.register("নাজমুল খান", "owner@example.com", "Password123!")

        assertTrue(result.isSuccess)
        assertEquals("u123", result.getOrNull()?.userId)
    }

    @Test
    fun verifyEmailOtp_successful_returnsSuccess() = runTest {
        coEvery {
            authApiService.verifyEmailOtp(any())
        } returns Response.success(ApiEnvelope(success = true, data = MessageResponseDto("Verified")))

        val result = repository.verifyEmailOtp("u123", "123456")

        assertTrue(result.isSuccess)
    }

    @Test
    fun createOrganization_successful_addsToOrgsAndSelectsIt() = runTest {
        val orgDto = OrganizationDto(
            id = "org_new",
            name = "খান ব্রাদার্স",
            slug = "khan-brothers",
            status = "ACTIVE"
        )
        coEvery {
            authApiService.createOrganization(any())
        } returns Response.success(ApiEnvelope(success = true, data = orgDto))

        val result = repository.createOrganization("খান ব্রাদার্স")

        assertTrue(result.isSuccess)
        val createdOrg = result.getOrNull()
        assertEquals("org_new", createdOrg?.id)
        assertEquals("খান ব্রাদার্স", createdOrg?.name)
        assertEquals("org_new", repository.activeOrganizationState.value?.id)
        assertEquals("org_new", secureStorage.getActiveOrganizationId())
    }
}
