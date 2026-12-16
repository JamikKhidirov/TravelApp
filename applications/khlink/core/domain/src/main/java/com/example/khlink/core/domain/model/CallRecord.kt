package com.example.khlink.core.domain.model

data class CallRecord(
    val id: String,
    val chatId: String? = null,
    val peerName: String = "Собеседник",
    val peerAvatar: String? = null,
    val isVideo: Boolean = false,
    val isIncoming: Boolean = true,
    val isMissed: Boolean = false,
    val startedAt: String? = null,
    val durationSec: Int? = null,
    val status: String? = null,
    val recordingUrl: String? = null
)
