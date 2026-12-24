package com.example.khlink.core.domain.model

data class CallRecord(
    val id: String,
    val chatId: String? = null,
    val initiatorId: String? = null,
    val peerName: String = "Собеседник",
    val peerAvatar: String? = null,
    val isVideo: Boolean = false,
    val isIncoming: Boolean = true,
    val isMissed: Boolean = false,
    val isGroup: Boolean = false,
    val startedAt: String? = null,
    val durationSec: Int? = null,
    val status: String? = null,
    val recordingUrl: String? = null
) {
    val isActive: Boolean
        get() = status.equals("active", ignoreCase = true)
}

/** Созданный звонок LiveKit: запись звонка + параметры комнаты. */
data class CallSession(
    val call: CallRecord,
    val roomName: String,
    val clientUrl: String? = null
)

/** Токен и адрес LiveKit-комнаты для подключения участника. */
data class CallToken(
    val token: String,
    val roomName: String,
    val clientUrl: String? = null
)
