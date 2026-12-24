package com.example.khlink.core.media.recorder

import kotlinx.coroutines.flow.StateFlow

/** Текущее состояние записи голоса для live-индикации в UI. */
data class RecordingProgress(
    val elapsedMs: Long = 0L,
    val amplitudes: List<Float> = emptyList()
)

/** Готовый результат записи: файл в памяти, длительность и амплитуды волны. */
data class VoiceRecording(
    val fileName: String,
    val mimeType: String,
    val bytes: ByteArray,
    val durationMs: Long,
    val amplitudes: List<Float>
)

/**
 * Порт записи голосового сообщения.
 * Реализация скрыта в core:media, поэтому фича чата не зависит от MediaRecorder.
 */
interface VoiceRecorder {
    val isRecording: StateFlow<Boolean>
    val progress: StateFlow<RecordingProgress>

    fun start(): Result<Unit>
    fun stop(): Result<VoiceRecording>
    fun cancel()
}
