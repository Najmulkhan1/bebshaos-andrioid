package com.bebshaos.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AppUpdateDto(
    @SerialName("isUpdateAvailable") val isUpdateAvailable: Boolean = false,
    @SerialName("latestVersionCode") val latestVersionCode: Int = 1,
    @SerialName("latestVersionName") val latestVersionName: String = "1.0.0",
    @SerialName("minSupportedVersionCode") val minSupportedVersionCode: Int = 1,
    @SerialName("isForceUpdate") val isForceUpdate: Boolean = false,
    @SerialName("title") val title: String? = null,
    @SerialName("releaseNotes") val releaseNotes: String? = null,
    @SerialName("downloadUrl") val downloadUrl: String? = null,
    @SerialName("playStoreUrl") val playStoreUrl: String? = null,
    @SerialName("source") val source: String = "website"
)
