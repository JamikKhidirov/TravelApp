package com.example.khlink.core.media.waveform

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Локальный кэш waveform и длительности голосовых сообщений.
 *
 * Бэкенд не принимает и не возвращает waveform/duration, поэтому для своих
 * отправленных записей храним их на устройстве по media_url и id сообщения,
 * а для входящих используем детерминированную fallback-волну и длительность
 * из MediaMetadataRetriever/MediaPlayer.
 */
@Singleton
class VoiceWaveformStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val waveformCache = ConcurrentHashMap<String, List<Float>>()
    private val durationCache = ConcurrentHashMap<String, Int>()

    fun waveform(
        mediaUrl: String?,
        messageId: String?,
        bars: Int = VoiceWaveformGenerator.DEFAULT_BARS
    ): List<Float> {
        val keys = keys(mediaUrl, messageId)
        keys.forEach { key ->
            waveformCache[key]?.let { return it }
        }
        keys.forEach { key ->
            val raw = prefs.getString(WAVE_PREFIX + key, null)
            if (!raw.isNullOrBlank()) {
                val parsed = raw.split(',')
                    .mapNotNull { it.trim().toIntOrNull() }
                    .map { (it / 1000f).coerceIn(0f, 1f) }
                if (parsed.isNotEmpty()) {
                    val normalized = VoiceWaveformGenerator.normalize(parsed, bars)
                    waveformCache[key] = normalized
                    return normalized
                }
            }
        }
        val seed = mediaUrl?.takeIf { it.isNotBlank() }
            ?: messageId?.takeIf { it.isNotBlank() }
            ?: "voice"
        val generated = VoiceWaveformGenerator.fallback(seed, bars)
        keys.firstOrNull()?.let { waveformCache.putIfAbsent(it, generated) }
        return generated
    }

    fun durationMs(mediaUrl: String?, messageId: String?): Int? {
        val keys = keys(mediaUrl, messageId)
        keys.forEach { key ->
            durationCache[key]?.let { return it }
        }
        keys.forEach { key ->
            val stored = prefs.getInt(DURATION_PREFIX + key, 0)
            if (stored > 0) {
                durationCache[key] = stored
                return stored
            }
        }
        return null
    }

    fun remember(
        mediaUrl: String?,
        messageId: String?,
        amplitudes: List<Float>,
        durationMs: Int?
    ) {
        val keys = keys(mediaUrl, messageId)
        if (keys.isEmpty()) return
        val normalized = VoiceWaveformGenerator.normalize(amplitudes)
        val encoded = normalized.joinToString(",") { (it * 1000f).toInt().coerceIn(0, 1000).toString() }
        val editor = prefs.edit()
        keys.forEach { key ->
            waveformCache[key] = normalized
            editor.putString(WAVE_PREFIX + key, encoded)
            if (durationMs != null && durationMs > 0) {
                durationCache[key] = durationMs
                editor.putInt(DURATION_PREFIX + key, durationMs)
            }
        }
        editor.apply()
    }

    fun saveDuration(mediaUrl: String?, messageId: String?, durationMs: Int) {
        if (durationMs <= 0) return
        val keys = keys(mediaUrl, messageId)
        if (keys.isEmpty()) return
        val editor = prefs.edit()
        keys.forEach { key ->
            durationCache[key] = durationMs
            editor.putInt(DURATION_PREFIX + key, durationMs)
        }
        editor.apply()
    }

    private fun keys(mediaUrl: String?, messageId: String?): List<String> {
        val result = ArrayList<String>(2)
        mediaUrl?.takeIf { it.isNotBlank() }?.let { result += "url:" + it.hashCode() + ":" + it.length }
        messageId?.takeIf { it.isNotBlank() }?.let { result += "id:$it" }
        return result
    }

    private companion object {
        const val PREFS = "khlink_voice_meta"
        const val WAVE_PREFIX = "wave_"
        const val DURATION_PREFIX = "dur_"
    }
}
