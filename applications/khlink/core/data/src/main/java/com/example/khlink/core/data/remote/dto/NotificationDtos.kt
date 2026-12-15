package com.example.khlink.core.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class NotificationDto(
    val id: String? = null,
    val type: String? = null,
    val title: String? = null,
    val body: String? = null,
    val text: String? = null,
    @SerializedName("is_read") val isRead: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    val data: JsonElement? = null
)

data class MarkNotificationsReadRequest(
    val ids: List<String>
)
