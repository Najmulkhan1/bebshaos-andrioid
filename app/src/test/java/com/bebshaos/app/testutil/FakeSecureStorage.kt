package com.bebshaos.app.testutil

import com.bebshaos.app.data.local.SecureStorage

class FakeSecureStorage : SecureStorage {
    private var accessToken: String? = null
    private var refreshToken: String? = null
    private var sessionId: String? = null
    private var activeOrgId: String? = null

    private var activeOrgName: String? = null
    private var activeOrgSlug: String? = null
    private var activeOrgRole: String? = null

    override fun saveTokens(accessToken: String, refreshToken: String, sessionId: String) {
        this.accessToken = accessToken
        this.refreshToken = refreshToken
        this.sessionId = sessionId
    }

    override fun getAccessToken(): String? = accessToken

    override fun getRefreshToken(): String? = refreshToken

    override fun getSessionId(): String? = sessionId

    override fun saveActiveOrganizationId(orgId: String?) {
        this.activeOrgId = orgId
    }

    override fun getActiveOrganizationId(): String? = activeOrgId

    override fun saveActiveOrganization(orgId: String?, name: String?, slug: String?, roleName: String?) {
        this.activeOrgId = orgId
        this.activeOrgName = name
        this.activeOrgSlug = slug
        this.activeOrgRole = roleName
    }

    override fun getActiveOrganizationName(): String? = activeOrgName

    override fun getActiveOrganizationSlug(): String? = activeOrgSlug

    override fun getActiveOrganizationRole(): String? = activeOrgRole

    override fun clear() {
        accessToken = null
        refreshToken = null
        sessionId = null
        activeOrgId = null
        activeOrgName = null
        activeOrgSlug = null
        activeOrgRole = null
    }
}
