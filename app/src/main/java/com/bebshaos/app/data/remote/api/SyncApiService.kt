package com.bebshaos.app.data.remote.api

import com.bebshaos.app.data.remote.dto.SyncDownloadEnvelopeDto
import com.bebshaos.app.data.remote.dto.SyncUploadEnvelopeDto
import com.bebshaos.app.data.remote.dto.SyncUploadRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SyncApiService {

    @POST("organizations/{organizationId}/sync/upload")
    suspend fun uploadBatch(
        @Path("organizationId") organizationId: String,
        @Body request: SyncUploadRequestDto,
        @Header("x-organization-id") orgHeader: String = organizationId
    ): Response<SyncUploadEnvelopeDto>

    @GET("organizations/{organizationId}/sync/download")
    suspend fun downloadChanges(
        @Path("organizationId") organizationId: String,
        @Query("since") since: String? = null,
        @Query("limit") limit: Int = 100,
        @Header("x-organization-id") orgHeader: String = organizationId
    ): Response<SyncDownloadEnvelopeDto>
}
