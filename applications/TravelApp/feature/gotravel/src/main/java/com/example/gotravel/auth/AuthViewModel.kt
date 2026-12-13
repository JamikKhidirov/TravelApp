package com.example.gotravel.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AuthMode { LOGIN, REGISTER }

data class AuthUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val email: String = "",
    val password: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val phone: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false,
    val userName: String? = null
) {
    val canSubmit: Boolean
        get() = email.contains("@") && password.length >= 6 &&
            (mode == AuthMode.LOGIN || (firstName.isNotBlank() && lastName.isNotBlank()))
}

/**
 * Вход и регистрация в одном экране: серверные контракты отличаются
 * только телом запроса, поэтому нет смысла делать два экрана.
 *
 * При успехе токены сохраняются в GotravelTokenStore внутри репозитория,
 * и все защищённые ручки начинают работать.
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    fun onModeChange(mode: AuthMode) {
        _uiState.update { it.copy(mode = mode, error = null) }
    }

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, error = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, error = null) }
    fun onFirstNameChange(value: String) = _uiState.update { it.copy(firstName = value, error = null) }
    fun onLastNameChange(value: String) = _uiState.update { it.copy(lastName = value, error = null) }
    fun onPhoneChange(value: String) = _uiState.update { it.copy(phone = value, error = null) }

    fun submit() {
        val state = _uiState.value
        if (!state.canSubmit || state.isLoading) return

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = if (state.mode == AuthMode.LOGIN) {
                repository.login(state.email, state.password)
            } else {
                repository.register(
                    email = state.email,
                    password = state.password,
                    firstName = state.firstName,
                    lastName = state.lastName,
                    phone = state.phone
                )
            }

            when (result) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        isSuccess = true,
                        userName = result.data.user?.firstName ?: result.data.user?.email
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
            }
        }
    }
}
