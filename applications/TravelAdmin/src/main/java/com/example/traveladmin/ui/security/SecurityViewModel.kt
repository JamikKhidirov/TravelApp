package com.example.traveladmin.ui.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.network.gotravel.dto.AdminSecurityStatsResponse
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.result.GotravelResult
import com.example.traveladmin.data.AdminRepository
import com.example.traveladmin.ui.dataOrNull
import com.example.traveladmin.ui.failureMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SecurityUiState(
    val isLoading: Boolean = true,
    val stats: AdminSecurityStatsResponse? = null,
    val statsError: String? = null,
    val events: List<AuthEventDto> = emptyList(),
    val eventsError: String? = null,
    val sessions: List<SessionDto> = emptyList(),
    val sessionsError: String? = null,
    val email: String = "",
    val event: String = "",
    val successFilter: Boolean? = null,
    val message: String? = null,
    val error: String? = null
)

/**
 * Безопасность: агрегированная статистика, журнал входов и активные сессии.
 */
@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val repository: AdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SecurityUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    statsError = null,
                    eventsError = null,
                    sessionsError = null
                )
            }
            val filters = _uiState.value

            coroutineScope {
                val statsDeferred = async { repository.getSecurityStats() }
                val eventsDeferred = async {
                    repository.getSecurityEvents(
                        email = filters.email,
                        event = filters.event,
                        success = filters.successFilter
                    )
                }
                val sessionsDeferred = async { repository.getAllSessions() }

                val statsResult = statsDeferred.await()
                val eventsResult = eventsDeferred.await()
                val sessionsResult = sessionsDeferred.await()

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        stats = statsResult.dataOrNull() ?: state.stats,
                        statsError = statsResult.failureMessage(),
                        events = eventsResult.dataOrNull() ?: state.events,
                        eventsError = eventsResult.failureMessage(),
                        sessions = sessionsResult.dataOrNull() ?: state.sessions,
                        sessionsError = sessionsResult.failureMessage()
                    )
                }
            }
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value) }
    }

    fun onEventChange(value: String) {
        _uiState.update { it.copy(event = value) }
    }

    fun setSuccessFilter(value: Boolean?) {
        _uiState.update { it.copy(successFilter = value) }
    }

    fun searchEvents() {
        viewModelScope.launch {
            val filters = _uiState.value
            _uiState.update { it.copy(isLoading = true, eventsError = null) }
            when (
                val result = repository.getSecurityEvents(
                    email = filters.email,
                    event = filters.event,
                    success = filters.successFilter
                )
            ) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(isLoading = false, events = result.data, eventsError = null)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, eventsError = result.message)
                }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun consumeError() {
        _uiState.update { it.copy(error = null) }
    }
}
