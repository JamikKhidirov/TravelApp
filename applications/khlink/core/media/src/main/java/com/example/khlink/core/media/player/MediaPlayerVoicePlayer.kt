package com.example.khlink.core.media.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Воспроизведение голосовых через [MediaPlayer] с паузой, продолжением и seek. */
@Singleton
class MediaPlayerVoicePlayer @Inject constructor(
    @Suppress("unused") @ApplicationContext private val context: Context
) : VoicePlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(VoicePlaybackState())
    override val state = _state.asStateFlow()

    private var player: MediaPlayer? = null
    private var tickerJob: Job? = null

    override fun toggle(messageId: String, url: String, knownDurationMs: Int?) {
        if (messageId.isBlank() || url.isBlank()) return
        val current = _state.value
        val existing = player
        if (current.messageId == messageId && existing != null) {
            when {
                current.isPreparing -> return
                current.isPlaying -> {
                    runCatching { existing.pause() }
                    tickerJob?.cancel()
                    _state.update { it.copy(isPlaying = false) }
                }

                else -> {
                    val started = runCatching { existing.start() }.isSuccess
                    if (started) {
                        _state.update { it.copy(isPlaying = true) }
                        startTicker()
                    } else {
                        releasePlayer(resetState = true)
                    }
                }
            }
            return
        }

        releasePlayer(resetState = false)
        _state.value = VoicePlaybackState(
            messageId = messageId,
            url = url,
            isPreparing = true,
            positionMs = 0,
            durationMs = knownDurationMs?.takeIf { it > 0 } ?: 0
        )

        val created = MediaPlayer()
        player = created
        try {
            created.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            created.setDataSource(url)
            created.setOnPreparedListener { prepared ->
                if (player !== prepared) return@setOnPreparedListener
                val duration = prepared.duration.takeIf { it > 0 }
                    ?: knownDurationMs?.takeIf { it > 0 }
                    ?: 0
                val started = runCatching { prepared.start() }.isSuccess
                if (!started) {
                    releasePlayer(resetState = true)
                    return@setOnPreparedListener
                }
                _state.update {
                    it.copy(isPreparing = false, isPlaying = true, durationMs = duration)
                }
                startTicker()
            }
            created.setOnCompletionListener { completed ->
                if (player !== completed) return@setOnCompletionListener
                releasePlayer(resetState = true)
            }
            created.setOnErrorListener { failed, _, _ ->
                if (player === failed) {
                    releasePlayer(resetState = true)
                }
                true
            }
            created.prepareAsync()
        } catch (e: Exception) {
            releasePlayer(resetState = true)
        }
    }

    override fun seekTo(messageId: String, fraction: Float) {
        val current = _state.value
        val active = player ?: return
        if (current.messageId != messageId || current.isPreparing || current.durationMs <= 0) return
        val target = (fraction.coerceIn(0f, 1f) * current.durationMs).toInt()
        runCatching { active.seekTo(target) }.onSuccess {
            _state.update { it.copy(positionMs = target) }
        }
    }

    override fun stop() {
        releasePlayer(resetState = true)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                delay(50)
                val active = player ?: break
                val currentState = _state.value
                if (currentState.messageId == null) break
                val position = runCatching { active.currentPosition }.getOrNull() ?: break
                val duration = _state.value.durationMs
                val clamped = if (duration > 0) position.coerceIn(0, duration) else position.coerceAtLeast(0)
                _state.update { it.copy(positionMs = clamped) }
            }
        }
    }

    private fun releasePlayer(resetState: Boolean) {
        tickerJob?.cancel()
        tickerJob = null
        val active = player
        player = null
        runCatching { active?.reset() }
        runCatching { active?.release() }
        if (resetState) {
            _state.value = VoicePlaybackState()
        }
    }
}
