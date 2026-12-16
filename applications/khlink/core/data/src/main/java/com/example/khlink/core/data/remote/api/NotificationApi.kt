package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import com.example.khlink.core.data.remote.dto.MarkNotificationsReadRequest
import com.example.khlink.core.data.remote.dto.RegisterDeviceRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** Уведомления, счётчик непрочитанного и push-устройства. */
interface NotificationApi {

    @GET("notifications")
    suspend fun notifications(): JsonEnvelope

    @GET("notifications/unread-count")
    suspend fun unreadCount(): JsonEnvelope

    @POST("notifications/read")
    suspend fun markRead(@Body request: MarkNotificationsReadRequest): JsonEnvelope

    @DELETE("notifications/{id}")
    suspend fun delete(@Path("id") notificationId: String): JsonEnvelope

    @DELETE("notifications")
    suspend fun clear(): JsonEnvelope

    @POST("notifications/device")
    suspend fun registerDevice(@Body request: RegisterDeviceRequest): JsonEnvelope
}
