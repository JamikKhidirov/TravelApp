package com.example.khlink.core.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class AddContactRequest(
    @SerializedName("user_id") val userId: String
)

data class ContactDto(
    val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    /** Полный объект пользователя, если сервер его прислал. */
    val user: JsonElement? = null,
    val username: String? = null,
    @SerializedName("display_name") val displayName: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    @SerializedName("is_online") val isOnline: Boolean? = null,
    val online: Boolean? = null,
    val status: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)
