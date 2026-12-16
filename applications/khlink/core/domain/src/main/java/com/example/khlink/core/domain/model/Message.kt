package com.example.khlink.core.domain.model

enum class MessageType { TEXT, VOICE, IMAGE, VIDEO, DOCUMENT, UNKNOWN }

data class MessageReaction(
    val emoji: String,
    val count: Int = 1,
    val users: List<String> = emptyList()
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
    val replyPreview: String? = null,
    val createdAt: String? = null,
    val isRead: Boolean = false,
    val isDeleted: Boolean = false,
    val isEdited: Boolean = false,
    val isPinned: Boolean = false,
    val deletedForAllAt: String? = null,
    val scheduledAt: String? = null,
    val status: String? = null,
    val readBy: List<String> = emptyList(),
    val reactions: List<MessageReaction> = emptyList()
) {
    fun isMine(currentUserId: String?): Boolean =
        !senderId.isNullOrBlank() && senderId == currentUserId

    /**
     * Применяет к сообщению одно событие `message.read`.
     *
     * Для своего сообщения «прочитано» означает, что его прочитал любой
     * участник, кроме отправителя (в личном чате — собеседник; в группе —
     * хотя бы один другой участник). Для входящего — что среди читателей
     * есть текущий пользователь.
     */
    fun applyReadReceipt(readerId: String, currentUserId: String?): Message {
        if (readerId.isBlank()) return this
        val updatedReadBy = (readBy + readerId).distinct()
        val read = when {
            isMine(currentUserId) -> updatedReadBy.any { reader ->
                reader.isNotBlank() && reader != senderId && reader != currentUserId
            }

            currentUserId != null -> updatedReadBy.contains(currentUserId)
            else -> isRead
        }
        if (updatedReadBy == readBy && read == isRead) return this
        return copy(readBy = updatedReadBy, isRead = isRead || read)
    }
}
