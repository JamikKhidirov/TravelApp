package com.example.khlink.core.media.metadata

import android.content.Context
import android.media.MediaMetadataRetriever
import com.example.khlink.core.media.waveform.VoiceWaveformStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/** Получение реальной длительности голосового файла по URL. */
interface VoiceMetadataResolver {
    suspend fun resolveDurationMs(mediaUrl: String): Int?
}

@Singleton
class AndroidVoiceMetadataResolver @Inject constructor(
    @Suppress("unused") @ApplicationContext context: Context,
    private val store: VoiceWaveformStore
) : VoiceMetadataResolver {

    override suspend fun resolveDurationMs(mediaUrl: String): Int? {
        if (mediaUrl.isBlank()) return null
        store.durationMs(mediaUrl = mediaUrl, messageId = null)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(mediaUrl, emptyMap())
                    val duration = retriever
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toIntOrNull()
                        ?.takeIf { it > 0 }
                    if (duration != null) {
                        store.saveDuration(mediaUrl, null, duration)
                    }
                    duration
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()
        }
    }
}
