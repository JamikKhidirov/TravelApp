package com.example.khlink.core.data.remote.dto

import com.google.gson.annotations.SerializedName

data class UserDto(
    val id: String? = null,
    val username: String? = null,
    @SerializedName("display_name") val displayName: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val bio: String? = null,
    val status: String? = null,
    @SerializedName("is_online") val isOnline: Boolean? = null,
    val online: Boolean? = null,
    @SerializedName("last_seen") val lastSeen: String? = null,
    val role: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class UpdateProfileRequest(
    @SerializedName("display_name") val displayName: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    val bio: String? = null
)

data class UserSettingsDto(
    val theme: String? = null,
    val language: String? = null,
    @SerializedName("notifications_enabled") val notificationsEnabled: Boolean? = null,
    @SerializedName("online_visible") val onlineVisible: Boolean? = null
)

data class UpdateSettingsRequest(
    val theme: String? = null,
    val language: String? = null,
    @SerializedName("notifications_enabled") val notificationsEnabled: Boolean? = null,
    @SerializedName("online_visible") val onlineVisible: Boolean? = null
)

data class StatusRequest(
    val status: String
)

data class BlockRequest(
    @SerializedName("user_id") val userId: String
)

data class PresenceDto(
    @SerializedName("user_id") val userId: String? = null,
    val online: Boolean? = null,
    @SerializedName("is_online") val isOnline: Boolean? = null,
    @SerializedName("last_seen") val lastSeen: String? = null
)
