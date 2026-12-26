package com.example.khlink.core.media.player

import kotlinx.coroutines.flow.StateFlow

/** Состояние воспроизведения голосового сообщения (одно активное на чат/приложение). */
data class VoicePlaybackState(
    val messageId: String? = null,
    val url: String? = null,
    val isPreparing: Boolean = false,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0
)

/** Порт воспроизведения голосовых сообщений. */
interface VoicePlayer {
    val state: StateFlow<VoicePlaybackState>

    fun toggle(messageId: String, url: String, knownDurationMs: Int? = null)
    fun seekTo(messageId: String, fraction: Float)
    fun stop()
}
