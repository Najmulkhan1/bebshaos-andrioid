package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String
)

@Serializable
data class GoogleLoginRequestDto(
    val idToken: String
)

@Serializable
data class RegisterRequestDto(
    val name: String,
    val email: String,
    val password: String
)

@Serializable
data class RegisterResponseDto(
    val message: String? = null,
    val userId: String
)

@Serializable
data class VerifyOtpRequestDto(
    val userId: String,
    val otp: String
)

@Serializable
data class ResendOtpRequestDto(
    val userId: String
)

@Serializable
data class CreateOrganizationRequestDto(
    val name: String,
    val businessType: String? = null
)

@Serializable
data class RefreshTokenRequestDto(
    val sessionId: String,
    val refreshToken: String
)

@Serializable
data class AuthResponseDto(
    val message: String? = null,
    val accessToken: String,
    val refreshToken: String
)

@Serializable
data class UserMeDto(
    val id: String,
    val name: String? = null,
    val email: String,
    val emailVerifiedAt: String? = null,
    val status: String? = null,
    val isPlatformAdmin: Boolean = false
)

@Serializable
data class MessageResponseDto(
    val message: String? = null
)

@Serializable
data class ApiEnvelope<T>(
    val success: Boolean? = null,
    val message: String? = null,
    val data: T? = null
)

@Serializable
data class OrganizationMemberDto(
    val status: String? = null,
    val joinedAt: String? = null,
    val role: RoleDto? = null
)

@Serializable
data class RoleDto(
    val id: String? = null,
    val name: String? = null
)

@Serializable
data class OrganizationDto(
    val id: String,
    val name: String,
    val slug: String,
    val status: String,
    val businessType: String = "RETAIL",
    val members: List<OrganizationMemberDto>? = null
)

@Serializable
data class PasswordResetRequestDto(
    val email: String
)

@Serializable
data class PasswordResetVerifyDto(
    val email: String,
    val otp: String
)

@Serializable
data class PasswordResetVerifyResponseDto(
    val message: String? = null,
    val resetToken: String
)

@Serializable
data class PasswordResetConfirmDto(
    val resetToken: String,
    val newPassword: String
)

@Serializable
data class DeleteAccountRequestDto(
    val password: String? = null
)
