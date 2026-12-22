package com.bebshaos.app.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Android Keystore-backed implementation of SecureStorage using EncryptedSharedPreferences.
 * Plain-text storage is never used for tokens or session metadata.
 */
class EncryptedPreferencesSecureStorage(context: Context) : SecureStorage {

    private val masterKey: MasterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        SECURE_PREFS_FILE,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    override fun saveTokens(accessToken: String, refreshToken: String, sessionId: String) {
        sharedPreferences.edit()
            .putString(KEY_ACCESS_TOKEN, accessToken)
            .putString(KEY_REFRESH_TOKEN, refreshToken)
            .putString(KEY_SESSION_ID, sessionId)
            .apply()
    }

    override fun getAccessToken(): String? = sharedPreferences.getString(KEY_ACCESS_TOKEN, null)

    override fun getRefreshToken(): String? = sharedPreferences.getString(KEY_REFRESH_TOKEN, null)

    override fun getSessionId(): String? = sharedPreferences.getString(KEY_SESSION_ID, null)

    override fun saveActiveOrganizationId(orgId: String?) {
        if (orgId == null) {
            sharedPreferences.edit()
                .remove(KEY_ACTIVE_ORG_ID)
                .remove(KEY_ACTIVE_ORG_NAME)
                .remove(KEY_ACTIVE_ORG_SLUG)
                .remove(KEY_ACTIVE_ORG_ROLE)
                .remove(KEY_ACTIVE_ORG_BUSINESS_TYPE)
                .apply()
        } else {
            sharedPreferences.edit().putString(KEY_ACTIVE_ORG_ID, orgId).apply()
        }
    }

    override fun getActiveOrganizationId(): String? = sharedPreferences.getString(KEY_ACTIVE_ORG_ID, null)

    override fun saveActiveOrganization(orgId: String?, name: String?, slug: String?, roleName: String?) {
        val editor = sharedPreferences.edit()
        if (orgId == null) {
            editor.remove(KEY_ACTIVE_ORG_ID)
                .remove(KEY_ACTIVE_ORG_NAME)
                .remove(KEY_ACTIVE_ORG_SLUG)
                .remove(KEY_ACTIVE_ORG_ROLE)
                .remove(KEY_ACTIVE_ORG_BUSINESS_TYPE)
        } else {
            editor.putString(KEY_ACTIVE_ORG_ID, orgId)
            if (name != null) editor.putString(KEY_ACTIVE_ORG_NAME, name) else editor.remove(KEY_ACTIVE_ORG_NAME)
            if (slug != null) editor.putString(KEY_ACTIVE_ORG_SLUG, slug) else editor.remove(KEY_ACTIVE_ORG_SLUG)
            if (roleName != null) editor.putString(KEY_ACTIVE_ORG_ROLE, roleName) else editor.remove(KEY_ACTIVE_ORG_ROLE)
        }
        editor.apply()
    }

    override fun getActiveOrganizationName(): String? = sharedPreferences.getString(KEY_ACTIVE_ORG_NAME, null)

    override fun getActiveOrganizationSlug(): String? = sharedPreferences.getString(KEY_ACTIVE_ORG_SLUG, null)

    override fun getActiveOrganizationRole(): String? = sharedPreferences.getString(KEY_ACTIVE_ORG_ROLE, null)

    override fun saveActiveOrganizationBusinessType(businessType: String?) {
        val editor = sharedPreferences.edit()
        if (businessType.isNullOrBlank()) editor.remove(KEY_ACTIVE_ORG_BUSINESS_TYPE)
        else editor.putString(KEY_ACTIVE_ORG_BUSINESS_TYPE, businessType)
        editor.apply()
    }

    override fun getActiveOrganizationBusinessType(): String? =
        sharedPreferences.getString(KEY_ACTIVE_ORG_BUSINESS_TYPE, null)

    override fun clear() {
        sharedPreferences.edit().clear().apply()
    }

    companion object {
        private const val SECURE_PREFS_FILE = "bebshaos_secure_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_SESSION_ID = "session_id"
        private const val KEY_ACTIVE_ORG_ID = "active_org_id"
        private const val KEY_ACTIVE_ORG_NAME = "active_org_name"
        private const val KEY_ACTIVE_ORG_SLUG = "active_org_slug"
        private const val KEY_ACTIVE_ORG_ROLE = "active_org_role"
        private const val KEY_ACTIVE_ORG_BUSINESS_TYPE = "active_org_business_type"
    }
}
