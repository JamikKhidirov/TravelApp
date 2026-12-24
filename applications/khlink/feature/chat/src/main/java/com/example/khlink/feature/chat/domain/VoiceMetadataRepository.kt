package com.example.khlink.feature.chat.domain

/** Метаданные голосового сообщения, которых нет в ответе backend. */
data class VoiceMetadata(
    val durationMs: Int?,
    val amplitudes: List<Float>
)

/**
 * Доменный порт локальных метаданных голосовых сообщений.
 *
 * Бэкенд не хранит waveform и длительность, поэтому свои записи кэшируются
 * на устройстве, а длительность входящих резолвится из самого аудиофайла.
 */
interface VoiceMetadataRepository {
    fun metadata(mediaUrl: String?, messageId: String?, durationSec: Int? = null): VoiceMetadata

    fun remember(
        mediaUrl: String?,
        messageId: String?,
        amplitudes: List<Float>,
        durationMs: Int?
    )

    fun saveDuration(mediaUrl: String?, messageId: String?, durationMs: Int)

    suspend fun resolveDurationMs(mediaUrl: String): Int?
}
