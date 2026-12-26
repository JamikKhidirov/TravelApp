package com.example.khlink.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.common.asLastSeen
import com.example.khlink.core.designsystem.theme.AppTheme
import com.example.khlink.core.designsystem.theme.ThemeController
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserSettings
import com.example.khlink.core.domain.repository.AuthRepository
import com.example.khlink.core.domain.usecase.GetProfileUseCase
import com.example.khlink.core.domain.usecase.GetSettingsUseCase
import com.example.khlink.core.domain.usecase.LogoutUseCase
import com.example.khlink.core.domain.usecase.ObservePresenceUseCase
import com.example.khlink.core.domain.usecase.RefreshPresenceUseCase
import com.example.khlink.core.domain.usecase.UpdateProfileUseCase
import com.example.khlink.core.domain.usecase.UpdateSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val user: User? = null,
    val settings: UserSettings = UserSettings(),
    val currentUserId: String? = null,
    val currentUserName: String = "",
    val currentUserAvatar: String? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isLoggingOut: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val editVisible: Boolean = false,
    val editDisplayName: String = "",
    val editUsername: String = "",
    val editAvatarUrl: String = "",
    val isOnline: Boolean = false,
    val lastSeen: String? = null,
    val loggedOut: Boolean = false
) {
    val displayName: String
        get() = user?.shownName
            ?.takeIf { it.isNotBlank() }
            ?: currentUserName.ifBlank { "Пользователь khLink" }

    val displayUsername: String
        get() = user?.username.orEmpty().ifBlank { editUsername }

    val displayAvatar: String?
        get() = user?.avatarUrl ?: currentUserAvatar

    val email: String
        get() = user?.email.orEmpty()

    val presenceText: String
        get() = if (isOnline) "в сети" else lastSeen.asLastSeen()
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val getProfileUseCase: GetProfileUseCase,
    private val updateProfileUseCase: UpdateProfileUseCase,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val observePresenceUseCase: ObservePresenceUseCase,
    private val refreshPresenceUseCase: RefreshPresenceUseCase,
    private val themeController: ThemeController,
    authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(
            currentUserId = authRepository.currentUserId.value,
            currentUserName = authRepository.currentUserName.value.orEmpty(),
            currentUserAvatar = authRepository.currentUserAvatar.value
        )
    )
    val uiState = _uiState.asStateFlow()

    val themeMode = themeController.mode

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
            observePresenceUseCase().collect { presence ->
                val selfId = _uiState.value.currentUserId
                val self = selfId?.let { presence[it] }
                _uiState.update {
                    it.copy(
                        isOnline = self?.isOnline ?: it.isOnline,
                        lastSeen = self?.lastSeen ?: it.lastSeen
                    )
                }
            }
        }

        load()
    }

    fun refresh() {
        load()
    }

    fun openEdit() {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                editVisible = true,
                editDisplayName = state.user?.displayName.orEmpty()
                    .ifBlank { state.currentUserName },
                editUsername = state.user?.username.orEmpty(),
                editAvatarUrl = state.user?.avatarUrl.orEmpty(),
                error = null
            )
        }
    }

    fun closeEdit() {
        _uiState.update { it.copy(editVisible = false) }
    }

    fun onEditDisplayName(value: String) {
        _uiState.update { it.copy(editDisplayName = value) }
    }

    fun onEditUsername(value: String) {
        _uiState.update { it.copy(editUsername = value) }
    }

    fun onEditAvatarUrl(value: String) {
        _uiState.update { it.copy(editAvatarUrl = value) }
    }

    fun saveProfile() {
        val state = _uiState.value
        if (state.isSaving) return

        val displayName = state.editDisplayName.trim()
        val username = state.editUsername.trim()
        if (displayName.isBlank()) {
            _uiState.update { it.copy(error = "Имя не может быть пустым") }
            return
        }
        if (username.length in 1..2) {
            _uiState.update { it.copy(error = "Username слишком короткий") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            when (val result = updateProfileUseCase(
                displayName = displayName,
                username = username.ifBlank { null },
                avatarUrl = state.editAvatarUrl.trim().ifBlank { null }
            )) {
                is KhResult.Success -> _uiState.update {
                    it.copy(
                        user = result.data,
                        isSaving = false,
                        editVisible = false,
                        notice = "Профиль обновлён"
                    )
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(isSaving = false, error = result.message)
                }
            }
        }
    }

    fun setTheme(mode: AppTheme) {
        themeController.setMode(mode)
        viewModelScope.launch {
            updateSettingsUseCase(theme = mode.name.lowercase())
        }
    }

    fun toggleNotifications() {
        val state = _uiState.value
        val next = !state.settings.notificationsEnabled
        _uiState.update {
            it.copy(settings = it.settings.copy(notificationsEnabled = next))
        }
        viewModelScope.launch {
            when (val result = updateSettingsUseCase(notificationsEnabled = next)) {
                is KhResult.Success -> _uiState.update {
                    it.copy(settings = result.data)
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(
                        settings = it.settings.copy(
                            notificationsEnabled = state.settings.notificationsEnabled
                        ),
                        error = result.message
                    )
                }
            }
        }
    }

    fun toggleOnlineVisibility() {
        val state = _uiState.value
        val next = !state.settings.onlineVisible
        _uiState.update {
            it.copy(settings = it.settings.copy(onlineVisible = next))
        }
        viewModelScope.launch {
            when (val result = updateSettingsUseCase(onlineVisible = next)) {
                is KhResult.Success -> _uiState.update {
                    it.copy(settings = result.data)
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(
                        settings = it.settings.copy(
                            onlineVisible = state.settings.onlineVisible
                        ),
                        error = result.message
                    )
                }
            }
        }
    }

    fun logout() {
        if (_uiState.value.isLoggingOut) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true, error = null) }
            logoutUseCase()
            _uiState.update { it.copy(isLoggingOut = false, loggedOut = true) }
        }
    }

    fun consumeNotice() {
        _uiState.update { it.copy(notice = null) }
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val profileResult = getProfileUseCase()
            val settingsResult = getSettingsUseCase()

            val user = (profileResult as? KhResult.Success)?.data
            val settings = (settingsResult as? KhResult.Success)?.data

            val error = when {
                user != null -> null
                profileResult is KhResult.Failure -> profileResult.message
                else -> null
            }

            _uiState.update { current ->
                current.copy(
                    user = user ?: current.user,
                    settings = settings ?: current.settings,
                    isLoading = false,
                    error = error
                )
            }

            val selfId = _uiState.value.currentUserId
            if (!selfId.isNullOrBlank()) {
                runCatching { refreshPresenceUseCase(listOf(selfId)) }
            }
        }
    }
}
