package com.example.khlink.core.domain.model

data class NotificationItem(
    val id: String,
    val title: String = "",
    val body: String = "",
    val type: String? = null,
    val chatId: String? = null,
    val messageId: String? = null,
    val isRead: Boolean = false,
    val createdAt: String? = null
)
