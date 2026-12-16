package com.example.khlink.core.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/** Публичное представление сообщения (PublicMessage). */
data class MessageDto(
    val id: String? = null,
    @SerializedName("chat_id") val chatId: String? = null,
    @SerializedName("sender_id") val senderId: String? = null,
    /** text | voice | image | video | document */
    val type: String? = null,
    val text: String? = null,
    @SerializedName("media_url") val mediaUrl: String? = null,
    @SerializedName("reply_to_id") val replyToId: String? = null,
    @SerializedName("reply_preview") val replyPreview: String? = null,
    val reactions: JsonElement? = null,
    val pinned: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("edited_at") val editedAt: String? = null,
    @SerializedName("edit_version") val editVersion: Int? = null,
    @SerializedName("deleted_for_all_at") val deletedForAllAt: String? = null,
    @SerializedName("scheduled_at") val scheduledAt: String? = null,
    val status: String? = null,
    @SerializedName("read_by") val readBy: JsonElement? = null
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
    val count: Int? = null,
    val users: JsonElement? = null
)
