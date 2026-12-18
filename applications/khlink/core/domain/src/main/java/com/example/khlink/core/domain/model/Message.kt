package com.example.khlink.core.domain.model

enum class MessageType { TEXT, VOICE, IMAGE, VIDEO, DOCUMENT, UNKNOWN }

/** Статус доставки исходящего сообщения для галочек в UI. */
enum class MessageDeliveryState {
    /** Ещё отправляется (pending) — одна галочка. */
    SENDING,

    /** Отправлено на сервер — две галочки. */
    SENT,

    /** Прочитано получателем — две галочки синего цвета. */
    READ
}

data class MessageReaction(
    val emoji: String,
    val count: Int = 1,
    val users: List<String> = emptyList()
)

/**
 * Оптимистично переключает реакцию [emoji] для пользователя [userId]:
 * добавляет/убирает его в [MessageReaction.users] и пересчитывает [MessageReaction.count].
 */
fun List<MessageReaction>.toggleReaction(emoji: String, userId: String?): List<MessageReaction> {
    val actor = userId?.takeIf { it.isNotBlank() } ?: "me"
    val existing = firstOrNull { it.emoji == emoji }
    val users = existing?.users.orEmpty()
    return when {
        existing == null -> this + MessageReaction(
            emoji = emoji,
            count = 1,
            users = listOf(actor)
        )

        users.contains(actor) -> {
            val nextUsers = users.filterNot { it == actor }
            val nextCount = maxOf((existing.count - 1).coerceAtLeast(0), nextUsers.size)
            if (nextCount <= 0) {
                filterNot { it.emoji == emoji }
            } else {
                map {
                    if (it.emoji == emoji) {
                        it.copy(count = nextCount, users = nextUsers)
                    } else {
                        it
                    }
                }
            }
        }

        else -> {
            val nextUsers = (users + actor).distinct()
            val nextCount = maxOf(existing.count + 1, nextUsers.size)
            map {
                if (it.emoji == emoji) {
                    it.copy(count = nextCount, users = nextUsers)
                } else {
                    it
                }
            }
        }
    }
}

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
    val reactions: List<MessageReaction> = emptyList(),
    /** Локальное optimistic-сообщение ещё отправляется на сервер. */
    val isSending: Boolean = false
) {
    fun isMine(currentUserId: String?): Boolean =
        !senderId.isNullOrBlank() && senderId == currentUserId

    val deliveryState: MessageDeliveryState
        get() = when {
            isRead -> MessageDeliveryState.READ
            isSending || status.equals("sending", ignoreCase = true) ||
                status.equals("pending", ignoreCase = true) ||
                status.equals("failed", ignoreCase = true) -> MessageDeliveryState.SENDING

            else -> MessageDeliveryState.SENT
        }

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
