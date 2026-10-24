package com.bebshaos.app.data.local

interface SecureStorage {
    fun saveTokens(accessToken: String, refreshToken: String, sessionId: String)
    fun getAccessToken(): String?
    fun getRefreshToken(): String?
    fun getSessionId(): String?
    fun saveActiveOrganizationId(orgId: String?)
    fun getActiveOrganizationId(): String?
    fun saveActiveOrganization(orgId: String?, name: String?, slug: String?, roleName: String? = null)
    fun getActiveOrganizationName(): String?
    fun getActiveOrganizationSlug(): String?
    fun getActiveOrganizationRole(): String?
    fun clear()
}
