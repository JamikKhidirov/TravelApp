package com.example.khlink.core.domain.model

/**
 * Присутствие пользователя: онлайн-флаг и время последнего визита (ISO-8601).
 */
data class UserPresence(
    val userId: String,
    val isOnline: Boolean = false,
    val lastSeen: String? = null
)
