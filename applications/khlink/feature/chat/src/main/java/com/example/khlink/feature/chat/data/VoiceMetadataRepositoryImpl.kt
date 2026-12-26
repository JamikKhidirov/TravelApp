package com.example.khlink.feature.chat.data

import com.example.khlink.core.media.metadata.VoiceMetadataResolver
import com.example.khlink.core.media.waveform.VoiceWaveformStore
import com.example.khlink.feature.chat.domain.VoiceMetadata
import com.example.khlink.feature.chat.domain.VoiceMetadataRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VoiceMetadataRepositoryImpl @Inject constructor(
    private val store: VoiceWaveformStore,
    private val resolver: VoiceMetadataResolver
) : VoiceMetadataRepository {

    override fun metadata(mediaUrl: String?, messageId: String?, durationSec: Int?): VoiceMetadata {
        val storedDuration = store.durationMs(mediaUrl, messageId)
        val fallbackDuration = durationSec?.takeIf { it > 0 }?.times(1000)
        return VoiceMetadata(
            durationMs = storedDuration ?: fallbackDuration,
            amplitudes = store.waveform(mediaUrl, messageId)
        )
    }

    override fun remember(
        mediaUrl: String?,
        messageId: String?,
        amplitudes: List<Float>,
        durationMs: Int?
    ) {
        store.remember(
            mediaUrl = mediaUrl,
            messageId = messageId,
            amplitudes = amplitudes,
            durationMs = durationMs?.takeIf { it > 0 }
        )
    }

    override fun saveDuration(mediaUrl: String?, messageId: String?, durationMs: Int) {
        store.saveDuration(mediaUrl, messageId, durationMs)
    }

    override suspend fun resolveDurationMs(mediaUrl: String): Int? = resolver.resolveDurationMs(mediaUrl)
}
