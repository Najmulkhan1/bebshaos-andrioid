package com.bebshaos.app.domain.repository

import com.bebshaos.app.data.remote.dto.RegisterResponseDto
import com.bebshaos.app.domain.model.AuthSession
import com.bebshaos.app.domain.model.Organization
import com.bebshaos.app.domain.model.UserProfile
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val sessionState: StateFlow<AuthSession?>
    val organizationsState: StateFlow<List<Organization>>
    val activeOrganizationState: StateFlow<Organization?>

    suspend fun restoreSession(): Result<AuthSession?>
    suspend fun login(email: String, password: String): Result<AuthSession>
    suspend fun loginWithGoogle(idToken: String): Result<AuthSession>
    suspend fun register(name: String, email: String, password: String): Result<RegisterResponseDto>
    suspend fun verifyEmailOtp(userId: String, otp: String): Result<Unit>
    suspend fun resendEmailOtp(userId: String): Result<Unit>
    suspend fun createOrganization(name: String, businessType: String = "RETAIL"): Result<Organization>
    suspend fun logout(): Result<Unit>
    suspend fun logoutAll(): Result<Unit>
    suspend fun deleteAccount(password: String?): Result<Unit>
    suspend fun fetchCurrentUser(): Result<UserProfile>
    suspend fun fetchOrganizations(): Result<List<Organization>>
    suspend fun selectOrganization(organization: Organization)
    suspend fun requestPasswordReset(email: String): Result<String>
    suspend fun verifyPasswordResetOtp(email: String, otp: String): Result<String>
    suspend fun confirmPasswordReset(resetToken: String, newPassword: String): Result<String>
    fun clearSession()
}
