package com.example.khlink.domain.model

data class NotificationItem(
    val id: String,
    val title: String = "",
    val body: String = "",
    val type: String? = null,
    val isRead: Boolean = false,
    val createdAt: String? = null
)
