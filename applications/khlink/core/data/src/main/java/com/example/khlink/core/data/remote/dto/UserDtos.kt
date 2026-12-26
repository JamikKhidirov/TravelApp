package com.example.khlink.core.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Публичное представление пользователя Jeogram-Go (PublicUser). */
data class UserDto(
    val id: String? = null,
    val username: String? = null,
    @SerializedName("display_name") val displayName: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    val email: String? = null,
    val phone: String? = null,
    @SerializedName("email_verified") val emailVerified: Boolean? = null,
    @SerializedName("phone_verified") val phoneVerified: Boolean? = null,
    @SerializedName("two_factor_enabled") val twoFactorEnabled: Boolean? = null,
    @SerializedName("status", alternate = ["account_status"])
    val status: String? = null,
    @SerializedName("last_seen_at", alternate = ["last_seen", "lastSeen", "lastSeenAt"])
    val lastSeenAt: String? = null,
    @SerializedName("online", alternate = ["is_online", "isOnline"])
    val isOnline: Boolean? = null,
    val role: String? = null,
    val bio: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

/** PUT /user/profile: backend принимает только эти три поля. */
data class UpdateProfileRequest(
    @SerializedName("display_name") val displayName: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null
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

/** Элемент GET /user/devices. */
data class DeviceTokenDto(
    val platform: String? = null,
    @SerializedName("device_model") val deviceModel: String? = null,
    @SerializedName("os_version") val osVersion: String? = null,
    @SerializedName("app_version") val appVersion: String? = null,
    val locale: String? = null,
    val timezone: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)
