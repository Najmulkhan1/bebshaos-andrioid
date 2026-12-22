package com.bebshaos.app.data.repository

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.api.AuthApiService
import com.bebshaos.app.data.remote.dto.CreateOrganizationRequestDto
import com.bebshaos.app.data.remote.dto.DeleteAccountRequestDto
import com.bebshaos.app.data.remote.dto.GoogleLoginRequestDto
import com.bebshaos.app.data.remote.dto.LoginRequestDto
import com.bebshaos.app.data.remote.dto.PasswordResetConfirmDto
import com.bebshaos.app.data.remote.dto.PasswordResetRequestDto
import com.bebshaos.app.data.remote.dto.PasswordResetVerifyDto
import com.bebshaos.app.data.remote.dto.RegisterRequestDto
import com.bebshaos.app.data.remote.dto.RegisterResponseDto
import com.bebshaos.app.data.remote.dto.ResendOtpRequestDto
import com.bebshaos.app.data.remote.dto.VerifyOtpRequestDto
import com.bebshaos.app.domain.model.AuthSession
import com.bebshaos.app.domain.model.Organization
import com.bebshaos.app.domain.model.UserProfile
import com.bebshaos.app.domain.repository.AuthRepository
import com.bebshaos.app.util.JwtHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AuthRepositoryImpl(
    private val authApiService: AuthApiService,
    private val secureStorage: SecureStorage,
    sessionRevokedEvents: SharedFlow<Unit>,
    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) : AuthRepository {

    private val _sessionState = MutableStateFlow<AuthSession?>(null)
    override val sessionState: StateFlow<AuthSession?> = _sessionState.asStateFlow()

    private val _organizationsState = MutableStateFlow<List<Organization>>(emptyList())
    override val organizationsState: StateFlow<List<Organization>> = _organizationsState.asStateFlow()

    private val _activeOrganizationState = MutableStateFlow<Organization?>(null)
    override val activeOrganizationState: StateFlow<Organization?> = _activeOrganizationState.asStateFlow()

    // Tenant-isolated in-memory cache to prove switching clears organization cache
    private val organizationScopedCache = mutableMapOf<String, Any>()

    init {
        coroutineScope.launch {
            sessionRevokedEvents.collect {
                clearSession()
            }
        }
    }

    override suspend fun restoreSession(): Result<AuthSession?> = withContext(Dispatchers.IO) {
        val accessToken = secureStorage.getAccessToken()
        val refreshToken = secureStorage.getRefreshToken()
        val sessionId = secureStorage.getSessionId()
        val activeOrgId = secureStorage.getActiveOrganizationId()
        val activeOrgName = secureStorage.getActiveOrganizationName()
        val activeOrgSlug = secureStorage.getActiveOrganizationSlug()
        val activeOrgRole = secureStorage.getActiveOrganizationRole()

        if (accessToken.isNullOrBlank() || refreshToken.isNullOrBlank() || sessionId.isNullOrBlank()) {
            return@withContext Result.success(null)
        }

        val restoredSession = AuthSession(
            accessToken = accessToken,
            refreshToken = refreshToken,
            sessionId = sessionId,
            activeOrganizationId = activeOrgId
        )
        _sessionState.value = restoredSession

        // If we have a previously saved active organization, restore it immediately so offline app startup goes to Home screen
        if (!activeOrgId.isNullOrBlank()) {
            val restoredOrg = Organization(
                id = activeOrgId,
                name = activeOrgName ?: "My Business",
                slug = activeOrgSlug ?: activeOrgId,
                status = "ACTIVE",
                roleName = activeOrgRole,
                businessType = secureStorage.getActiveOrganizationBusinessType() ?: "RETAIL"
            )
            _activeOrganizationState.value = restoredOrg
            _organizationsState.value = listOf(restoredOrg)
        }

        // Attempt to fetch current user and organizations if online
        try {
            val userResult = fetchCurrentUser()
            if (userResult.isFailure) {
                if (secureStorage.getAccessToken() == null) {
                    return@withContext Result.success(null)
                }
            }
        } catch (_: Exception) {}

        try {
            fetchOrganizations()
        } catch (_: Exception) {}

        Result.success(_sessionState.value)
    }

    override suspend fun login(email: String, password: String): Result<AuthSession> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.login(
                LoginRequestDto(email = email.trim(), password = password)
            )
            handleAuthResponse(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun loginWithGoogle(idToken: String): Result<AuthSession> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.googleLogin(
                GoogleLoginRequestDto(idToken = idToken)
            )
            handleAuthResponse(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun handleAuthResponse(
        response: retrofit2.Response<com.bebshaos.app.data.remote.dto.ApiEnvelope<com.bebshaos.app.data.remote.dto.AuthResponseDto>>
    ): Result<AuthSession> {
        if (!response.isSuccessful || response.body() == null) {
            val errorMsg = parseErrorMessage(response.errorBody()?.string()) ?: "Login failed (${response.code()})"
            return Result.failure(Exception(errorMsg))
        }

        val envelope = response.body()
        val body = envelope?.data
        if (body == null) {
            val errorMsg = envelope?.message ?: parseErrorMessage(response.errorBody()?.string()) ?: "Login failed (${response.code()})"
            return Result.failure(Exception(errorMsg))
        }
        val resolvedSessionId = JwtHelper.extractSessionId(body.accessToken) ?: ""

        // Securely persist credentials
        secureStorage.saveTokens(
            accessToken = body.accessToken,
            refreshToken = body.refreshToken,
            sessionId = resolvedSessionId
        )

        val session = AuthSession(
            accessToken = body.accessToken,
            refreshToken = body.refreshToken,
            sessionId = resolvedSessionId
        )
        _sessionState.value = session

        // Fetch user profile
        fetchCurrentUser()

        // Fetch organizations right after authentication
        fetchOrganizations()

        return Result.success(_sessionState.value ?: session)
    }

    override suspend fun register(name: String, email: String, password: String): Result<RegisterResponseDto> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.register(
                RegisterRequestDto(
                    name = name.trim(),
                    email = email.trim().lowercase(),
                    password = password
                )
            )

            if (!response.isSuccessful || response.body()?.data == null) {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Registration failed (${response.code()})"
                return@withContext Result.failure(Exception(errorMsg))
            }

            Result.success(response.body()!!.data!!)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun verifyEmailOtp(userId: String, otp: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.verifyEmailOtp(
                VerifyOtpRequestDto(userId = userId, otp = otp.trim())
            )

            if (!response.isSuccessful) {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "OTP verification failed"
                return@withContext Result.failure(Exception(errorMsg))
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun resendEmailOtp(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.resendEmailOtp(
                ResendOtpRequestDto(userId = userId)
            )

            if (!response.isSuccessful) {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Failed to resend OTP"
                return@withContext Result.failure(Exception(errorMsg))
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun createOrganization(name: String, businessType: String): Result<Organization> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.createOrganization(
                CreateOrganizationRequestDto(name = name.trim(), businessType = businessType.takeIf { it != "RETAIL" })
            )

            val dto = response.body()?.data
            if (response.isSuccessful && dto != null) {
                val org = Organization(
                    id = dto.id,
                    name = dto.name,
                    slug = dto.slug,
                    status = dto.status,
                    roleName = dto.members?.firstOrNull()?.role?.name ?: "OWNER",
                    businessType = dto.businessType
                )

                val updatedList = _organizationsState.value.filter { it.id != org.id } + org
                _organizationsState.value = updatedList
                selectOrganization(org)

                Result.success(org)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Failed to create organization"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            try {
                authApiService.logout()
            } catch (_: Exception) {
                // Proceed with local clearance even if network fails
            }
            clearSession()
            Result.success(Unit)
        } catch (e: Exception) {
            clearSession()
            Result.failure(e)
        }
    }

    override suspend fun logoutAll(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            try {
                authApiService.logoutAll()
            } catch (_: Exception) {
                // Proceed with local clearance even if network fails
            }
            clearSession()
            Result.success(Unit)
        } catch (e: Exception) {
            clearSession()
            Result.failure(e)
        }
    }

    override suspend fun deleteAccount(password: String?): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.deleteAccount(
                DeleteAccountRequestDto(password = password?.takeIf { it.isNotBlank() })
            )
            if (!response.isSuccessful) {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Failed to delete account (${response.code()})"
                return@withContext Result.failure(Exception(errorMsg))
            }
            clearSession()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun fetchCurrentUser(): Result<UserProfile> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.getMe()
            val dto = response.body()?.data
            if (response.isSuccessful && dto != null) {
                val profile = UserProfile(
                    id = dto.id,
                    name = dto.name,
                    email = dto.email,
                    emailVerifiedAt = dto.emailVerifiedAt,
                    status = dto.status,
                    isPlatformAdmin = dto.isPlatformAdmin
                )
                _sessionState.value = _sessionState.value?.copy(user = profile)
                Result.success(profile)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string()) ?: response.body()?.message ?: "Failed to fetch user"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun fetchOrganizations(): Result<List<Organization>> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.getOrganizations()
            if (response.isSuccessful && response.body() != null) {
                val list = response.body()!!.data ?: emptyList()
                val orgs = list.map { dto ->
                    Organization(
                        id = dto.id,
                        name = dto.name,
                        slug = dto.slug,
                        status = dto.status,
                        roleName = dto.members?.firstOrNull()?.role?.name,
                        businessType = dto.businessType
                    )
                }
                _organizationsState.value = orgs

                // Check if current stored org is still in list; if not or unset, auto-select first if available
                val currentSavedOrgId = secureStorage.getActiveOrganizationId()
                val matchedOrg = orgs.find { it.id == currentSavedOrgId } ?: orgs.firstOrNull()

                if (matchedOrg != null) {
                    selectOrganization(matchedOrg)
                } else {
                    _activeOrganizationState.value = null
                    secureStorage.saveActiveOrganizationId(null)
                }

                Result.success(orgs)
            } else {
                val errorMsg = parseErrorMessage(response.errorBody()?.string()) ?: "Failed to fetch organizations"
                // If offline or error, fallback to currently stored org if available
                val cachedOrg = _activeOrganizationState.value
                if (cachedOrg != null) {
                    Result.success(listOf(cachedOrg))
                } else {
                    Result.failure(Exception(errorMsg))
                }
            }
        } catch (e: Exception) {
            // Network failure: return cached organization list if available
            val cachedOrg = _activeOrganizationState.value
            if (cachedOrg != null) {
                Result.success(listOf(cachedOrg))
            } else {
                Result.failure(e)
            }
        }
    }

    override suspend fun selectOrganization(organization: Organization) {
        // Enforce tenant isolation: clear any previously cached org-scoped data
        organizationScopedCache.clear()

        secureStorage.saveActiveOrganization(
            orgId = organization.id,
            name = organization.name,
            slug = organization.slug,
            roleName = organization.roleName
        )
        secureStorage.saveActiveOrganizationBusinessType(organization.businessType)
        _activeOrganizationState.value = organization
        _sessionState.value = _sessionState.value?.copy(activeOrganizationId = organization.id)
    }

    override suspend fun requestPasswordReset(email: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.requestPasswordReset(
                PasswordResetRequestDto(email = email.trim().lowercase())
            )

            if (!response.isSuccessful) {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Failed to request password reset (${response.code()})"
                return@withContext Result.failure(Exception(errorMsg))
            }

            val msg = response.body()?.data?.message
                ?: response.body()?.message
                ?: "Password reset OTP sent"
            Result.success(msg)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun verifyPasswordResetOtp(email: String, otp: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.verifyPasswordResetOtp(
                PasswordResetVerifyDto(
                    email = email.trim().lowercase(),
                    otp = otp.trim()
                )
            )

            if (!response.isSuccessful || response.body()?.data?.resetToken == null) {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Invalid or expired OTP"
                return@withContext Result.failure(Exception(errorMsg))
            }

            Result.success(response.body()!!.data!!.resetToken)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun confirmPasswordReset(resetToken: String, newPassword: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = authApiService.confirmPasswordReset(
                PasswordResetConfirmDto(
                    resetToken = resetToken,
                    newPassword = newPassword
                )
            )

            if (!response.isSuccessful) {
                val errorMsg = parseErrorMessage(response.errorBody()?.string())
                    ?: response.body()?.message
                    ?: "Failed to reset password (${response.code()})"
                return@withContext Result.failure(Exception(errorMsg))
            }

            val msg = response.body()?.data?.message
                ?: response.body()?.message
                ?: "Password reset successful"
            Result.success(msg)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun clearSession() {
        organizationScopedCache.clear()
        secureStorage.clear()
        _sessionState.value = null
        _organizationsState.value = emptyList()
        _activeOrganizationState.value = null
    }

    private fun parseErrorMessage(errorBody: String?): String? {
        if (errorBody.isNullOrBlank()) return null
        return try {
            val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            val element = json.parseToJsonElement(errorBody)
            val obj = element as? kotlinx.serialization.json.JsonObject
            obj?.get("message")?.let {
                if (it is kotlinx.serialization.json.JsonPrimitive) {
                    it.content
                } else if (it is kotlinx.serialization.json.JsonArray) {
                    it.joinToString(", ") { item -> (item as? kotlinx.serialization.json.JsonPrimitive)?.content ?: "" }
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
