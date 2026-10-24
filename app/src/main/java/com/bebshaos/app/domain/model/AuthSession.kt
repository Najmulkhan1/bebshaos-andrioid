package com.bebshaos.app.domain.model

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val sessionId: String,
    val user: UserProfile? = null,
    val activeOrganizationId: String? = null
)
