package com.bebshaos.app.data.remote.api

import com.bebshaos.app.data.remote.dto.ApiEnvelope
import com.bebshaos.app.data.remote.dto.AuthResponseDto
import com.bebshaos.app.data.remote.dto.CreateOrganizationRequestDto
import com.bebshaos.app.data.remote.dto.DeleteAccountRequestDto
import com.bebshaos.app.data.remote.dto.GoogleLoginRequestDto
import com.bebshaos.app.data.remote.dto.LoginRequestDto
import com.bebshaos.app.data.remote.dto.MessageResponseDto
import com.bebshaos.app.data.remote.dto.OrganizationDto
import com.bebshaos.app.data.remote.dto.PasswordResetConfirmDto
import com.bebshaos.app.data.remote.dto.PasswordResetRequestDto
import com.bebshaos.app.data.remote.dto.PasswordResetVerifyDto
import com.bebshaos.app.data.remote.dto.PasswordResetVerifyResponseDto
import com.bebshaos.app.data.remote.dto.RefreshTokenRequestDto
import com.bebshaos.app.data.remote.dto.RegisterRequestDto
import com.bebshaos.app.data.remote.dto.RegisterResponseDto
import com.bebshaos.app.data.remote.dto.ResendOtpRequestDto
import com.bebshaos.app.data.remote.dto.UserMeDto
import com.bebshaos.app.data.remote.dto.VerifyOtpRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface AuthApiService {

    @POST("auth/login")
    suspend fun login(
        @Body request: LoginRequestDto
    ): Response<ApiEnvelope<AuthResponseDto>>

    @POST("auth/google")
    suspend fun googleLogin(
        @Body request: GoogleLoginRequestDto
    ): Response<ApiEnvelope<AuthResponseDto>>

    @POST("auth/register")
    suspend fun register(
        @Body request: RegisterRequestDto
    ): Response<ApiEnvelope<RegisterResponseDto>>

    @POST("auth/verify-email-otp")
    suspend fun verifyEmailOtp(
        @Body request: VerifyOtpRequestDto
    ): Response<ApiEnvelope<MessageResponseDto>>

    @POST("auth/resend-email-otp")
    suspend fun resendEmailOtp(
        @Body request: ResendOtpRequestDto
    ): Response<ApiEnvelope<MessageResponseDto>>

    @POST("organizations")
    suspend fun createOrganization(
        @Body request: CreateOrganizationRequestDto
    ): Response<ApiEnvelope<OrganizationDto>>

    @POST("auth/refresh")
    suspend fun refresh(
        @Body request: RefreshTokenRequestDto
    ): Response<ApiEnvelope<AuthResponseDto>>

    @POST("auth/logout")
    suspend fun logout(): Response<ApiEnvelope<MessageResponseDto>>

    @POST("auth/logout-all")
    suspend fun logoutAll(): Response<ApiEnvelope<MessageResponseDto>>

    @POST("auth/delete-account")
    suspend fun deleteAccount(
        @Body request: DeleteAccountRequestDto
    ): Response<ApiEnvelope<MessageResponseDto>>

    @GET("auth/me")
    suspend fun getMe(): Response<ApiEnvelope<UserMeDto>>

    @POST("auth/password-reset/request")
    suspend fun requestPasswordReset(
        @Body request: PasswordResetRequestDto
    ): Response<ApiEnvelope<MessageResponseDto>>

    @POST("auth/password-reset/verify-otp")
    suspend fun verifyPasswordResetOtp(
        @Body request: PasswordResetVerifyDto
    ): Response<ApiEnvelope<PasswordResetVerifyResponseDto>>

    @POST("auth/password-reset/confirm")
    suspend fun confirmPasswordReset(
        @Body request: PasswordResetConfirmDto
    ): Response<ApiEnvelope<MessageResponseDto>>

    @GET("organizations")
    suspend fun getOrganizations(): Response<ApiEnvelope<List<OrganizationDto>>>
}
