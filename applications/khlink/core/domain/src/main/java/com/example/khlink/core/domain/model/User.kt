package com.example.khlink.core.domain.model

/**
 * Пользователь khLink. displayName/username/avatar могут быть пустыми —
 * UI всегда показывает [shownName] и рисует инициалы, если аватарки нет.
 */
data class User(
    val id: String,
    val username: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val bio: String? = null,
    val status: String? = null,
    val isOnline: Boolean = false,
    val lastSeen: String? = null,
    val role: String? = null,
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false,
    val twoFactorEnabled: Boolean = false
) {
    val shownName: String
        get() = displayName.ifBlank { username }.ifBlank { "Пользователь" }

    val initials: String
        get() = shownName
            .split(" ", "_", ".")
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "K" }
}
