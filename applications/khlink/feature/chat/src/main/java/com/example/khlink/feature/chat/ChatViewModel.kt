package com.example.khlink.feature.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.common.asLastSeen
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageType
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.domain.repository.AuthRepository
import com.example.khlink.core.domain.usecase.DeleteMessageForAllUseCase
import com.example.khlink.core.domain.usecase.DeleteMessageUseCase
import com.example.khlink.core.domain.usecase.EditMessageUseCase
import com.example.khlink.core.domain.usecase.GetChatUseCase
import com.example.khlink.core.domain.usecase.GetMessagesUseCase
import com.example.khlink.core.domain.usecase.MarkChatReadUseCase
import com.example.khlink.core.domain.usecase.PinMessageUseCase
import com.example.khlink.core.domain.usecase.ReactMessageUseCase
import com.example.khlink.core.domain.usecase.RemoveReactionUseCase
import com.example.khlink.core.domain.usecase.SendMediaMessageUseCase
import com.example.khlink.core.domain.usecase.SendMessageUseCase
import com.example.khlink.core.domain.usecase.StartCallUseCase
import com.example.khlink.core.domain.usecase.TypingUseCase
import com.example.khlink.core.domain.usecase.UploadMediaUseCase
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
        get() = chat?.peer(currentUserId)?.isOnline == true

    val headerStatus: String
        get() = when {
            peerTyping -> "печатает…"
            chat?.isGroup() == true -> {
                val count = chat?.participants?.size ?: 0
                if (count > 0) "$count участников" else "Групповой чат"
            }

            peerOnline -> "в сети"
            else -> chat?.peer(currentUserId)?.lastSeen?.asLastSeen().orEmpty()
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
                                if (msg.id == editing.id) result.data else msg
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

        val replyId = state.replyTo?.id
        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, draft = "", error = null) }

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
                        current.copy(
                            isSending = false,
                            replyTo = null,
                            messages = normalizeMessages(
                                current.messages.filterNot { it.id == sent.id } + sent
                            )
                        )
                    }
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(
                        isSending = false,
                        draft = it.draft.ifBlank { text },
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
        val replyId = state.replyTo?.id

        viewModelScope.launch {
            _uiState.update {
                it.copy(isUploading = true, uploadingFileName = safeName, error = null)
            }

            when (val uploadResult = uploadMediaUseCase(uploadType, safeName, mimeType, bytes)) {
                is KhResult.Failure -> _uiState.update {
                    it.copy(
                        isUploading = false,
                        uploadingFileName = null,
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
                            current.copy(
                                isUploading = false,
                                uploadingFileName = null,
                                replyTo = null,
                                draft = if (current.draft.trim() == caption) "" else current.draft,
                                messages = normalizeMessages(
                                    current.messages.filterNot { it.id == sent.id } + sent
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
        val me = _uiState.value.currentUserId
        val mine = message.reactions.firstOrNull { it.emoji == emoji }
            ?.users?.contains(me) == true
        viewModelScope.launch {
            val result = if (mine) {
                removeReactionUseCase(message.id, emoji)
            } else {
                reactMessageUseCase(message.id, emoji)
            }
            when (result) {
                is KhResult.Success -> load(showLoading = false)
                is KhResult.Failure -> _uiState.update { it.copy(error = result.message) }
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
                current.copy(
                    chat = chat ?: current.chat,
                    messages = messages?.let(::normalizeMessages) ?: current.messages,
                    isLoading = false,
                    error = error
                )
            }

            if (messages != null) {
                markIncomingRead(messages)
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
