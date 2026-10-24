package com.bebshaos.app.domain.model

data class UserProfile(
    val id: String,
    val name: String?,
    val email: String,
    val emailVerifiedAt: String? = null,
    val status: String? = null,
    val isPlatformAdmin: Boolean = false
)
