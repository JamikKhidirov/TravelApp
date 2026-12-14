package com.example.khlink.domain.model

data class Contact(
    val user: User,
    val addedAt: String? = null,
    val isRequest: Boolean = false
)
