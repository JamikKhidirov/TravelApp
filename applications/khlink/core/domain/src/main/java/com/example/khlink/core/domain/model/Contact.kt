package com.example.khlink.core.domain.model

data class Contact(
    val user: User,
    val addedAt: String? = null,
    val isRequest: Boolean = false
)
