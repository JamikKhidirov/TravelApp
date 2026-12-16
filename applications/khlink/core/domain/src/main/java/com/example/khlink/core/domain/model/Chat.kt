package com.example.khlink.core.domain.model

enum class ChatType { PRIVATE, GROUP, UNKNOWN }

data class Chat(
    val id: String,
    val type: ChatType = ChatType.UNKNOWN,
    val title: String = "",
    val avatarUrl: String? = null,
    val participants: List<User> = emptyList(),
    val encryption: String = "none",
    val lastMessage: Message? = null,
    val unreadCount: Int = 0,
    val isMuted: Boolean = false,
    val isPinned: Boolean = false,
    val updatedAt: String? = null
) {
    /** Собеседник в личном чате (все, кроме текущего пользователя). */
    fun peer(currentUserId: String?): User? =
        participants.firstOrNull { it.id != currentUserId } ?: participants.firstOrNull()

    fun displayTitle(currentUserId: String?): String =
        title.ifBlank { peer(currentUserId)?.shownName ?: "Чат" }

    fun displayAvatar(currentUserId: String?): String? =
        avatarUrl ?: peer(currentUserId)?.avatarUrl

    fun isGroup(): Boolean = type == ChatType.GROUP

    fun isE2ee(): Boolean = encryption.equals("e2ee", ignoreCase = true)
}
