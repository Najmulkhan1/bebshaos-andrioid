package com.bebshaos.app.data.remote.api

import com.bebshaos.app.data.remote.dto.NotificationDto
import com.bebshaos.app.data.remote.dto.NotificationListResponse
import com.bebshaos.app.data.remote.dto.UnreadCountResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface NotificationApiService {

    @GET("notifications")
    suspend fun getNotifications(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("unreadOnly") unreadOnly: Boolean? = null
    ): Response<NotificationListResponse>

    @GET("notifications/unread-count")
    suspend fun getUnreadCount(): Response<UnreadCountResponse>

    @PATCH("notifications/{id}/read")
    suspend fun markAsRead(
        @Path("id") id: String
    ): Response<NotificationDto>

    @POST("notifications/mark-all-read")
    suspend fun markAllAsRead(): Response<Unit>
}
