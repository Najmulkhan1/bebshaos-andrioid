package com.bebshaos.app.domain.repository

import com.bebshaos.app.domain.model.AppUpdateInfo

interface AppUpdateRepository {
    suspend fun checkForUpdate(): Result<AppUpdateInfo?>
}
