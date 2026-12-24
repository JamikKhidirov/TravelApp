package com.example.khlink.feature.calls

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.domain.repository.AuthRepository
import com.example.khlink.core.domain.usecase.EndCallUseCase
import com.example.khlink.core.domain.usecase.GetCallTokenUseCase
import com.example.khlink.core.domain.usecase.GetCallUseCase
import com.example.khlink.core.domain.usecase.MuteCallUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel экрана звонка (MVI): управляет загрузкой записи звонка,
 * получением LiveKit-токена, медиа-сессией, таймером, mute/camera/speaker
 * и реакцией на realtime-событие `call.ended`.
 */
@HiltViewModel
class CallViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getCallUseCase: GetCallUseCase,
    private val getCallTokenUseCase: GetCallTokenUseCase,
    private val endCallUseCase: EndCallUseCase,
    private val muteCallUseCase: MuteCallUseCase,
    private val authRepository: AuthRepository,
    private val mediaClient: CallMediaClient,
    realtimeService: RealtimeService
) : ViewModel() {

    private val callId: String = savedStateHandle.get<String>("callId").orEmpty()
    private val initialChatId: String = savedStateHandle.get<String>("chatId").orEmpty()
    private val initialVideo: Boolean = savedStateHandle.get<String>("video") == "true"
    private val initialIncoming: Boolean = savedStateHandle.get<String>("incoming") == "true"

    private val _uiState = MutableStateFlow(
        CallUiState(
            callId = callId,
            chatId = initialChatId,
            isVideo = initialVideo,
            isIncoming = initialIncoming,
            phase = if (initialIncoming) CallPhase.INCOMING else CallPhase.PREPARING
        )
    )
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<CallEffect>(extraBufferCapacity = 8)
    val effects = _effects.asSharedFlow()

    private var connectJob: Job? = null
    private var timerJob: Job? = null
    private var hasConnected = false
    private var finishing = false
    private var recordLoaded = false

    init {
        if (callId.isBlank()) {
            _uiState.update {
                it.copy(phase = CallPhase.ERROR, error = "Не удалось определить звонок")
            }
        } else {
            observeMediaState()
            observeRealtime(realtimeService)
            loadRecord()
        }
    }

    fun onIntent(intent: CallIntent) {
        when (intent) {
            CallIntent.Ready -> {
                val state = _uiState.value
                if (!state.isIncoming && state.phase == CallPhase.PREPARING &&
                    !state.permissionsDenied
                ) {
                    connect()
                }
            }

            CallIntent.Answer -> {
                if (_uiState.value.phase == CallPhase.INCOMING ||
                    _uiState.value.phase == CallPhase.PREPARING
                ) {
                    connect()
                }
            }

            CallIntent.Decline -> finishCall(endOnServer = true, emitClose = true)
            CallIntent.End -> finishCall(endOnServer = true, emitClose = true)
            CallIntent.ToggleMic -> toggleMic()
            CallIntent.ToggleCamera -> toggleCamera()
            CallIntent.ToggleSpeaker -> toggleSpeaker()
            CallIntent.SwitchCamera -> mediaClient.switchCamera()
            CallIntent.Retry -> {
                if (_uiState.value.isIncoming) {
                    _uiState.update { it.copy(phase = CallPhase.INCOMING, error = null) }
                } else {
                    _uiState.update { it.copy(phase = CallPhase.PREPARING, error = null) }
                }
            }

            is CallIntent.PermissionsDenied -> _uiState.update {
                it.copy(
                    permissionsDenied = true,
                    permissionsPermanentlyDenied = intent.permanentlyDenied,
                    permissionsForAnswer = intent.forAnswer,
                    error = null
                )
            }

            is CallIntent.PermissionsGranted -> onPermissionsGranted(intent.forAnswer)

            CallIntent.OpenSettings -> _effects.tryEmit(CallEffect.OpenSettings)
        }
    }

    /**
     * Разрешения выданы (в диалоге или после возврата из настроек):
     * снимаем экран разрешений и продолжаем подключение/ответ.
     */
    private fun onPermissionsGranted(forAnswer: Boolean) {
        _uiState.update {
            it.copy(
                permissionsDenied = false,
                permissionsPermanentlyDenied = false,
                permissionsForAnswer = forAnswer
            )
        }
        val state = _uiState.value
        if (state.phase == CallPhase.ERROR) {
            val resetPhase = if (forAnswer) CallPhase.INCOMING else {
                if (state.isIncoming) CallPhase.INCOMING else CallPhase.PREPARING
            }
            _uiState.update { it.copy(phase = resetPhase, error = null) }
        }
        if (forAnswer) {
            onIntent(CallIntent.Answer)
        } else {
            onIntent(CallIntent.Ready)
        }
    }

    private fun loadRecord() {
        viewModelScope.launch {
            val currentId = authRepository.currentUserId.value
            val result = getCallUseCase(callId)
            if (result is KhResult.Success) {
                val call = result.data
                val incomingByInitiator = call.initiatorId != null &&
                    currentId != null &&
                    call.initiatorId != currentId
                recordLoaded = true
                _uiState.update { state ->
                    state.copy(
                        chatId = call.chatId ?: state.chatId,
                        title = call.peerName.takeIf { it.isNotBlank() } ?: state.title,
                        avatarUrl = call.peerAvatar ?: state.avatarUrl,
                        isVideo = call.isVideo || state.isVideo,
                        isIncoming = incomingByInitiator || state.isIncoming,
                        isGroup = call.isGroup,
                        phase = when {
                            incomingByInitiator && state.phase == CallPhase.PREPARING ->
                                CallPhase.INCOMING

                            else -> state.phase
                        }
                    )
                }
                if (call.status.equals("ended", ignoreCase = true)) {
                    _uiState.update {
                        it.copy(phase = CallPhase.ENDED, error = null)
                    }
                    return@launch
                }
            }
            // Если запись не загрузилась, оставляем параметры маршрута и пробуем подключиться.
            if (!_uiState.value.isIncoming && _uiState.value.phase == CallPhase.PREPARING && !recordLoaded) {
                // Для исходящего звонка ждём Ready от UI после запроса разрешений.
            }
        }
    }

    private fun observeMediaState() {
        viewModelScope.launch {
            mediaClient.state.collect { media ->
                val participants = media.participants.map { participant ->
                    CallParticipantUi(
                        id = participant.id,
                        name = participant.name,
                        isSpeaking = participant.isSpeaking,
                        isLocal = participant.isLocal,
                        videoTrack = participant.videoTrack
                    )
                }
                _uiState.update { state ->
                    val remoteNames = participants
                        .filter { !it.isLocal && it.name.isNotBlank() }
                        .map { it.name }
                    state.copy(
                        participants = participants,
                        localVideoTrack = media.localVideoTrack,
                        title = if (state.isGroup && remoteNames.isNotEmpty()) {
                            remoteNames.distinct().joinToString(", ")
                        } else {
                            state.title
                        }
                    )
                }

                when (media.connection) {
                    CallMediaConnection.FAILED -> {
                        if (_uiState.value.phase == CallPhase.CONNECTING ||
                            _uiState.value.phase == CallPhase.CONNECTED
                        ) {
                            fail(media.error ?: "Не удалось подключиться к звонку")
                        }
                    }

                    CallMediaConnection.DISCONNECTED -> {
                        if (hasConnected &&
                            !finishing &&
                            _uiState.value.phase == CallPhase.CONNECTED
                        ) {
                            onRemoteEnded()
                        }
                    }

                    else -> Unit
                }
            }
        }
    }

    private fun observeRealtime(realtimeService: RealtimeService) {
        viewModelScope.launch {
            realtimeService.events.collect { event ->
                if (event.type.equals("call.ended", ignoreCase = true) &&
                    event.callId == callId &&
                    !finishing
                ) {
                    onRemoteEnded()
                }
            }
        }
    }

    private fun connect() {
        if (connectJob?.isActive == true) return
        val state = _uiState.value
        if (state.isIncoming && state.phase == CallPhase.CONNECTING) return
        connectJob = viewModelScope.launch {
            _uiState.update {
                it.copy(phase = CallPhase.CONNECTING, error = null)
            }
            when (val tokenResult = getCallTokenUseCase(callId)) {
                is KhResult.Failure -> fail(tokenResult.message)

                is KhResult.Success -> {
                    val token = tokenResult.data
                    val url = token.clientUrl?.takeIf { it.isNotBlank() }
                    if (url == null) {
                        fail("Не удалось получить адрес LiveKit-сервера")
                        return@launch
                    }
                    try {
                        mediaClient.connect(
                            url = url,
                            token = token.token,
                            video = _uiState.value.isVideo
                        )
                        hasConnected = true
                        _uiState.update {
                            it.copy(phase = CallPhase.CONNECTED, error = null)
                        }
                        if (_uiState.value.isVideo) {
                            mediaClient.setSpeakerEnabled(_uiState.value.isSpeakerOn)
                        }
                        startTimer()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        fail(e.message ?: "Не удалось подключиться к звонку")
                    }
                }
            }
        }
    }

    private fun toggleMic() {
        val muted = !_uiState.value.isMicMuted
        _uiState.update { it.copy(isMicMuted = muted) }
        viewModelScope.launch {
            mediaClient.setMicrophoneEnabled(!muted)
            muteCallUseCase(callId, "audio", muted)
        }
    }

    private fun toggleCamera() {
        val cameraOff = !_uiState.value.isCameraOff
        _uiState.update { it.copy(isCameraOff = cameraOff) }
        viewModelScope.launch {
            mediaClient.setCameraEnabled(!cameraOff)
            muteCallUseCase(callId, "video", cameraOff)
        }
    }

    private fun toggleSpeaker() {
        val enabled = !_uiState.value.isSpeakerOn
        _uiState.update { it.copy(isSpeakerOn = enabled) }
        mediaClient.setSpeakerEnabled(enabled)
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                _uiState.update { it.copy(durationSec = it.durationSec + 1) }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun onRemoteEnded() {
        if (finishing) return
        finishing = true
        stopTimer()
        mediaClient.disconnect()
        _uiState.update {
            it.copy(
                phase = CallPhase.ENDED,
                error = null,
                participants = emptyList(),
                localVideoTrack = null
            )
        }
    }

    /**
     * Локальное завершение/отклонение. Серверный end доступен только инициатору,
     * поэтому для отклонения входящего ошибка 403 игнорируется (best-effort).
     */
    private fun finishCall(endOnServer: Boolean, emitClose: Boolean) {
        if (finishing) return
        finishing = true
        stopTimer()
        connectJob?.cancel()
        mediaClient.disconnect()
        val wasIncoming = _uiState.value.isIncoming

        // Отклонение входящего: серверный end для получателя обычно возвращает 403,
        // поэтому не держим экран и рингтон в ожидании ответа — закрываем сразу.
        if (wasIncoming && emitClose) {
            _uiState.update {
                it.copy(
                    phase = CallPhase.ENDED,
                    participants = emptyList(),
                    localVideoTrack = null
                )
            }
            if (endOnServer) {
                viewModelScope.launch { runCatching { endCallUseCase(callId) } }
            }
            _effects.tryEmit(CallEffect.Close)
            return
        }
        viewModelScope.launch {
            if (endOnServer) {
                runCatching { endCallUseCase(callId) }
            }
            _uiState.update {
                it.copy(
                    phase = CallPhase.ENDED,
                    participants = emptyList(),
                    localVideoTrack = null
                )
            }
            if (emitClose) {
                _effects.tryEmit(CallEffect.Close)
            }
        }
    }

    private fun fail(message: String) {
        stopTimer()
        mediaClient.disconnect()
        _uiState.update {
            it.copy(
                phase = CallPhase.ERROR,
                error = message,
                participants = emptyList(),
                localVideoTrack = null
            )
        }
        _effects.tryEmit(CallEffect.ShowNotice(message))
    }

    override fun onCleared() {
        stopTimer()
        mediaClient.disconnect()
        super.onCleared()
    }
}
