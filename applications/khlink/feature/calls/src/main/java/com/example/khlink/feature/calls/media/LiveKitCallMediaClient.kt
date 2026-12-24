package com.example.khlink.feature.calls.media

import android.content.Context
import android.media.AudioManager
import com.example.khlink.feature.calls.CallMediaClient
import com.example.khlink.feature.calls.CallMediaConnection
import com.example.khlink.feature.calls.CallMediaParticipant
import com.example.khlink.feature.calls.CallMediaState
import com.example.khlink.feature.calls.CallVideoTrack
import com.example.khlink.feature.calls.normalizeLiveKitUrl
import dagger.hilt.android.qualifiers.ApplicationContext
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import io.livekit.android.room.participant.Participant
import io.livekit.android.room.participant.RemoteParticipant
import io.livekit.android.room.track.LocalVideoTrack
import io.livekit.android.room.track.Track
import io.livekit.android.room.track.VideoTrack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Реализация [CallMediaClient] поверх LiveKit Android SDK.
 * Один экземпляр на приложение (singleton), т.к. одновременно активен один звонок.
 */
@Singleton
class LiveKitCallMediaClient @Inject constructor(
    @ApplicationContext private val context: Context
) : CallMediaClient {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(CallMediaState())
    override val state: StateFlow<CallMediaState> = _state.asStateFlow()

    private var room: Room? = null
    private var eventsJob: Job? = null

    override suspend fun connect(url: String, token: String, video: Boolean) {
        disconnect()
        _state.value = CallMediaState(connection = CallMediaConnection.CONNECTING)

        val lkRoom = LiveKit.create(context)
        room = lkRoom
        eventsJob = scope.launch {
            lkRoom.events.events.collect { event -> handleEvent(event) }
        }

        try {
            lkRoom.connect(
                url = normalizeLiveKitUrl(url),
                token = token,
                options = io.livekit.android.ConnectOptions(
                    audio = true,
                    video = video
                )
            )
            lkRoom.localParticipant.setMicrophoneEnabled(true)
            if (video) {
                lkRoom.localParticipant.setCameraEnabled(true)
            }
            _state.update {
                it.copy(connection = CallMediaConnection.CONNECTED, error = null)
            }
            refreshParticipants()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    connection = CallMediaConnection.FAILED,
                    error = e.message ?: "Не удалось подключиться к звонку"
                )
            }
            throw e
        }
    }

    override suspend fun setMicrophoneEnabled(enabled: Boolean) {
        runCatching { room?.localParticipant?.setMicrophoneEnabled(enabled) }
        refreshParticipants()
    }

    override suspend fun setCameraEnabled(enabled: Boolean) {
        runCatching { room?.localParticipant?.setCameraEnabled(enabled) }
        refreshParticipants()
    }

    override fun setSpeakerEnabled(enabled: Boolean) {
        runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = enabled
        }
    }

    override fun switchCamera() {
        val track = room
            ?.localParticipant
            ?.getTrackPublication(Track.Source.CAMERA)
            ?.track as? LocalVideoTrack
            ?: return
        runCatching { track.switchCamera() }
    }

    override fun disconnect() {
        eventsJob?.cancel()
        eventsJob = null
        val current = room
        room = null
        if (current != null) {
            runCatching { current.disconnect() }
            runCatching { current.release() }
        }
        _state.value = CallMediaState(connection = CallMediaConnection.DISCONNECTED)
    }

    private fun handleEvent(event: RoomEvent) {
        when (event) {
            is RoomEvent.Connected -> {
                _state.update {
                    it.copy(connection = CallMediaConnection.CONNECTED, error = null)
                }
                refreshParticipants()
            }

            is RoomEvent.Disconnected -> {
                _state.update {
                    it.copy(
                        connection = CallMediaConnection.DISCONNECTED,
                        participants = emptyList(),
                        localVideoTrack = null
                    )
                }
            }

            is RoomEvent.FailedToConnect -> {
                _state.update {
                    it.copy(
                        connection = CallMediaConnection.FAILED,
                        error = event.error.message ?: "Ошибка подключения к звонку"
                    )
                }
            }

            is RoomEvent.ParticipantConnected,
            is RoomEvent.ParticipantDisconnected,
            is RoomEvent.ParticipantNameChanged,
            is RoomEvent.TrackSubscribed,
            is RoomEvent.TrackUnsubscribed,
            is RoomEvent.TrackPublished,
            is RoomEvent.TrackUnpublished,
            is RoomEvent.TrackMuted,
            is RoomEvent.TrackUnmuted,
            is RoomEvent.ActiveSpeakersChanged -> refreshParticipants()

            else -> Unit
        }
    }

    private fun refreshParticipants() {
        val current = room ?: return
        val local = current.localParticipant

        val localVideo = local.trackPublications.values
            .firstOrNull { publication ->
                publication.source == Track.Source.CAMERA &&
                    !publication.muted &&
                    publication.track != null
            }
            ?.track as? VideoTrack

        val participants = buildList {
            add(
                CallMediaParticipant(
                    id = "local",
                    name = local.name?.takeIf { it.isNotBlank() } ?: "Вы",
                    isSpeaking = local.isSpeaking,
                    isLocal = true,
                    videoTrack = localVideo?.let { CallVideoTrack(it) }
                )
            )
            current.remoteParticipants.values.forEach { participant ->
                add(participant.toUi())
            }
        }

        _state.update {
            it.copy(
                participants = participants,
                localVideoTrack = localVideo?.let { track -> CallVideoTrack(track) }
            )
        }
    }

    private fun RemoteParticipant.toUi(): CallMediaParticipant {
        val videoPublication = trackPublications.values.firstOrNull { publication ->
            publication.kind == Track.Kind.VIDEO &&
                !publication.muted &&
                publication.track != null
        }
        val videoTrack = videoPublication?.track as? VideoTrack
        return CallMediaParticipant(
            id = identity?.toString()?.takeIf { it.isNotBlank() } ?: "remote-${hashCode()}",
            name = name?.takeIf { it.isNotBlank() }
                ?: identity?.toString()?.takeIf { it.isNotBlank() }
                ?: "Участник",
            isSpeaking = isSpeaking,
            isLocal = false,
            videoTrack = videoTrack?.let { CallVideoTrack(it) }
        )
    }
}
