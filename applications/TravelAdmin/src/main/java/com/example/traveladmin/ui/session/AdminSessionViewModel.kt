package com.example.traveladmin.ui.session

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.network.gotravel.dto.UserDto
import com.example.network.gotravel.result.GotravelResult
import com.example.traveladmin.data.AdminRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Состояние входа в админ-контур.
 *
 * При старте проверяем сохранённый токен через /auth/me: наличие токена
 * ещё не значит, что он действителен и что роль всё ещё admin.
 */
data class AdminSessionState(
    val isChecking: Boolean = true,
    val isLoggingIn: Boolean = false,
    val user: UserDto? = null,
    val error: String? = null
)

@HiltViewModel
class AdminSessionViewModel @Inject constructor(
    private val repository: AdminRepository
) : ViewModel() {

    private val _state = MutableStateFlow(AdminSessionState())
    val state = _state.asStateFlow()

    init {
        restore()
    }

    private fun restore() {
        viewModelScope.launch {
            if (!repository.isAuthorized) {
                _state.update { it.copy(isChecking = false) }
                return@launch
            }
            when (val result = repository.restoreSession()) {
                is GotravelResult.Success ->
                    _state.update { it.copy(isChecking = false, user = result.data) }

                is GotravelResult.Failure ->
                    _state.update { it.copy(isChecking = false, user = null) }
            }
        }
    }

    fun login(email: String, password: String) {
        if (_state.value.isLoggingIn) return
        if (email.isBlank() || password.isBlank()) {
            _state.update { it.copy(error = "Введите email и пароль") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoggingIn = true, error = null) }
            when (val result = repository.login(email, password)) {
                is GotravelResult.Success ->
                    _state.update { it.copy(isLoggingIn = false, user = result.data) }

                is GotravelResult.Failure ->
                    _state.update { it.copy(isLoggingIn = false, error = result.message) }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _state.update { AdminSessionState(isChecking = false) }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
