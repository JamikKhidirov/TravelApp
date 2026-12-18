package com.example.khlink.core.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/** Публичное представление чата (PublicChat). */
data class ChatDto(
    val id: String? = null,
    /** private | group */
    val type: String? = null,
    val title: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    val encryption: String? = null,
    /** Массив UUID участников. */
    val participants: JsonElement? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class CreatePrivateChatRequest(
    @SerializedName("user_id") val userId: String
)

data class CreateGroupChatRequest(
    val title: String,
    @SerializedName("participant_ids") val participantIds: List<String>,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)

data class UpdateChatRequest(
    val title: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)

data class AddParticipantRequest(
    @SerializedName("user_id") val userId: String
)
