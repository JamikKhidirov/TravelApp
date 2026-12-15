package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import com.example.khlink.core.data.remote.dto.MarkNotificationsReadRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST

/** Уведомления и счётчик непрочитанного. */
interface NotificationApi {

    @GET("notifications")
    suspend fun notifications(): JsonEnvelope

    @GET("notifications/unread-count")
    suspend fun unreadCount(): JsonEnvelope

    @POST("notifications/read")
    suspend fun markRead(@Body request: MarkNotificationsReadRequest): JsonEnvelope

    @DELETE("notifications")
    suspend fun clear(): JsonEnvelope
}
