package com.example.khlink.core.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class MessageDto(
    val id: String? = null,
    @SerializedName("chat_id") val chatId: String? = null,
    @SerializedName("sender_id") val senderId: String? = null,
    /** Объект пользователя, если сервер его прислал. */
    val sender: JsonElement? = null,
    /** text | voice | image | video | document */
    val type: String? = null,
    val text: String? = null,
    @SerializedName("media_url") val mediaUrl: String? = null,
    @SerializedName("duration_sec") val durationSec: Int? = null,
    @SerializedName("reply_to") val replyTo: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
    @SerializedName("edited_at") val editedAt: String? = null,
    @SerializedName("is_read") val isRead: Boolean? = null,
    val status: String? = null,
    val reactions: JsonElement? = null,
    @SerializedName("is_deleted") val isDeleted: Boolean? = null
)

data class SendMessageRequest(
    @SerializedName("chat_id") val chatId: String,
    val type: String = "text",
    val text: String? = null,
    @SerializedName("media_url") val mediaUrl: String? = null,
    @SerializedName("reply_to") val replyTo: String? = null,
    @SerializedName("scheduled_at") val scheduledAt: String? = null
)

data class EditMessageRequest(
    val text: String
)

data class ForwardRequest(
    @SerializedName("chat_id") val chatId: String
)

data class ReactRequest(
    val emoji: String
)

data class MarkReadRequest(
    @SerializedName("message_ids") val messageIds: List<String>
)

data class ReactionDto(
    val emoji: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    val count: Int? = null
)
