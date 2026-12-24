package com.example.khlink.core.domain.model

data class UserSettings(
    val theme: String = "system",
    val language: String = "ru",
    val notificationsEnabled: Boolean = true,
    val onlineVisible: Boolean = true
)
