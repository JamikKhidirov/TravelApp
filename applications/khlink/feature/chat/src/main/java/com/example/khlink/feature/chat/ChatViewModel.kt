package com.example.khlink.feature.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.common.asLastSeen
import com.example.khlink.core.media.player.VoicePlayer
import com.example.khlink.core.media.recorder.VoiceRecorder
import com.example.khlink.core.media.recorder.VoiceRecording
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageType
import com.example.khlink.core.domain.model.UserPresence
import com.example.khlink.core.domain.model.toggleReaction
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.domain.repository.AuthRepository
import com.example.khlink.core.domain.usecase.DeleteMessageForAllUseCase
import com.example.khlink.core.domain.usecase.DeleteMessageUseCase
import com.example.khlink.core.domain.usecase.EditMessageUseCase
import com.example.khlink.core.domain.usecase.GetChatUseCase
import com.example.khlink.core.domain.usecase.GetMessagesUseCase
import com.example.khlink.core.domain.usecase.MarkChatReadUseCase
import com.example.khlink.core.domain.usecase.ObservePresenceUseCase
import com.example.khlink.core.domain.usecase.PinMessageUseCase
import com.example.khlink.core.domain.usecase.ReactMessageUseCase
import com.example.khlink.core.domain.usecase.RefreshPresenceUseCase
import com.example.khlink.core.domain.usecase.RemoveReactionUseCase
import com.example.khlink.core.domain.usecase.SendMediaMessageUseCase
import com.example.khlink.core.domain.usecase.SendMessageUseCase
import com.example.khlink.core.domain.usecase.StartCallUseCase
import com.example.khlink.core.domain.usecase.TypingUseCase
import com.example.khlink.core.domain.usecase.UploadMediaUseCase
import com.example.khlink.feature.chat.domain.VoiceMetadataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject

data class ChatUiState(
    val chat: Chat? = null,
    val fallbackTitle: String = "",
    val fallbackAvatar: String? = null,
    val messages: List<Message> = emptyList(),
    val currentUserId: String? = null,
    val currentUserName: String = "",
    val currentUserAvatar: String? = null,
    val draft: String = "",
    val replyTo: Message? = null,
    val editing: Message? = null,
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val isUploading: Boolean = false,
    val uploadingFileName: String? = null,
    val peerTyping: Boolean = false,
    val isRealtimeOnline: Boolean = false,
    val isCallStarting: Boolean = false,
    val isRecording: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val liveAmplitudes: List<Float> = emptyList(),
    val isUploadingVoice: Boolean = false,
    val voiceMeta: Map<String, VoiceMetadataUi> = emptyMap(),
    val voicePlayback: VoicePlaybackUi = VoicePlaybackUi(),
    val presence: Map<String, UserPresence> = emptyMap(),
    val error: String? = null
) {
    val headerTitle: String
        get() {
            val fromChat = chat?.let { model ->
                model.title.ifBlank {
                    model.peer(currentUserId)?.shownName.orEmpty()
                }
            }.orEmpty()
            return fromChat.ifBlank { fallbackTitle }.ifBlank { "Чат" }
        }

    val headerAvatar: String?
        get() = chat?.displayAvatar(currentUserId) ?: fallbackAvatar

    val peerOnline: Boolean
        get() = chat?.peer(currentUserId)?.let { peer ->
            presence[peer.id]?.isOnline ?: peer.isOnline
        } == true

    val headerStatus: String
        get() = when {
            peerTyping -> "печатает…"
            chat?.isGroup() == true -> {
                val count = chat?.participants?.size ?: 0
                if (count > 0) "$count участников" else "Групповой чат"
            }

            peerOnline -> "в сети"
            else -> {
                val peer = chat?.peer(currentUserId)
                val lastSeen = peer?.id?.let { presence[it]?.lastSeen } ?: peer?.lastSeen
                lastSeen?.asLastSeen().orEmpty()
            }
        }
}

/**
 * ViewModel чата (MVI): состояние — [ChatUiState], намерения — [ChatIntent],
 * одноразовые события — [ChatEffect]. Побочные эффекты (навигация, тосты)
 * не хранятся в состоянии и не повторяются при пересоздании композиции.
 */
@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getChatUseCase: GetChatUseCase,
    private val getMessagesUseCase: GetMessagesUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val sendMediaMessageUseCase: SendMediaMessageUseCase,
    private val uploadMediaUseCase: UploadMediaUseCase,
    private val markChatReadUseCase: MarkChatReadUseCase,
    private val typingUseCase: TypingUseCase,
    private val editMessageUseCase: EditMessageUseCase,
    private val deleteMessageUseCase: DeleteMessageUseCase,
    private val deleteMessageForAllUseCase: DeleteMessageForAllUseCase,
    private val reactMessageUseCase: ReactMessageUseCase,
    private val removeReactionUseCase: RemoveReactionUseCase,
    private val pinMessageUseCase: PinMessageUseCase,
    private val startCallUseCase: StartCallUseCase,
    private val voiceRecorder: VoiceRecorder,
    private val voicePlayer: VoicePlayer,
    private val voiceMetadataRepository: VoiceMetadataRepository,
    private val observePresenceUseCase: ObservePresenceUseCase,
    private val refreshPresenceUseCase: RefreshPresenceUseCase,
    authRepository: AuthRepository,
    realtimeService: RealtimeService
) : ViewModel() {

    private val chatId: String = savedStateHandle.get<String>("chatId").orEmpty()

    private val _uiState = MutableStateFlow(
        ChatUiState(
            fallbackTitle = savedStateHandle.get<String>("title").orEmpty(),
            fallbackAvatar = savedStateHandle.get<String>("avatar")?.takeIf { it.isNotBlank() },
            currentUserId = authRepository.currentUserId.value,
            currentUserName = authRepository.currentUserName.value.orEmpty(),
            currentUserAvatar = authRepository.currentUserAvatar.value
        )
    )
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ChatEffect>(extraBufferCapacity = 8)
    val effects = _effects.asSharedFlow()

    private var loadJob: Job? = null
    private var reloadJob: Job? = null
    private var typingJob: Job? = null
    private var typingIndicatorJob: Job? = null
    private var lastTypingSentAt = 0L

    /** ID сообщений, по которым уже отправлена отметка о прочтении. */
    private val markedReadIds = mutableSetOf<String>()

    /** ID голосовых, для которых уже запущено асинхронное определение длительности. */
    private val resolvingVoiceIds = mutableSetOf<String>()

    private val localIdCounter = AtomicLong(0L)

    init {
        viewModelScope.launch {
            combine(
                authRepository.currentUserId,
                authRepository.currentUserName,
                authRepository.currentUserAvatar
            ) { id, name, avatar -> Triple(id, name.orEmpty(), avatar) }
                .collect { (id, name, avatar) ->
                    _uiState.update {
                        it.copy(
                            currentUserId = id,
                            currentUserName = name,
                            currentUserAvatar = avatar
                        )
                    }
                }
        }

        viewModelScope.launch {
            realtimeService.isConnected.collect { online ->
                _uiState.update { it.copy(isRealtimeOnline = online) }
            }
        }

        viewModelScope.launch {
            realtimeService.events.collect { event ->
                val type = event.type.lowercase()
                val eventChatId = event.chatId
                val belongsHere = eventChatId == null || eventChatId == chatId
                val selfId = _uiState.value.currentUserId

                if (type.contains("typing") && belongsHere) {
                    // Свои события печати не показываем как «печатает собеседник».
                    if (event.userId != null && event.userId == selfId) return@collect
                    val stopped = event.payload?.contains("\"typing\":false") == true ||
                        event.payload?.contains("\"typing\": false") == true
                    if (!stopped) {
                        _uiState.update { it.copy(peerTyping = true) }
                        typingJob?.cancel()
                        typingJob = viewModelScope.launch {
                            delay(3_000)
                            _uiState.update { state -> state.copy(peerTyping = false) }
                        }
                    }
                    return@collect
                }

                // Прочтение обновляем точечно, без перезагрузки всей ленты.
                if (type == "message.read") {
                    if (!belongsHere) return@collect
                    val messageId = event.messageId ?: return@collect
                    val readerId = event.userId ?: return@collect
                    _uiState.update { state ->
                        val me = state.currentUserId
                        val updated = state.messages.map { message ->
                            if (message.id == messageId) {
                                message.applyReadReceipt(readerId, me)
                            } else {
                                message
                            }
                        }
                        state.copy(messages = updated)
                    }
                    return@collect
                }

                val interesting = type.contains("message") || type.contains("chat") ||
                    type == "profile.updated"
                if (interesting && belongsHere) {
                    reloadJob?.cancel()
                    reloadJob = viewModelScope.launch {
                        delay(350)
                        load(showLoading = false)
                    }
                }
            }
        }

        viewModelScope.launch {
            combine(
                voiceRecorder.isRecording,
                voiceRecorder.progress
            ) { recording, progress -> recording to progress }
                .collect { (recording, progress) ->
                    _uiState.update { state ->
                        if (recording) {
                            state.copy(
                                isRecording = true,
                                recordingElapsedMs = progress.elapsedMs,
                                liveAmplitudes = progress.amplitudes
                            )
                        } else {
                            state.copy(isRecording = false)
                        }
                    }
                }
        }

        viewModelScope.launch {
            voicePlayer.state.collect { playback ->
                _uiState.update { state ->
                    state.copy(
                        voicePlayback = VoicePlaybackUi(
                            messageId = playback.messageId,
                            isPreparing = playback.isPreparing,
                            isPlaying = playback.isPlaying,
                            positionMs = playback.positionMs,
                            durationMs = playback.durationMs
                        )
                    )
                }
            }
        }

        viewModelScope.launch {
            observePresenceUseCase().collect { map ->
                _uiState.update { it.copy(presence = map) }
            }
        }

        load(showLoading = true)
    }

    fun onIntent(intent: ChatIntent) {
        when (intent) {
            ChatIntent.Refresh -> refresh()
            is ChatIntent.DraftChanged -> onDraftChange(intent.value)
            is ChatIntent.ReplyTo -> replyTo(intent.message)
            ChatIntent.CancelReply -> cancelReply()
            is ChatIntent.EditMessage -> editMessage(intent.message)
            ChatIntent.Send -> send()
            is ChatIntent.SendAttachment -> sendAttachment(
                type = intent.type,
                fileName = intent.fileName,
                mimeType = intent.mimeType,
                bytes = intent.bytes
            )

            is ChatIntent.DeleteMessage -> deleteMessage(intent.message, intent.forAll)
            is ChatIntent.ToggleReaction -> toggleReaction(intent.message, intent.emoji)
            is ChatIntent.TogglePin -> togglePin(intent.message)
            is ChatIntent.StartCall -> startCall(intent.video)
            ChatIntent.DismissError -> _uiState.update { it.copy(error = null) }
            ChatIntent.StartVoiceRecording -> startVoiceRecording()
            ChatIntent.StopVoiceRecording -> stopVoiceRecording()
            ChatIntent.CancelVoiceRecording -> cancelVoiceRecording()
            is ChatIntent.ToggleVoicePlayback -> toggleVoicePlayback(intent.message)
            is ChatIntent.SeekVoicePlayback -> seekVoicePlayback(intent.message, intent.fraction)
            ChatIntent.StopVoicePlayback -> voicePlayer.stop()
        }
    }

    private fun refresh() {
        load(showLoading = _uiState.value.messages.isEmpty())
    }

    private fun onDraftChange(value: String) {
        _uiState.update { it.copy(draft = value) }
        if (value.isNotBlank() && chatId.isNotBlank()) {
            val now = System.currentTimeMillis()
            if (now - lastTypingSentAt > 2_000L) {
                lastTypingSentAt = now
                viewModelScope.launch { typingUseCase(chatId) }
            }
        }
    }

    private fun replyTo(message: Message) {
        _uiState.update { it.copy(replyTo = message, editing = null, error = null) }
    }

    private fun cancelReply() {
        _uiState.update { it.copy(replyTo = null, editing = null) }
    }

    private fun editMessage(message: Message) {
        if (message.senderId != _uiState.value.currentUserId) return
        _uiState.update {
            it.copy(
                editing = message,
                replyTo = null,
                draft = message.text,
                error = null
            )
        }
    }

    private fun send() {
        val state = _uiState.value
        val text = state.draft.trim()
        if (text.isBlank() || state.isSending || state.isUploading) return

        val editing = state.editing
        if (editing != null) {
            viewModelScope.launch {
                _uiState.update { it.copy(isSending = true, error = null) }
                when (val result = editMessageUseCase(editing.id, text)) {
                    is KhResult.Success -> _uiState.update { current ->
                        current.copy(
                            isSending = false,
                            draft = "",
                            editing = null,
                            messages = current.messages.map { msg ->
                                if (msg.id == editing.id) {
                                    val fresh = result.data
                                    fresh.copy(
                                        createdAt = msg.createdAt ?: fresh.createdAt,
                                        isRead = msg.isRead || fresh.isRead,
                                        readBy = (fresh.readBy + msg.readBy).distinct(),
                                        reactions = if (fresh.reactions.isEmpty()) {
                                            msg.reactions
                                        } else {
                                            fresh.reactions
                                        },
                                        replyTo = fresh.replyTo ?: msg.replyTo,
                                        replyPreview = fresh.replyPreview ?: msg.replyPreview,
                                        isEdited = true
                                    )
                                } else {
                                    msg
                                }
                            }
                        )
                    }

                    is KhResult.Failure -> _uiState.update {
                        it.copy(isSending = false, error = result.message)
                    }
                }
            }
            return
        }

        val replyToSnapshot = state.replyTo
        val replyId = replyToSnapshot?.id
        val localId = nextLocalId()
        val optimistic = Message(
            id = localId,
            chatId = chatId,
            senderId = state.currentUserId.orEmpty(),
            senderName = state.currentUserName.takeIf { it.isNotBlank() },
            senderAvatar = state.currentUserAvatar,
            type = MessageType.TEXT,
            text = text,
            replyTo = replyId,
            replyPreview = replyPreviewFor(replyToSnapshot),
            createdAt = nowIsoUtc(),
            status = "sending",
            isSending = true
        )
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSending = true,
                    draft = "",
                    replyTo = null,
                    error = null,
                    messages = normalizeMessages(it.messages + optimistic)
                )
            }

            when (val result = sendMessageUseCase(chatId, text, replyTo = replyId)) {
                is KhResult.Success -> {
                    val sent = result.data.let { message ->
                        if (message.senderId.isBlank()) {
                            message.copy(senderId = state.currentUserId.orEmpty())
                        } else {
                            message
                        }
                    }
                    _uiState.update { current ->
                        val old = current.messages.firstOrNull { it.id == localId }
                        val replaced = sent.copy(
                            createdAt = old?.createdAt ?: sent.createdAt,
                            replyTo = sent.replyTo ?: old?.replyTo,
                            replyPreview = sent.replyPreview ?: old?.replyPreview,
                            isRead = (old?.isRead == true) || sent.isRead,
                            readBy = (sent.readBy + old?.readBy.orEmpty()).distinct(),
                            reactions = if (sent.reactions.isEmpty()) {
                                old?.reactions.orEmpty()
                            } else {
                                sent.reactions
                            },
                            isSending = false,
                            status = sent.status?.takeUnless {
                                it.equals("sending", ignoreCase = true) ||
                                    it.equals("pending", ignoreCase = true)
                            } ?: "sent"
                        )
                        current.copy(
                            isSending = false,
                            replyTo = null,
                            messages = normalizeMessages(
                                current.messages.filterNot {
                                    it.id == localId || it.id == sent.id
                                } + replaced
                            )
                        )
                    }
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(
                        isSending = false,
                        draft = it.draft.ifBlank { text },
                        replyTo = it.replyTo ?: replyToSnapshot,
                        messages = it.messages.filterNot { item -> item.id == localId },
                        error = result.message
                    )
                }
            }
        }
    }

    /**
     * Загружает выбранный файл в /media/upload и отправляет сообщение с media_url.
     * Картинки и видео уходят как image/video, остальные файлы — как document.
     */
    private fun sendAttachment(
        type: MessageType,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ) {
        val state = _uiState.value
        if (state.isUploading || state.isSending) return
        if (bytes.isEmpty()) {
            _uiState.update { it.copy(error = "Файл пустой") }
            return
        }

        val messageType = when (type) {
            MessageType.IMAGE -> MessageType.IMAGE
            MessageType.VIDEO -> MessageType.VIDEO
            else -> MessageType.DOCUMENT
        }
        val uploadType = when (messageType) {
            MessageType.IMAGE -> "image"
            MessageType.VIDEO -> "video"
            else -> "document"
        }
        val caption = when (messageType) {
            MessageType.IMAGE, MessageType.VIDEO -> state.draft.trim()
            else -> state.draft.trim().ifBlank { fileName }
        }
        val safeName = fileName.ifBlank { "file" }
        val replyToSnapshot = state.replyTo
        val replyId = replyToSnapshot?.id
        val previousDraft = state.draft
        val localId = nextLocalId()
        val optimistic = Message(
            id = localId,
            chatId = chatId,
            senderId = state.currentUserId.orEmpty(),
            senderName = state.currentUserName.takeIf { it.isNotBlank() },
            senderAvatar = state.currentUserAvatar,
            type = messageType,
            text = caption,
            replyTo = replyId,
            replyPreview = replyPreviewFor(replyToSnapshot),
            createdAt = nowIsoUtc(),
            status = "sending",
            isSending = true
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUploading = true,
                    uploadingFileName = safeName,
                    draft = "",
                    replyTo = null,
                    error = null,
                    messages = normalizeMessages(it.messages + optimistic)
                )
            }

            when (val uploadResult = uploadMediaUseCase(uploadType, safeName, mimeType, bytes)) {
                is KhResult.Failure -> _uiState.update {
                    it.copy(
                        isUploading = false,
                        uploadingFileName = null,
                        messages = it.messages.filterNot { item -> item.id == localId },
                        draft = it.draft.ifBlank { previousDraft },
                        replyTo = it.replyTo ?: replyToSnapshot,
                        error = uploadResult.message
                    )
                }

                is KhResult.Success -> {
                    when (
                        val sendResult = sendMediaMessageUseCase(
                            chatId = chatId,
                            type = messageType,
                            text = caption,
                            mediaUrl = uploadResult.data,
                            replyTo = replyId
                        )
                    ) {
                        is KhResult.Failure -> _uiState.update {
                            it.copy(
                                isUploading = false,
                                uploadingFileName = null,
                                messages = it.messages.filterNot { item -> item.id == localId },
                                draft = it.draft.ifBlank { previousDraft },
                                replyTo = it.replyTo ?: replyToSnapshot,
                                error = sendResult.message
                            )
                        }

                        is KhResult.Success -> _uiState.update { current ->
                            val sent = sendResult.data.let { message ->
                                if (message.senderId.isBlank()) {
                                    message.copy(senderId = current.currentUserId.orEmpty())
                                } else {
                                    message
                                }
                            }
                            val old = current.messages.firstOrNull { it.id == localId }
                            val replaced = sent.copy(
                                createdAt = old?.createdAt ?: sent.createdAt,
                                replyTo = sent.replyTo ?: old?.replyTo,
                                replyPreview = sent.replyPreview ?: old?.replyPreview,
                                reactions = if (sent.reactions.isEmpty()) {
                                    old?.reactions.orEmpty()
                                } else {
                                    sent.reactions
                                },
                                isSending = false,
                                status = sent.status?.takeUnless {
                                    it.equals("sending", ignoreCase = true) ||
                                        it.equals("pending", ignoreCase = true)
                                } ?: "sent"
                            )
                            current.copy(
                                isUploading = false,
                                uploadingFileName = null,
                                replyTo = null,
                                messages = normalizeMessages(
                                    current.messages.filterNot {
                                        it.id == localId || it.id == sent.id
                                    } + replaced
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    private fun deleteMessage(message: Message, forAll: Boolean = false) {
        viewModelScope.launch {
            val result = if (forAll) {
                deleteMessageForAllUseCase(chatId, message.id)
            } else {
                deleteMessageUseCase(message.id)
            }
            when (result) {
                is KhResult.Success -> load(showLoading = false)
                is KhResult.Failure -> _uiState.update { it.copy(error = result.message) }
            }
        }
    }

    private fun toggleReaction(message: Message, emoji: String) {
        val state = _uiState.value
        val me = state.currentUserId
        val original = state.messages.firstOrNull { it.id == message.id } ?: message
        if (original.isSending || original.id.startsWith("local-")) return
        val mine = original.reactions.firstOrNull { it.emoji == emoji }
            ?.users?.contains(me) == true
        val optimisticReactions = original.reactions.toggleReaction(emoji, me)

        _uiState.update { current ->
            current.copy(
                messages = current.messages.map { msg ->
                    if (msg.id == original.id) {
                        msg.copy(reactions = optimisticReactions)
                    } else {
                        msg
                    }
                },
                error = null
            )
        }

        viewModelScope.launch {
            val result = if (mine) {
                removeReactionUseCase(original.id, emoji)
            } else {
                reactMessageUseCase(original.id, emoji)
            }
            when (result) {
                is KhResult.Success -> Unit
                is KhResult.Failure -> _uiState.update { current ->
                    current.copy(
                        messages = current.messages.map { msg ->
                            if (msg.id == original.id) {
                                msg.copy(reactions = original.reactions)
                            } else {
                                msg
                            }
                        },
                        error = result.message
                    )
                }
            }
        }
    }

    private fun togglePin(message: Message) {
        viewModelScope.launch {
            when (val result = pinMessageUseCase(chatId, message.id, !message.isPinned)) {
                is KhResult.Success -> {
                    emitEffect(
                        ChatEffect.ShowNotice(
                            if (message.isPinned) "Сообщение откреплено" else "Сообщение закреплено"
                        )
                    )
                    load(showLoading = false)
                }

                is KhResult.Failure -> _uiState.update { it.copy(error = result.message) }
            }
        }
    }

    private fun startCall(video: Boolean) {
        val state = _uiState.value
        if (state.isCallStarting || chatId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCallStarting = true, error = null) }
            when (
                val result = startCallUseCase(
                    chatId = chatId,
                    video = video,
                    group = state.chat?.isGroup() == true
                )
            ) {
                is KhResult.Success -> {
                    _uiState.update { it.copy(isCallStarting = false) }
                    emitEffect(
                        ChatEffect.OpenCall(
                            ChatCallLaunch(
                                callId = result.data.call.id,
                                chatId = chatId,
                                isVideo = video,
                                isIncoming = false
                            )
                        )
                    )
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(isCallStarting = false, error = result.message)
                }
            }
        }
    }

    private fun startVoiceRecording() {
        val state = _uiState.value
        if (state.isRecording || state.isUploadingVoice || state.isUploading || state.isSending) return
        voicePlayer.stop()
        val result = voiceRecorder.start()
        if (result.isFailure) {
            _uiState.update {
                it.copy(
                    error = result.exceptionOrNull()?.message ?: "Не удалось начать запись"
                )
            }
        }
    }

    private fun stopVoiceRecording() {
        val result = voiceRecorder.stop()
        result.onSuccess { recording ->
            sendVoiceRecording(recording)
        }.onFailure { error ->
            _uiState.update {
                it.copy(
                    recordingElapsedMs = 0L,
                    liveAmplitudes = emptyList(),
                    error = error.message ?: "Не удалось сохранить запись"
                )
            }
        }
    }

    private fun cancelVoiceRecording() {
        if (!voiceRecorder.isRecording.value) return
        voiceRecorder.cancel()
        _uiState.update {
            it.copy(
                recordingElapsedMs = 0L,
                liveAmplitudes = emptyList()
            )
        }
    }

    private fun sendVoiceRecording(recording: VoiceRecording) {
        val state = _uiState.value
        if (state.isUploadingVoice) return
        if (recording.bytes.isEmpty()) {
            _uiState.update {
                it.copy(
                    recordingElapsedMs = 0L,
                    liveAmplitudes = emptyList(),
                    error = "Запись пустая"
                )
            }
            return
        }
        val replyToSnapshot = state.replyTo
        val replyId = replyToSnapshot?.id
        val durationMs = recording.durationMs.coerceAtLeast(1L).toInt()
        val durationSec = (durationMs + 999) / 1000
        val localId = nextLocalId()
        val optimistic = Message(
            id = localId,
            chatId = chatId,
            senderId = state.currentUserId.orEmpty(),
            senderName = state.currentUserName.takeIf { it.isNotBlank() },
            senderAvatar = state.currentUserAvatar,
            type = MessageType.VOICE,
            text = "",
            durationSec = durationSec,
            replyTo = replyId,
            replyPreview = replyPreviewFor(replyToSnapshot),
            createdAt = nowIsoUtc(),
            status = "sending",
            isSending = true
        )
        val optimisticMeta = VoiceMetadataUi(
            durationMs = durationMs,
            amplitudes = recording.amplitudes
        )

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUploadingVoice = true,
                    recordingElapsedMs = 0L,
                    liveAmplitudes = emptyList(),
                    replyTo = null,
                    error = null,
                    voiceMeta = it.voiceMeta + (localId to optimisticMeta),
                    messages = normalizeMessages(it.messages + optimistic)
                )
            }

            when (
                val uploadResult = uploadMediaUseCase(
                    type = "voice",
                    fileName = recording.fileName,
                    mimeType = recording.mimeType,
                    bytes = recording.bytes
                )
            ) {
                is KhResult.Failure -> _uiState.update {
                    it.copy(
                        isUploadingVoice = false,
                        messages = it.messages.filterNot { item -> item.id == localId },
                        voiceMeta = it.voiceMeta - localId,
                        error = uploadResult.message
                    )
                }

                is KhResult.Success -> {
                    val mediaUrl = uploadResult.data
                    when (
                        val sendResult = sendMediaMessageUseCase(
                            chatId = chatId,
                            type = MessageType.VOICE,
                            text = "",
                            mediaUrl = mediaUrl,
                            replyTo = replyId
                        )
                    ) {
                        is KhResult.Failure -> _uiState.update {
                            it.copy(
                                isUploadingVoice = false,
                                messages = it.messages.filterNot { item -> item.id == localId },
                                voiceMeta = it.voiceMeta - localId,
                                error = sendResult.message
                            )
                        }

                        is KhResult.Success -> {
                            val sent = sendResult.data.let { message ->
                                val withSender = if (message.senderId.isBlank()) {
                                    message.copy(senderId = _uiState.value.currentUserId.orEmpty())
                                } else {
                                    message
                                }
                                withSender.copy(durationSec = withSender.durationSec ?: durationSec)
                            }
                            voiceMetadataRepository.remember(
                                mediaUrl = mediaUrl,
                                messageId = sent.id,
                                amplitudes = recording.amplitudes,
                                durationMs = durationMs
                            )
                            voiceMetadataRepository.remember(
                                mediaUrl = sent.mediaUrl,
                                messageId = sent.id,
                                amplitudes = recording.amplitudes,
                                durationMs = durationMs
                            )
                            val meta = VoiceMetadataUi(
                                durationMs = durationMs,
                                amplitudes = voiceMetadataRepository
                                    .metadata(sent.mediaUrl ?: mediaUrl, sent.id, sent.durationSec)
                                    .amplitudes
                            )
                            _uiState.update { current ->
                                val old = current.messages.firstOrNull { it.id == localId }
                                val replaced = sent.copy(
                                    createdAt = old?.createdAt ?: sent.createdAt,
                                    replyTo = sent.replyTo ?: old?.replyTo,
                                    replyPreview = sent.replyPreview ?: old?.replyPreview,
                                    reactions = if (sent.reactions.isEmpty()) {
                                        old?.reactions.orEmpty()
                                    } else {
                                        sent.reactions
                                    },
                                    isSending = false,
                                    status = sent.status?.takeUnless {
                                        it.equals("sending", ignoreCase = true) ||
                                            it.equals("pending", ignoreCase = true)
                                    } ?: "sent"
                                )
                                current.copy(
                                    isUploadingVoice = false,
                                    recordingElapsedMs = 0L,
                                    liveAmplitudes = emptyList(),
                                    replyTo = null,
                                    voiceMeta = (current.voiceMeta - localId) +
                                        (replaced.id to meta),
                                    messages = normalizeMessages(
                                        current.messages.filterNot {
                                            it.id == localId || it.id == sent.id
                                        } + replaced
                                    )
                                )
                            }
                            hydrateVoiceMetadata(_uiState.value.messages)
                        }
                    }
                }
            }
        }
    }

    private fun toggleVoicePlayback(message: Message) {
        val url = message.mediaUrl
        if (url.isNullOrBlank()) {
            _uiState.update { it.copy(error = "Голосовое сообщение недоступно") }
            return
        }
        val state = _uiState.value
        if (state.isRecording) return
        val metaDuration = state.voiceMeta[message.id]?.durationMs?.takeIf { it > 0 }
        val knownDuration = metaDuration ?: message.durationSec?.takeIf { it > 0 }?.times(1000)
        voicePlayer.toggle(message.id, url, knownDuration)
    }

    private fun seekVoicePlayback(message: Message, fraction: Float) {
        val state = _uiState.value
        if (state.voicePlayback.messageId != message.id) return
        voicePlayer.seekTo(message.id, fraction)
    }

    /**
     * Подставляет сохранённые waveform/длительности голосовым сообщениям.
     * Для входящих без сохранённой длительности запускает фоновое определение
     * по аудиофайлу; результат кэшируется и обновляет состояние.
     */
    private fun hydrateVoiceMetadata(messages: List<Message>) {
        val voiceMessages = messages.filter {
            it.type == MessageType.VOICE && !it.isDeleted
        }
        if (voiceMessages.isEmpty()) return

        val currentMeta = _uiState.value.voiceMeta
        val updates = LinkedHashMap<String, VoiceMetadataUi>()
        val toResolve = ArrayList<Message>()
        voiceMessages.forEach { message ->
            val stored = voiceMetadataRepository.metadata(
                mediaUrl = message.mediaUrl,
                messageId = message.id,
                durationSec = message.durationSec
            )
            val existing = currentMeta[message.id]
            val durationMs = stored.durationMs?.takeIf { it > 0 }
                ?: existing?.durationMs?.takeIf { it > 0 }
            val amplitudes = stored.amplitudes.ifEmpty { existing?.amplitudes.orEmpty() }
            updates[message.id] = VoiceMetadataUi(
                durationMs = durationMs ?: 0,
                amplitudes = amplitudes
            )
            if (durationMs == null && !message.mediaUrl.isNullOrBlank() &&
                message.id !in resolvingVoiceIds
            ) {
                toResolve += message
            }
        }
        _uiState.update { it.copy(voiceMeta = it.voiceMeta + updates) }

        toResolve.forEach { message ->
            val url = message.mediaUrl ?: return@forEach
            resolvingVoiceIds += message.id
            viewModelScope.launch {
                val resolved = runCatching {
                    voiceMetadataRepository.resolveDurationMs(url)
                }.getOrNull()
                resolvingVoiceIds -= message.id
                if (resolved != null && resolved > 0) {
                    val existing = _uiState.value.voiceMeta[message.id]
                    voiceMetadataRepository.saveDuration(url, message.id, resolved)
                    _uiState.update { state ->
                        state.copy(
                            voiceMeta = state.voiceMeta + (
                                message.id to VoiceMetadataUi(
                                    durationMs = resolved,
                                    amplitudes = existing?.amplitudes.orEmpty()
                                )
                            ),
                            messages = state.messages.map { item ->
                                if (item.id == message.id && item.durationSec == null) {
                                    item.copy(durationSec = (resolved + 999) / 1000)
                                } else {
                                    item
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onCleared() {
        if (voiceRecorder.isRecording.value) {
            voiceRecorder.cancel()
        }
        voicePlayer.stop()
        super.onCleared()
    }

    private fun emitEffect(effect: ChatEffect) {
        viewModelScope.launch { _effects.emit(effect) }
    }

    private fun load(showLoading: Boolean) {
        if (chatId.isBlank()) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = "Не удалось определить чат"
                )
            }
            return
        }
        if (loadJob?.isActive == true) return

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = showLoading && it.messages.isEmpty(),
                    error = null
                )
            }

            val chatResult = getChatUseCase(chatId)
            val messagesResult = getMessagesUseCase(chatId, limit = 100, offset = 0)

            val chat = (chatResult as? KhResult.Success)?.data
            val messages = (messagesResult as? KhResult.Success)?.data

            val error = when {
                messages != null -> null
                messagesResult is KhResult.Failure -> messagesResult.message
                chatResult is KhResult.Failure -> chatResult.message
                else -> null
            }

            _uiState.update { current ->
                val mergedMessages = if (messages != null) {
                    mergeLoadedMessages(
                        current = current.messages,
                        fresh = normalizeMessages(messages)
                    )
                } else {
                    current.messages
                }
                current.copy(
                    chat = chat ?: current.chat,
                    messages = mergedMessages,
                    isLoading = false,
                    error = error
                )
            }

            if (messages != null) {
                hydrateVoiceMetadata(_uiState.value.messages)
                markIncomingRead(messages)
            }
            if (chat != null) {
                val peerIds = chat.participants
                    .map { it.id }
                    .filter { it.isNotBlank() && it != _uiState.value.currentUserId }
                if (peerIds.isNotEmpty()) {
                    viewModelScope.launch {
                        runCatching { refreshPresenceUseCase(peerIds) }
                    }
                }
            }
        }
    }

    /**
     * Пока чат открыт, входящие сообщения сразу отмечаются прочитанными.
     * Повторные вызовы для тех же id не отправляются (идемпотентность).
     */
    private suspend fun markIncomingRead(messages: List<Message>) {
        val me = _uiState.value.currentUserId
        val unreadIds = messages
            .filter { it.senderId.isNotBlank() && it.senderId != me }
            .filter { me == null || !it.readBy.contains(me) }
            .filterNot { it.isDeleted }
            .map { it.id }
            .filter { it.isNotBlank() && it !in markedReadIds }
            .distinct()
        if (unreadIds.isEmpty()) return

        markedReadIds += unreadIds
        if (me != null) {
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map { message ->
                        if (message.id in unreadIds) {
                            message.applyReadReceipt(me, me)
                        } else {
                            message
                        }
                    }
                )
            }
        }
        val result = markChatReadUseCase(chatId, unreadIds)
        if (result is KhResult.Failure) {
            markedReadIds -= unreadIds.toSet()
        }
    }

    /**
     * Сервер не отдаёт `read_by`/`status` в GET сообщений, а события реакций
     * приходят не всегда. Поэтому при перезагрузке сохраняем локально
     * известные read-отметки, реакции и ещё отправляющиеся optimistic-сообщения.
     */
    private fun mergeLoadedMessages(
        current: List<Message>,
        fresh: List<Message>
    ): List<Message> {
        val oldById = current.associateBy { it.id }
        val merged = fresh.map { incoming ->
            val old = oldById[incoming.id] ?: return@map incoming.copy(isSending = false)
            incoming.copy(
                isRead = old.isRead || incoming.isRead,
                readBy = (incoming.readBy + old.readBy).distinct(),
                reactions = if (incoming.reactions.isEmpty() && old.reactions.isNotEmpty()) {
                    old.reactions
                } else {
                    incoming.reactions
                },
                isSending = false,
                status = incoming.status ?: old.status
            )
        }
        val pending = current.filter { it.isSending || it.id.startsWith("local-") }
        return normalizeMessages(merged + pending)
    }

    private fun nextLocalId(): String =
        "local-${System.currentTimeMillis()}-${localIdCounter.incrementAndGet()}"

    private fun nowIsoUtc(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("UTC")
        return formatter.format(Date())
    }

    private fun replyPreviewFor(message: Message?): String? {
        if (message == null) return null
        return when {
            message.isDeleted -> "Сообщение удалено"
            message.text.isNotBlank() -> message.text
            message.type == MessageType.VOICE -> "Голосовое сообщение"
            message.type == MessageType.IMAGE -> "Фото"
            message.type == MessageType.VIDEO -> "Видео"
            message.type == MessageType.DOCUMENT -> "Документ"
            else -> null
        }
    }

    private fun normalizeMessages(list: List<Message>): List<Message> {
        val currentUserId = _uiState.value.currentUserId.orEmpty()
        return list
            .map { message ->
                if (message.senderId.isBlank() && currentUserId.isNotBlank()) {
                    message.copy(senderId = currentUserId)
                } else {
                    message
                }
            }
            .distinctBy { it.id }
            .sortedBy { it.createdAt.orEmpty() }
    }
}
