package com.example.khlink.core.domain.model

enum class MessageType { TEXT, VOICE, IMAGE, VIDEO, DOCUMENT, UNKNOWN }

data class MessageReaction(
    val emoji: String,
    val count: Int = 1
)

data class Message(
    val id: String,
    val chatId: String,
    val senderId: String = "",
    val senderName: String? = null,
    val senderAvatar: String? = null,
    val type: MessageType = MessageType.TEXT,
    val text: String = "",
    val mediaUrl: String? = null,
    val durationSec: Int? = null,
    val replyTo: String? = null,
    val createdAt: String? = null,
    val isRead: Boolean = false,
    val isDeleted: Boolean = false,
    val reactions: List<MessageReaction> = emptyList()
) {
    fun isMine(currentUserId: String?): Boolean =
        !senderId.isNullOrBlank() && senderId == currentUserId
}
