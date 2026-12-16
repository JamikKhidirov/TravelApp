package com.example.khlink.feature.calls

import kotlinx.coroutines.flow.StateFlow

/**
 * Порт медиа-движка звонков.
 *
 * Presentation/ViewModel не зависят от LiveKit SDK: конкретная реализация
 * ([com.example.khlink.feature.calls.media.LiveKitCallMediaClient]) скрыта за
 * этим интерфейсом и подставляется через Hilt.
 */
interface CallMediaClient {
    val state: StateFlow<CallMediaState>

    suspend fun connect(url: String, token: String, video: Boolean)
    suspend fun setMicrophoneEnabled(enabled: Boolean)
    suspend fun setCameraEnabled(enabled: Boolean)
    fun setSpeakerEnabled(enabled: Boolean)
    fun switchCamera()
    fun disconnect()
}

enum class CallMediaConnection { DISCONNECTED, CONNECTING, CONNECTED, FAILED }

/** Обёртка над нативным видеотреком, чтобы изолировать UI от SDK. */
class CallVideoTrack(val native: Any)

data class CallMediaParticipant(
    val id: String,
    val name: String,
    val isSpeaking: Boolean = false,
    val isLocal: Boolean = false,
    val videoTrack: CallVideoTrack? = null
)

data class CallMediaState(
    val connection: CallMediaConnection = CallMediaConnection.DISCONNECTED,
    val participants: List<CallMediaParticipant> = emptyList(),
    val localVideoTrack: CallVideoTrack? = null,
    val error: String? = null
)
