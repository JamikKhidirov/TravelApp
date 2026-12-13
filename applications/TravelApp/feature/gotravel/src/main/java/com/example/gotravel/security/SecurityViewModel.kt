package com.example.gotravel.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.SecuritySummaryDto
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.UserDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SecurityUiState(
    val isAuthorized: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null,

    val profile: UserDto? = null,
    val summary: SecuritySummaryDto? = null,
    val sessions: List<SessionDto> = emptyList(),
    val devices: List<DeviceDto> = emptyList(),

    val revokingId: String? = null,
    val isLoggingOut: Boolean = false,
    val message: String? = null,
    val loggedOut: Boolean = false
)

/**
 * Профиль и безопасность аккаунта.
 *
 * Собирает четыре ручки в один экран: профиль, сводку безопасности,
 * активные сессии и устройства. Выход (logout) гасит текущую сессию
 * и чистит локальный токен.
 */
@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SecurityUiState(isAuthorized = repository.isAuthorized)
    )
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun refresh() = load()

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private fun load() {
        val isAuthorized = repository.isAuthorized
        _uiState.update {
            it.copy(isAuthorized = isAuthorized, isLoading = isAuthorized, error = null)
        }
        if (!isAuthorized) return

        viewModelScope.launch {
            val profile = repository.getProfile()
            val summary = repository.getSecuritySummary()
            val sessions = repository.getSessions()
            val devices = repository.getDevices()

            val firstError = listOf(profile, summary, sessions, devices)
                .filterIsInstance<GotravelResult.Failure>()
                .firstOrNull()

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    error = firstError?.takeIf { sessions is GotravelResult.Failure }?.message,
                    profile = (profile as? GotravelResult.Success)?.data ?: state.profile,
                    summary = (summary as? GotravelResult.Success)?.data ?: state.summary,
                    sessions = (sessions as? GotravelResult.Success)?.data?.sessions
                        ?: state.sessions,
                    devices = (devices as? GotravelResult.Success)?.data?.devices
                        ?: state.devices
                )
            }
        }
    }

    fun revokeSession(sessionId: String) {
        if (_uiState.value.revokingId != null) return
        _uiState.update { it.copy(revokingId = sessionId) }

        viewModelScope.launch {
            when (val result = repository.revokeSession(sessionId)) {
                is GotravelResult.Success -> _uiState.update { state ->
                    state.copy(
                        revokingId = null,
                        message = "Сессия завершена",
                        sessions = state.sessions.filterNot { it.id == sessionId }
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(revokingId = null, message = result.message)
                }
            }
        }
    }

    fun logout() {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(isLoggingOut = true) }

        viewModelScope.launch {
            repository.logout()
            _uiState.update {
                it.copy(
                    isLoggingOut = false,
                    isAuthorized = false,
                    loggedOut = true,
                    sessions = emptyList(),
                    devices = emptyList(),
                    profile = null,
                    summary = null
                )
            }
        }
    }
}
