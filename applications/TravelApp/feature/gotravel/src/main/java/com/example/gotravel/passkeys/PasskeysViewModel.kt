package com.example.gotravel.passkeys

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.PasskeyDto
import com.example.network.gotravel.dto.PasskeyLoginBeginDto
import com.example.network.gotravel.dto.PasskeyLoginFinishRequest
import com.example.network.gotravel.dto.PasskeyRegisterFinishRequest
import com.example.network.gotravel.dto.PasskeyRegistrationBeginDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PasskeysUiState(
    val isAuthorized: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null,
    val passkeys: List<PasskeyDto> = emptyList(),

    val isBusy: Boolean = false,
    val busyAction: String? = null,
    val message: String? = null,

    /** POST /auth/passkeys/register/begin */
    val registerBegin: PasskeyRegistrationBeginDto? = null,
    val registerCredentialId: String = "",
    val registerClientDataJson: String = "",
    val registerAttestationObject: String = "",
    val registerTransports: String = "internal",
    val registerResult: String? = null,
    val registerError: String? = null,

    /** POST /auth/passkeys/login/begin */
    val loginEmail: String = "",
    val loginBegin: PasskeyLoginBeginDto? = null,
    val loginCredentialId: String = "",
    val loginClientDataJson: String = "",
    val loginResult: String? = null,
    val loginError: String? = null,

    val loggedIn: Boolean = false
)

/**
 * Ключи доступа (WebAuthn):
 *  - список и удаление;
 *  - регистрация: begin → ответ аутентификатора → finish;
 *  - вход: begin по email → ответ аутентификатора → finish.
 *
 * Платформенный аутентификатор на эмуляторе недоступен, поэтому экран
 * честно показывает ответы begin и позволяет передать ответ аутентификатора
 * вручную — сервер валидирует подпись и возвращает понятную ошибку.
 */
@HiltViewModel
class PasskeysViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PasskeysUiState(isAuthorized = repository.isAuthorized)
    )
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun syncAuth() {
        val authorized = repository.isAuthorized
        if (authorized != _uiState.value.isAuthorized) load()
    }

    fun refresh() = load()

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private fun load() {
        val authorized = repository.isAuthorized
        _uiState.update {
            it.copy(
                isAuthorized = authorized,
                isLoading = authorized,
                error = null,
                passkeys = if (authorized) it.passkeys else emptyList()
            )
        }
        if (!authorized) return
        viewModelScope.launch {
            when (val result = repository.getPasskeys()) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(isLoading = false, passkeys = result.data, error = null)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    fun deletePasskey(id: String) {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, busyAction = "delete:$id", message = null) }
        viewModelScope.launch {
            when (val result = repository.deletePasskey(id)) {
                is GotravelResult.Success -> _uiState.update { state ->
                    state.copy(
                        isBusy = false,
                        busyAction = null,
                        passkeys = state.passkeys.filterNot { it.id == id },
                        message = "Ключ удалён"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isBusy = false, busyAction = null, message = result.message)
                }
            }
        }
    }

    // --- регистрация ---

    fun registerBegin() {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                isBusy = true,
                busyAction = "register-begin",
                registerError = null,
                registerResult = null,
                registerCredentialId = "",
                registerClientDataJson = "",
                registerAttestationObject = ""
            )
        }
        viewModelScope.launch {
            when (val result = repository.passkeyRegisterBegin()) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyAction = null,
                        registerBegin = result.data,
                        message = "Получен challenge для регистрации"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyAction = null,
                        registerError = result.message
                    )
                }
            }
        }
    }

    fun onRegisterCredentialIdChange(value: String) = _uiState.update {
        it.copy(registerCredentialId = value.trim(), registerError = null)
    }

    fun onRegisterClientDataJsonChange(value: String) = _uiState.update {
        it.copy(registerClientDataJson = value.trim(), registerError = null)
    }

    fun onRegisterAttestationObjectChange(value: String) = _uiState.update {
        it.copy(registerAttestationObject = value.trim(), registerError = null)
    }

    fun onRegisterTransportsChange(value: String) = _uiState.update {
        it.copy(registerTransports = value.trim())
    }

    fun registerFinish() {
        val state = _uiState.value
        val begin = state.registerBegin ?: return
        if (state.isBusy) return
        val challengeToken = begin.challengeToken.orEmpty()
        if (state.registerCredentialId.isBlank()) {
            _uiState.update { it.copy(registerError = "Укажите credential_id") }
            return
        }
        if (challengeToken.isBlank()) {
            _uiState.update { it.copy(registerError = "Сервер не вернул challenge_token") }
            return
        }
        _uiState.update { it.copy(isBusy = true, busyAction = "register-finish", registerError = null, registerResult = null) }
        viewModelScope.launch {
            val result = repository.passkeyRegisterFinish(
                PasskeyRegisterFinishRequest(
                    credentialId = state.registerCredentialId,
                    clientDataJson = state.registerClientDataJson.takeIf { it.isNotBlank() },
                    attestationObject = state.registerAttestationObject.takeIf { it.isNotBlank() },
                    transports = state.registerTransports.takeIf { it.isNotBlank() },
                    challengeToken = challengeToken
                )
            )
            when (result) {
                is GotravelResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyAction = null,
                            registerResult = "Ключ зарегистрирован",
                            message = "Passkey успешно зарегистрирован"
                        )
                    }
                    refresh()
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyAction = null,
                        registerError = "Сервер отклонил ответ аутентификатора: ${result.message}"
                    )
                }
            }
        }
    }

    // --- вход ---

    fun onLoginEmailChange(value: String) = _uiState.update {
        it.copy(loginEmail = value.trim(), loginError = null)
    }

    fun onLoginCredentialIdChange(value: String) = _uiState.update {
        it.copy(loginCredentialId = value.trim(), loginError = null)
    }

    fun onLoginClientDataJsonChange(value: String) = _uiState.update {
        it.copy(loginClientDataJson = value.trim(), loginError = null)
    }

    fun loginBegin() {
        val state = _uiState.value
        if (state.isBusy) return
        if (!state.loginEmail.contains("@")) {
            _uiState.update { it.copy(loginError = "Введите email аккаунта") }
            return
        }
        _uiState.update {
            it.copy(
                isBusy = true,
                busyAction = "login-begin",
                loginError = null,
                loginResult = null,
                loginBegin = null,
                loginCredentialId = "",
                loginClientDataJson = ""
            )
        }
        viewModelScope.launch {
            when (val result = repository.passkeyLoginBegin(state.loginEmail)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyAction = null,
                        loginBegin = result.data,
                        message = "Получен challenge для входа"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyAction = null,
                        loginError = result.message
                    )
                }
            }
        }
    }

    fun loginFinish() {
        val state = _uiState.value
        val begin = state.loginBegin ?: return
        if (state.isBusy) return
        val challengeToken = begin.challengeToken.orEmpty()
        if (state.loginCredentialId.isBlank()) {
            _uiState.update { it.copy(loginError = "Укажите credential_id") }
            return
        }
        if (challengeToken.isBlank()) {
            _uiState.update { it.copy(loginError = "Сервер не вернул challenge_token") }
            return
        }
        _uiState.update { it.copy(isBusy = true, busyAction = "login-finish", loginError = null, loginResult = null) }
        viewModelScope.launch {
            val result = repository.passkeyLoginFinish(
                PasskeyLoginFinishRequest(
                    credentialId = state.loginCredentialId,
                    clientDataJson = state.loginClientDataJson.takeIf { it.isNotBlank() },
                    challengeToken = challengeToken
                )
            )
            when (result) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyAction = null,
                        loggedIn = true,
                        loginResult = "Вход выполнен: ${result.data.user?.email ?: "сессия сохранена"}",
                        message = "Вы вошли по ключу доступа"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyAction = null,
                        loginError = "Сервер отклонил вход: ${result.message}"
                    )
                }
            }
        }
    }
}
