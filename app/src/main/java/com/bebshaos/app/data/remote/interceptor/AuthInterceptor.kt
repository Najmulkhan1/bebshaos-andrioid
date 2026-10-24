package com.bebshaos.app.data.remote.interceptor

import com.bebshaos.app.data.local.SecureStorage
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Attaches Authorization header (Bearer token) and x-organization-id header to outbound requests.
 * Tokens are never logged.
 */
class AuthInterceptor(
    private val secureStorage: SecureStorage
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Skip adding auth for public auth endpoints
        val path = originalRequest.url.encodedPath
        if (path.contains("/auth/login") || path.contains("/auth/refresh")) {
            return chain.proceed(originalRequest)
        }

        val requestBuilder = originalRequest.newBuilder()

        val accessToken = secureStorage.getAccessToken()
        if (!accessToken.isNullOrBlank() && originalRequest.header("Authorization") == null) {
            requestBuilder.header("Authorization", "Bearer $accessToken")
        }

        val activeOrgId = secureStorage.getActiveOrganizationId()
        if (!activeOrgId.isNullOrBlank() && originalRequest.header("x-organization-id") == null) {
            requestBuilder.header("x-organization-id", activeOrgId)
        }

        return chain.proceed(requestBuilder.build())
    }
}
