package com.example.khlink.core.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class ChatDto(
    val id: String? = null,
    /** private | group */
    val type: String? = null,
    val title: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null,
    /** Может быть массивом пользователей или участников с вложенным user. */
    val participants: JsonElement? = null,
    /** Может быть объектом сообщения или краткой строкой. */
    @SerializedName("last_message") val lastMessage: JsonElement? = null,
    @SerializedName("unread_count") val unreadCount: Int? = null,
    @SerializedName("is_muted") val isMuted: Boolean? = null,
    val muted: Boolean? = null,
    @SerializedName("is_pinned") val isPinned: Boolean? = null,
    val pinned: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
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

data class ParticipantDto(
    val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    val user: UserDto? = null,
    val role: String? = null,
    val username: String? = null,
    @SerializedName("display_name") val displayName: String? = null,
    @SerializedName("avatar_url") val avatarUrl: String? = null
)
