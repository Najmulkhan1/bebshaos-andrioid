package com.bebshaos.app.data.remote.authenticator

import com.bebshaos.app.data.local.SecureStorage
import com.bebshaos.app.data.remote.dto.ApiEnvelope
import com.bebshaos.app.data.remote.dto.AuthResponseDto
import com.bebshaos.app.data.remote.dto.RefreshTokenRequestDto
import com.bebshaos.app.util.JwtHelper
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route

/**
 * Concurrency-safe OkHttp Authenticator with Mutex lock to prevent simultaneous refresh races.
 * Emits session revocation events if refresh fails or the session is revoked.
 */
class TokenAuthenticator(
    private val secureStorage: SecureStorage,
    private val rawOkHttpClient: OkHttpClient,
    private val baseUrl: String
) : Authenticator {

    private val refreshMutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    private val _sessionRevokedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionRevokedEvents: SharedFlow<Unit> = _sessionRevokedEvents.asSharedFlow()

    override fun authenticate(route: Route?, response: Response): Request? {
        val request = response.request
        val path = request.url.encodedPath

        // Never attempt to refresh if the 401 came from auth login or refresh endpoints
        if (path.contains("/auth/login") || path.contains("/auth/refresh")) {
            return null
        }

        // Avoid infinite retry loops if the request has already been retried with the current access token
        val authorizationHeader = request.header("Authorization")
        val currentAccessToken = secureStorage.getAccessToken()

        return runBlocking {
            refreshMutex.withLock {
                val latestAccessToken = secureStorage.getAccessToken()

                // If another concurrent thread has already refreshed the token while this thread was waiting on the lock,
                // retry immediately with the latest token.
                if (!latestAccessToken.isNullOrBlank() && authorizationHeader != "Bearer $latestAccessToken") {
                    return@withLock request.newBuilder()
                        .header("Authorization", "Bearer $latestAccessToken")
                        .build()
                }

                val sessionId = secureStorage.getSessionId()
                val refreshToken = secureStorage.getRefreshToken()

                if (sessionId.isNullOrBlank() || refreshToken.isNullOrBlank()) {
                    handleSessionExpired()
                    return@withLock null
                }

                // Perform token refresh call
                val newTokens = performTokenRefresh(sessionId, refreshToken)
                if (newTokens != null) {
                    val resolvedSessionId = JwtHelper.extractSessionId(newTokens.accessToken) ?: sessionId
                    secureStorage.saveTokens(
                        accessToken = newTokens.accessToken,
                        refreshToken = newTokens.refreshToken,
                        sessionId = resolvedSessionId
                    )

                    request.newBuilder()
                        .header("Authorization", "Bearer ${newTokens.accessToken}")
                        .build()
                } else {
                    handleSessionExpired()
                    null
                }
            }
        }
    }

    private fun performTokenRefresh(sessionId: String, refreshToken: String): AuthResponseDto? {
        return try {
            val refreshUrl = if (baseUrl.endsWith("/")) {
                "${baseUrl}auth/refresh"
            } else {
                "$baseUrl/auth/refresh"
            }

            val requestBodyString = json.encodeToString(
                RefreshTokenRequestDto.serializer(),
                RefreshTokenRequestDto(sessionId = sessionId, refreshToken = refreshToken)
            )

            val refreshRequest = Request.Builder()
                .url(refreshUrl)
                .post(requestBodyString.toRequestBody("application/json".toMediaType()))
                .build()

            rawOkHttpClient.newCall(refreshRequest).execute().use { refreshResponse ->
                if (refreshResponse.isSuccessful) {
                    val bodyString = refreshResponse.body?.string()
                    if (!bodyString.isNullOrBlank()) {
                        try {
                            json.decodeFromString(ApiEnvelope.serializer(AuthResponseDto.serializer()), bodyString).data
                                ?: json.decodeFromString(AuthResponseDto.serializer(), bodyString)
                        } catch (_: Exception) {
                            json.decodeFromString(AuthResponseDto.serializer(), bodyString)
                        }
                    } else null
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun handleSessionExpired() {
        secureStorage.clear()
        _sessionRevokedEvents.tryEmit(Unit)
    }
}
