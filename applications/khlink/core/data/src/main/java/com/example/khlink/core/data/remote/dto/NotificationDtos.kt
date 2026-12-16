package com.example.khlink.core.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Публичное представление уведомления (PublicNotification). */
data class NotificationDto(
    val id: String? = null,
    @SerializedName("chat_id") val chatId: String? = null,
    @SerializedName("message_id") val messageId: String? = null,
    val title: String? = null,
    val body: String? = null,
    val type: String? = null,
    val read: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

/** Пустой список ids означает «отметить все». */
data class MarkNotificationsReadRequest(
    val ids: List<String> = emptyList()
)

data class RegisterDeviceRequest(
    /** ios | android | web */
    val platform: String = "android",
    val token: String,
    @SerializedName("device_model") val deviceModel: String? = null,
    @SerializedName("os_version") val osVersion: String? = null,
    @SerializedName("app_version") val appVersion: String? = null,
    val locale: String? = null,
    val timezone: String? = null
)
