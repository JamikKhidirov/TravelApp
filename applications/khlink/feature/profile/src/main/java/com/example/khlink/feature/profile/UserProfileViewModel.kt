package com.example.khlink.feature.profile

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.common.asLastSeen
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserPresence
import com.example.khlink.core.domain.repository.AuthRepository
import com.example.khlink.core.domain.usecase.GetUserUseCase
import com.example.khlink.core.domain.usecase.ObservePresenceUseCase
import com.example.khlink.core.domain.usecase.RefreshPresenceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserProfileUiState(
    val userId: String = "",
    val user: User? = null,
    val isLoading: Boolean = true,
    val error: String? = null,
    val isSelf: Boolean = false,
    val isOnline: Boolean = false,
    val lastSeen: String? = null
) {
    val displayName: String
        get() = user?.displayName?.takeIf { it.isNotBlank() }
            ?: user?.username?.takeIf { it.isNotBlank() }
            ?: "Пользователь"

    val username: String
        get() = user?.username.orEmpty()

    val avatarUrl: String?
        get() = user?.avatarUrl

    val email: String
        get() = user?.email.orEmpty()

    val bio: String
        get() = user?.bio.orEmpty()

    val status: String
        get() = user?.status.orEmpty()

    val presenceText: String
        get() = when {
            isSelf -> "Это ваш профиль"
            isOnline -> "в сети"
            else -> lastSeen.asLastSeen().ifBlank { "не в сети" }
        }
}

@HiltViewModel
class UserProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getUserUseCase: GetUserUseCase,
    observePresenceUseCase: ObservePresenceUseCase,
    private val refreshPresenceUseCase: RefreshPresenceUseCase,
    authRepository: AuthRepository
) : ViewModel() {

    private val userId: String = savedStateHandle.get<String>("userId").orEmpty()

    private val _uiState = MutableStateFlow(
        UserProfileUiState(
            userId = userId,
            isSelf = userId.isNotBlank() && userId == authRepository.currentUserId.value
        )
    )
    val uiState = _uiState.asStateFlow()

    private var loadJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            authRepository.currentUserId.collect { selfId ->
                _uiState.update {
                    it.copy(isSelf = userId.isNotBlank() && userId == selfId)
                }
            }
        }
        viewModelScope.launch {
            observePresenceUseCase().collect { map ->
                val presence = map[userId] ?: return@collect
                applyPresence(presence)
            }
        }
        load()
    }

    fun refresh() {
        load()
    }

    private fun applyPresence(presence: UserPresence) {
        _uiState.update { state ->
            state.copy(
                isOnline = presence.isOnline,
                lastSeen = presence.lastSeen ?: state.lastSeen,
                user = state.user?.copy(
                    isOnline = presence.isOnline,
                    lastSeen = presence.lastSeen ?: state.user.lastSeen
                )
            )
        }
    }

    private fun load() {
        if (userId.isBlank()) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    error = "Не удалось определить пользователя"
                )
            }
            return
        }
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = getUserUseCase(userId)) {
                is KhResult.Success -> {
                    val user = result.data.takeIf { it.id.isNotBlank() } ?: User(id = userId)
                    _uiState.update { state ->
                        state.copy(
                            user = user,
                            isLoading = false,
                            error = null,
                            isOnline = user.isOnline,
                            lastSeen = user.lastSeen ?: state.lastSeen
                        )
                    }
                    runCatching { refreshPresenceUseCase(listOf(userId)) }
                }

                is KhResult.Failure -> _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        error = result.message
                    )
                }
            }
        }
    }
}
