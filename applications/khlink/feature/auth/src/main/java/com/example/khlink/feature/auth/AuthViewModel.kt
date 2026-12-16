package com.example.khlink.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.usecase.ForgotPasswordUseCase
import com.example.khlink.core.domain.usecase.LoginUseCase
import com.example.khlink.core.domain.usecase.RegisterUseCase
import com.example.khlink.core.domain.usecase.VerifyTwoFactorUseCase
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
    val username: String = "",
    val phone: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false,
    val twoFactorRequired: Boolean = false,
    val twoFactorCode: String = "",
    val forgotDialogVisible: Boolean = false,
    val forgotEmail: String = "",
    val forgotLoading: Boolean = false,
    val forgotMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase,
    private val verifyTwoFactorUseCase: VerifyTwoFactorUseCase,
    private val registerUseCase: RegisterUseCase,
    private val forgotPasswordUseCase: ForgotPasswordUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState = _uiState.asStateFlow()

    fun setMode(mode: AuthMode) {
        _uiState.update {
            it.copy(mode = mode, error = null, twoFactorRequired = false, twoFactorCode = "")
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, error = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, error = null) }
    }

    fun onUsernameChange(value: String) {
        _uiState.update { it.copy(username = value, error = null) }
    }

    fun onPhoneChange(value: String) {
        _uiState.update { it.copy(phone = value, error = null) }
    }

    fun onTwoFactorCodeChange(value: String) {
        _uiState.update { it.copy(twoFactorCode = value.trim(), error = null) }
    }

    fun cancelTwoFactor() {
        _uiState.update {
            it.copy(twoFactorRequired = false, twoFactorCode = "", error = null)
        }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.twoFactorRequired) {
            verifyTwoFactor()
            return
        }
        val validationError = validate(state)
        if (validationError != null) {
            _uiState.update { it.copy(error = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val result = if (state.mode == AuthMode.LOGIN) {
                loginUseCase(state.email, state.password)
            } else {
                registerUseCase(
                    email = state.email,
                    password = state.password,
                    username = state.username,
                    phone = state.phone
                )
            }

            when (result) {
                is KhResult.Success -> _uiState.update {
                    it.copy(isLoading = false, isSuccess = true)
                }

                is KhResult.Failure -> _uiState.update {
                    if (result.code == "two_factor_required") {
                        it.copy(
                            isLoading = false,
                            error = null,
                            twoFactorRequired = true,
                            twoFactorCode = ""
                        )
                    } else {
                        it.copy(isLoading = false, error = result.message)
                    }
                }
            }
        }
    }

    private fun verifyTwoFactor() {
        val state = _uiState.value
        if (state.twoFactorCode.length < 4) {
            _uiState.update { it.copy(error = "Введите код из приложения-аутентификатора") }
            return
        }
        if (state.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = verifyTwoFactorUseCase(state.twoFactorCode)) {
                is KhResult.Success -> _uiState.update {
                    it.copy(isLoading = false, isSuccess = true, twoFactorRequired = false)
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    fun openForgotDialog() {
        _uiState.update {
            it.copy(
                forgotDialogVisible = true,
                forgotEmail = it.email,
                forgotMessage = null
            )
        }
    }

    fun closeForgotDialog() {
        _uiState.update { it.copy(forgotDialogVisible = false, forgotMessage = null) }
    }

    fun onForgotEmailChange(value: String) {
        _uiState.update { it.copy(forgotEmail = value) }
    }

    fun sendForgotPassword() {
        val email = _uiState.value.forgotEmail.trim()
        if (email.isBlank() || !email.contains("@")) {
            _uiState.update { it.copy(forgotMessage = "Введите корректный email") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(forgotLoading = true, forgotMessage = null) }
            when (val result = forgotPasswordUseCase(email)) {
                is KhResult.Success -> _uiState.update {
                    it.copy(
                        forgotLoading = false,
                        forgotMessage = "Письмо для восстановления отправлено"
                    )
                }

                is KhResult.Failure -> _uiState.update {
                    it.copy(forgotLoading = false, forgotMessage = result.message)
                }
            }
        }
    }

    private fun validate(state: AuthUiState): String? {
        if (state.email.isBlank() || !state.email.contains("@")) {
            return "Введите корректный email"
        }
        if (state.password.isBlank()) {
            return "Введите пароль"
        }
        if (state.mode == AuthMode.REGISTER) {
            if (state.password.length < 8) {
                return "Пароль должен быть не короче 8 символов"
            }
            if (state.username.length < 3) {
                return "Username должен быть не короче 3 символов"
            }
            if (state.phone.isNotBlank() && state.phone.length < 5) {
                return "Телефон слишком короткий"
            }
        }
        return null
    }
}
