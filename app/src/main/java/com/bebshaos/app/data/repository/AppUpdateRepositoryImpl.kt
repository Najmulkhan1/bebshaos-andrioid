package com.bebshaos.app.data.repository

import com.bebshaos.app.BuildConfig
import com.bebshaos.app.data.remote.api.AppUpdateApiService
import com.bebshaos.app.domain.model.AppUpdateInfo
import com.bebshaos.app.domain.repository.AppUpdateRepository

class AppUpdateRepositoryImpl(
    private val apiService: AppUpdateApiService
) : AppUpdateRepository {

    override suspend fun checkForUpdate(): Result<AppUpdateInfo?> {
        return runCatching {
            val response = apiService.checkUpdate(
                platform = "android",
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME
            )
            val dto = response.data ?: return@runCatching null

            // Industry standard: verify server's latestVersionCode against client's local versionCode
            val isUpdateAvailable = dto.isUpdateAvailable || (BuildConfig.VERSION_CODE < dto.latestVersionCode)
            val isForceUpdate = dto.isForceUpdate || (BuildConfig.VERSION_CODE < dto.minSupportedVersionCode)

            if (!isUpdateAvailable) {
                null
            } else {
                AppUpdateInfo(
                    isUpdateAvailable = true,
                    latestVersionCode = dto.latestVersionCode,
                    latestVersionName = dto.latestVersionName,
                    minSupportedVersionCode = dto.minSupportedVersionCode,
                    isForceUpdate = isForceUpdate,
                    title = dto.title?.takeIf { it.isNotBlank() }
                        ?: if (isForceUpdate) "জরুরি আপডেট প্রয়োজন" else "নতুন আপডেট পাওয়া গেছে!",
                    releaseNotes = dto.releaseNotes?.takeIf { it.isNotBlank() }
                        ?: "• নতুন ফিচার এবং পারফরম্যান্স উন্নতি করা হয়েছে",
                    downloadUrl = dto.downloadUrl?.takeIf { it.isNotBlank() }
                        ?: "https://bebshaos.com/downloads/BebshaOS.apk",
                    playStoreUrl = dto.playStoreUrl?.takeIf { it.isNotBlank() }
                        ?: "https://play.google.com/store/apps/details?id=com.bebshaos.app",
                    source = dto.source
                )
            }
        }
    }
}
