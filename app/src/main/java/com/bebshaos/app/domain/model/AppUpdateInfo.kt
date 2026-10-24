package com.bebshaos.app.domain.model

data class AppUpdateInfo(
    val isUpdateAvailable: Boolean,
    val latestVersionCode: Int,
    val latestVersionName: String,
    val minSupportedVersionCode: Int,
    val isForceUpdate: Boolean,
    val title: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val playStoreUrl: String,
    val source: String
)
