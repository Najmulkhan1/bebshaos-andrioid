package com.bebshaos.app.data.remote.api

import com.bebshaos.app.data.remote.dto.ApiEnvelope
import com.bebshaos.app.data.remote.dto.AppUpdateDto
import retrofit2.http.GET
import retrofit2.http.Query

interface AppUpdateApiService {

    @GET("app/check-update")
    suspend fun checkUpdate(
        @Query("platform") platform: String = "android",
        @Query("currentVersionCode") currentVersionCode: Int,
        @Query("currentVersionName") currentVersionName: String
    ): ApiEnvelope<AppUpdateDto>
}
