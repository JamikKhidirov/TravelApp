package com.example.khlink.presentation.chat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.network.KhResult
import com.example.khlink.core.network.RealtimeService
import com.example.khlink.core.network.stringAny
import com.example.khlink.core.util.asLastSeen
import com.example.khlink.domain.model.Chat
import com.example.khlink.domain.model.Message
import com.example.khlink.domain.repository.AuthRepository
import com.example.khlink.domain.usecase.GetChatUseCase
import com.example.khlink.domain.usecase.GetMessagesUseCase
import com.example.khlink.domain.usecase.MarkChatReadUseCase
import com.example.khlink.domain.usecase.SendMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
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
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val peerTyping: Boolean = false,
    val isRealtimeOnline: Boolean = false,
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

@HiltViewModel
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getChatUseCase: GetChatUseCase,
    private val getMessagesUseCase: GetMessagesUseCase,
    private val sendMessageUseCase: SendMessageUseCase,
    private val markChatReadUseCase: MarkChatReadUseCase,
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

    private var loadJob: Job? = null
    private var reloadJob: Job? = null
    private var typingJob: Job? = null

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
                val payload = event.payload
                val eventChatId = payload?.stringAny("chat_id", "chatId")
                val belongsHere = eventChatId == null || eventChatId == chatId

                if (type.contains("typing") && belongsHere) {
                    _uiState.update { it.copy(peerTyping = true) }
                    typingJob?.cancel()
                    typingJob = viewModelScope.launch {
                        delay(3_000)
                        _uiState.update { state -> state.copy(peerTyping = false) }
                    }
                    return@collect
                }

                if ((type.contains("message") || type.contains("chat")) && belongsHere) {
                    reloadJob?.cancel()
                    reloadJob = viewModelScope.launch {
                        delay(500)
                        load(showLoading = false)
                    }
                }
            }
        }

        load(showLoading = true)
    }

    fun refresh() {
        load(showLoading = _uiState.value.messages.isEmpty())
    }

    fun onDraftChange(value: String) {
        _uiState.update { it.copy(draft = value) }
    }

    fun send() {
        val state = _uiState.value
        val text = state.draft.trim()
        if (text.isBlank() || state.isSending) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, draft = "", error = null) }

            when (val result = sendMessageUseCase(chatId, text)) {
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

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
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
                markChatReadUseCase(chatId)
            }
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
