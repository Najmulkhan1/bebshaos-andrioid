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
    /** Business type of the active organization (e.g. RETAIL, PHARMACY). */
    fun saveActiveOrganizationBusinessType(businessType: String?) {}
    fun getActiveOrganizationBusinessType(): String? = null
    fun isActiveOrganizationPharmacy(): Boolean = getActiveOrganizationBusinessType() == "PHARMACY"
    fun isActiveOrganizationJewellery(): Boolean = getActiveOrganizationBusinessType() == "JEWELLERY"
    fun isActiveOrganizationRestaurant(): Boolean = getActiveOrganizationBusinessType() == "RESTAURANT"
    fun isActiveOrganizationElectronics(): Boolean = getActiveOrganizationBusinessType() == "ELECTRONICS"
    fun isActiveOrganizationClothing(): Boolean = getActiveOrganizationBusinessType() == "CLOTHING"
    fun isActiveOrganizationWholesale(): Boolean = getActiveOrganizationBusinessType() == "WHOLESALE"
    fun clear()
}
