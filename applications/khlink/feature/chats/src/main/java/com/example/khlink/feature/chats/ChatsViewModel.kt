package com.example.khlink.feature.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserPresence
import com.example.khlink.core.domain.repository.AuthRepository
import com.example.khlink.core.domain.usecase.GetChatsUseCase
import com.example.khlink.core.domain.usecase.ObservePresenceUseCase
import com.example.khlink.core.domain.usecase.RefreshPresenceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ChatFilter { ALL, UNREAD, GROUPS }

data class ChatsUiState(
    val chats: List<Chat> = emptyList(),
    val currentUserId: String? = null,
    val currentUserName: String = "",
    val currentUserAvatar: String? = null,
    val query: String = "",
    val filter: ChatFilter = ChatFilter.ALL,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isRealtimeOnline: Boolean = false,
    val error: String? = null
) {
    val unreadTotal: Int
        get() = chats.sumOf { it.unreadCount }

    fun visibleChats(): List<Chat> {
        val trimmed = query.trim()
        return chats.filter { chat ->
            val matchesQuery = trimmed.isBlank() ||
                chat.displayTitle(currentUserId).contains(trimmed, ignoreCase = true) ||
                chat.lastMessage?.text?.contains(trimmed, ignoreCase = true) == true
            val matchesFilter = when (filter) {
                ChatFilter.ALL -> true
                ChatFilter.UNREAD -> chat.unreadCount > 0
                ChatFilter.GROUPS -> chat.isGroup()
            }
            matchesQuery && matchesFilter
        }
    }
}

@HiltViewModel
class ChatsViewModel @Inject constructor(
    private val getChatsUseCase: GetChatsUseCase,
    private val observePresenceUseCase: ObservePresenceUseCase,
    private val refreshPresenceUseCase: RefreshPresenceUseCase,
    authRepository: AuthRepository,
    realtimeService: RealtimeService
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ChatsUiState(
            currentUserId = authRepository.currentUserId.value,
            currentUserName = authRepository.currentUserName.value.orEmpty(),
            currentUserAvatar = authRepository.currentUserAvatar.value
        )
    )
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var reconnectJob: Job? = null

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
                val interesting = type.contains("message") ||
                    type.contains("chat") ||
                    type.contains("typing") ||
                    type.contains("presence")
                if (!interesting) return@collect

                reconnectJob?.cancel()
                reconnectJob = viewModelScope.launch {
                    delay(650)
                    load(showLoading = false)
                }
            }
        }

        viewModelScope.launch {
            observePresenceUseCase().collect { presence ->
                _uiState.update { state ->
                    state.copy(
                        chats = state.chats.map { chat ->
                            chat.withPresence(presence)
                        }
                    )
                }
            }
        }

        load(showLoading = true)
    }

    fun refresh() {
        load(showLoading = _uiState.value.chats.isEmpty())
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun onFilterChange(filter: ChatFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun load(showLoading: Boolean) {
        if (loadJob?.isActive == true) return

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = showLoading && it.chats.isEmpty(),
                    isRefreshing = !showLoading && it.chats.isNotEmpty(),
                    error = null
                )
            }

            when (val result = getChatsUseCase()) {
                is KhResult.Success -> {
                    val presence = runCatching {
                        // Подтягиваем presence по собеседникам перед отображением.
                        val peerIds = result.data
                            .flatMap { chat -> chat.participants.map { it.id } }
                            .filter { it.isNotBlank() && it != _uiState.value.currentUserId }
                            .distinct()
                        if (peerIds.isNotEmpty()) {
                            refreshPresenceUseCase(peerIds)
                        }
                        observePresenceUseCase().value
                    }.getOrNull().orEmpty()
                    _uiState.update {
                        it.copy(
                            chats = result.data.map { chat -> chat.withPresence(presence) },
                            isLoading = false,
                            isRefreshing = false,
                            error = null
                        )
                    }
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = result.message
                    )
                }
            }
        }
    }

    private fun Chat.withPresence(presence: Map<String, UserPresence>): Chat {
        if (presence.isEmpty()) return this
        return copy(
            participants = participants.map { user ->
                val p = presence[user.id] ?: return@map user
                user.copy(
                    isOnline = p.isOnline,
                    lastSeen = p.lastSeen ?: user.lastSeen
                )
            }
        )
    }
}
