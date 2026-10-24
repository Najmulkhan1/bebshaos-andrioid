package com.bebshaos.app.domain.model

data class Organization(
    val id: String,
    val name: String,
    val slug: String,
    val status: String,
    val roleName: String? = null
)
