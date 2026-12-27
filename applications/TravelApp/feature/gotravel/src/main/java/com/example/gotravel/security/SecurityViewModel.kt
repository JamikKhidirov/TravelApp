package com.example.gotravel.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.DeviceTokenDto
import com.example.network.gotravel.dto.MfaSetupDto
import com.example.network.gotravel.dto.MfaStatusDto
import com.example.network.gotravel.dto.SecuritySummaryDto
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.SessionIpsDto
import com.example.network.gotravel.dto.UserDto
import com.example.network.gotravel.result.GotravelResult
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import kotlin.coroutines.resume

data class SecurityUiState(
    val isAuthorized: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null,

    val profile: UserDto? = null,
    val summary: SecuritySummaryDto? = null,
    val sessions: List<SessionDto> = emptyList(),
    val devices: List<DeviceDto> = emptyList(),
    val loginHistory: List<AuthEventDto> = emptyList(),
    val loginHistoryTotal: Int? = null,
    val mfaStatus: MfaStatusDto? = null,
    val mfaSetup: MfaSetupDto? = null,
    val pushDevices: List<DeviceTokenDto> = emptyList(),

    val sessionIps: SessionIpsDto? = null,
    val sessionIpsLoadingId: String? = null,

    val revokingId: String? = null,
    val deviceActionId: String? = null,
    val isLoggingOut: Boolean = false,
    val isLoggingOutOthers: Boolean = false,
    val isRegisteringPush: Boolean = false,
    /** Ручной ввод push-токена (если FCM недоступен, например без google-services.json). */
    val manualPushToken: String = "",
    val message: String? = null,
    val loggedOut: Boolean = false,

    // --- редактирование профиля ---
    val isEditingProfile: Boolean = false,
    val editFirstName: String = "",
    val editLastName: String = "",
    val editPhone: String = "",
    val isSavingProfile: Boolean = false,
    val profileError: String? = null,

    // --- смена пароля ---
    val showPasswordForm: Boolean = false,
    val oldPassword: String = "",
    val newPassword: String = "",
    val isChangingPassword: Boolean = false,
    val passwordError: String? = null,

    // --- MFA ---
    val mfaCode: String = "",
    val isMfaBusy: Boolean = false,
    val mfaError: String? = null
)

/**
 * Профиль и безопасность аккаунта.
 *
 * Собирает ручки GoTravel в один экран: профиль, сводку безопасности,
 * сессии (и их IP), устройства, MFA (TOTP), историю входов, push-устройства,
 * а также смену пароля и выходы (текущий / другие / все).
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

    /** Подхватывает изменение авторизации при возврате на экран. */
    fun syncAuth() {
        if (repository.isAuthorized != _uiState.value.isAuthorized) {
            load()
        }
    }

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
            val history = repository.getLoginHistory()
            val mfaStatus = repository.mfaStatus()
            val pushDevices = repository.getPushDevices()

            val firstError = listOf(profile, summary, sessions, devices, history, mfaStatus)
                .filterIsInstance<GotravelResult.Failure>()
                .firstOrNull()

            _uiState.update { state ->
                state.copy(
                    isAuthorized = repository.isAuthorized,
                    isLoading = false,
                    error = firstError?.takeIf { sessions is GotravelResult.Failure }?.message,
                    profile = (profile as? GotravelResult.Success)?.data ?: state.profile,
                    summary = (summary as? GotravelResult.Success)?.data ?: state.summary,
                    sessions = (sessions as? GotravelResult.Success)?.data?.sessions
                        ?: state.sessions,
                    devices = (devices as? GotravelResult.Success)?.data?.devices
                        ?: state.devices,
                    loginHistory = (history as? GotravelResult.Success)?.data?.items
                        ?: state.loginHistory,
                    loginHistoryTotal = (history as? GotravelResult.Success)?.data?.total
                        ?: state.loginHistoryTotal,
                    mfaStatus = (mfaStatus as? GotravelResult.Success)?.data
                        ?: state.mfaStatus,
                    pushDevices = (pushDevices as? GotravelResult.Success)?.data
                        ?: state.pushDevices
                )
            }
        }
    }

    // --- профиль ---

    fun startEditProfile() {
        val profile = _uiState.value.profile
        _uiState.update {
            it.copy(
                isEditingProfile = true,
                editFirstName = profile?.firstName.orEmpty(),
                editLastName = profile?.lastName.orEmpty(),
                editPhone = profile?.phone.orEmpty(),
                profileError = null
            )
        }
    }

    fun cancelEditProfile() = _uiState.update {
        it.copy(isEditingProfile = false, profileError = null)
    }

    fun onEditFirstNameChange(value: String) = _uiState.update {
        it.copy(editFirstName = value, profileError = null)
    }

    fun onEditLastNameChange(value: String) = _uiState.update {
        it.copy(editLastName = value, profileError = null)
    }

    fun onEditPhoneChange(value: String) = _uiState.update {
        it.copy(editPhone = value, profileError = null)
    }

    fun saveProfile() {
        val state = _uiState.value
        if (state.isSavingProfile) return
        if (state.editFirstName.isBlank() || state.editLastName.isBlank()) {
            _uiState.update { it.copy(profileError = "Имя и фамилия не могут быть пустыми") }
            return
        }
        _uiState.update { it.copy(isSavingProfile = true, profileError = null) }
        viewModelScope.launch {
            when (val result = repository.updateProfile(
                firstName = state.editFirstName.trim(),
                lastName = state.editLastName.trim(),
                phone = state.editPhone.trim()
            )) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isSavingProfile = false,
                        isEditingProfile = false,
                        profile = result.data,
                        message = "Профиль обновлён"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isSavingProfile = false, profileError = result.message)
                }
            }
        }
    }

    // --- смена пароля ---

    fun togglePasswordForm() = _uiState.update {
        it.copy(
            showPasswordForm = !it.showPasswordForm,
            oldPassword = "",
            newPassword = "",
            passwordError = null
        )
    }

    fun onOldPasswordChange(value: String) = _uiState.update {
        it.copy(oldPassword = value, passwordError = null)
    }

    fun onNewPasswordChange(value: String) = _uiState.update {
        it.copy(newPassword = value, passwordError = null)
    }

    fun changePassword() {
        val state = _uiState.value
        if (state.isChangingPassword) return
        val validationError = when {
            state.oldPassword.isBlank() -> "Введите текущий пароль"
            state.newPassword.length < 6 -> "Новый пароль должен быть не короче 6 символов"
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(passwordError = validationError) }
            return
        }
        _uiState.update { it.copy(isChangingPassword = true, passwordError = null) }
        viewModelScope.launch {
            when (val result = repository.changePassword(state.oldPassword, state.newPassword)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isChangingPassword = false,
                        showPasswordForm = false,
                        oldPassword = "",
                        newPassword = "",
                        sessions = it.sessions.filter { session -> session.isCurrent == true },
                        message = "Пароль изменён, остальные сессии завершены"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isChangingPassword = false, passwordError = result.message)
                }
            }
        }
    }

    // --- MFA ---

    fun onMfaCodeChange(value: String) = _uiState.update {
        it.copy(mfaCode = value.filter(Char::isDigit).take(6), mfaError = null)
    }

    fun setupMfa() {
        if (_uiState.value.isMfaBusy) return
        _uiState.update { it.copy(isMfaBusy = true, mfaError = null) }
        viewModelScope.launch {
            when (val result = repository.mfaSetup()) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isMfaBusy = false,
                        mfaSetup = result.data,
                        mfaCode = "",
                        message = "Секрет готов — добавьте его в приложение-аутентификатор"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isMfaBusy = false, mfaError = result.message)
                }
            }
        }
    }

    fun enableMfa() {
        val state = _uiState.value
        if (state.isMfaBusy) return
        if (state.mfaCode.length < 6) {
            _uiState.update { it.copy(mfaError = "Введите 6-значный код") }
            return
        }
        _uiState.update { it.copy(isMfaBusy = true, mfaError = null) }
        viewModelScope.launch {
            when (val result = repository.mfaEnable(state.mfaCode)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isMfaBusy = false,
                        mfaSetup = null,
                        mfaCode = "",
                        mfaStatus = (it.mfaStatus ?: MfaStatusDto())
                            .copy(enabled = true, configured = true),
                        profile = it.profile?.copy(mfaEnabled = true),
                        message = "Двухфакторная аутентификация включена"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isMfaBusy = false, mfaError = result.message)
                }
            }
        }
    }

    fun disableMfa() {
        val state = _uiState.value
        if (state.isMfaBusy) return
        if (state.mfaCode.length < 6) {
            _uiState.update { it.copy(mfaError = "Введите 6-значный код") }
            return
        }
        _uiState.update { it.copy(isMfaBusy = true, mfaError = null) }
        viewModelScope.launch {
            when (val result = repository.mfaDisable(state.mfaCode)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isMfaBusy = false,
                        mfaSetup = null,
                        mfaCode = "",
                        mfaStatus = (it.mfaStatus ?: MfaStatusDto())
                            .copy(enabled = false, configured = false),
                        profile = it.profile?.copy(mfaEnabled = false),
                        message = "Двухфакторная аутентификация отключена"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isMfaBusy = false, mfaError = result.message)
                }
            }
        }
    }

    // --- сессии ---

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

    fun showSessionIps(sessionId: String) {
        if (_uiState.value.sessionIpsLoadingId != null) return
        _uiState.update { it.copy(sessionIpsLoadingId = sessionId) }
        viewModelScope.launch {
            when (val result = repository.getSessionIps(sessionId)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(sessionIpsLoadingId = null, sessionIps = result.data)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(sessionIpsLoadingId = null, message = result.message)
                }
            }
        }
    }

    fun logoutOthers() {
        if (_uiState.value.isLoggingOutOthers) return
        _uiState.update { it.copy(isLoggingOutOthers = true) }
        viewModelScope.launch {
            when (val result = repository.logoutOthers()) {
                is GotravelResult.Success -> _uiState.update { state ->
                    state.copy(
                        isLoggingOutOthers = false,
                        sessions = state.sessions.filter { it.isCurrent == true },
                        message = "Другие сессии завершены"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoggingOutOthers = false, message = result.message)
                }
            }
        }
    }

    // --- устройства ---

    fun toggleTrust(device: DeviceDto) {
        val id = device.id ?: return
        if (_uiState.value.deviceActionId != null) return
        val next = !(device.trusted == true)
        _uiState.update { it.copy(deviceActionId = id) }
        viewModelScope.launch {
            when (val result = repository.trustDevice(id, next)) {
                is GotravelResult.Success -> _uiState.update { state ->
                    state.copy(
                        deviceActionId = null,
                        message = if (next) "Устройство отмечено доверенным" else "Доверие снято",
                        devices = state.devices.map {
                            if (it.id == id) it.copy(trusted = next) else it
                        }
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(deviceActionId = null, message = result.message)
                }
            }
        }
    }

    fun toggleBlock(device: DeviceDto) {
        val id = device.id ?: return
        if (_uiState.value.deviceActionId != null) return
        val next = !(device.blocked == true)
        _uiState.update { it.copy(deviceActionId = id) }
        viewModelScope.launch {
            when (val result = repository.blockDevice(id, next)) {
                is GotravelResult.Success -> _uiState.update { state ->
                    state.copy(
                        deviceActionId = null,
                        message = if (next) "Устройство заблокировано" else "Блокировка снята",
                        devices = state.devices.map {
                            if (it.id == id) it.copy(blocked = next) else it
                        }
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(deviceActionId = null, message = result.message)
                }
            }
        }
    }

    fun deleteDevice(device: DeviceDto) {
        val id = device.id ?: return
        if (_uiState.value.deviceActionId != null) return
        _uiState.update { it.copy(deviceActionId = id) }
        viewModelScope.launch {
            when (val result = repository.deleteDevice(id)) {
                is GotravelResult.Success -> _uiState.update { state ->
                    state.copy(
                        deviceActionId = null,
                        message = "Устройство удалено",
                        devices = state.devices.filterNot { it.id == id }
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(deviceActionId = null, message = result.message)
                }
            }
        }
    }

    // --- push-устройства ---

    fun registerCurrentPushDevice() {
        if (_uiState.value.isRegisteringPush) return
        _uiState.update { it.copy(isRegisteringPush = true) }
        viewModelScope.launch {
            val token = fetchFcmToken()
            if (token.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        isRegisteringPush = false,
                        message = "FCM-токен недоступен — введите push-токен вручную ниже"
                    )
                }
                return@launch
            }
            performPushRegistration(token)
        }
    }

    fun onManualPushTokenChange(value: String) =
        _uiState.update { it.copy(manualPushToken = value.trim().take(512)) }

    /** Регистрирует введённый вручную push-токен (POST /devices). */
    fun registerManualPushToken() {
        if (_uiState.value.isRegisteringPush) return
        val token = _uiState.value.manualPushToken.trim()
        if (token.isBlank()) {
            _uiState.update { it.copy(message = "Введите push-токен") }
            return
        }
        _uiState.update { it.copy(isRegisteringPush = true) }
        viewModelScope.launch { performPushRegistration(token) }
    }

    private suspend fun performPushRegistration(token: String) {
        when (val result = repository.registerPushDevice(token)) {
            is GotravelResult.Success -> {
                val devices = repository.getPushDevices()
                _uiState.update { state ->
                    state.copy(
                        isRegisteringPush = false,
                        manualPushToken = "",
                        pushDevices = (devices as? GotravelResult.Success)?.data
                            ?: state.pushDevices,
                        message = "Push-уведомления подключены"
                    )
                }
            }

            is GotravelResult.Failure -> _uiState.update {
                it.copy(isRegisteringPush = false, message = result.message)
            }
        }
    }

    fun unregisterPushDevice(token: String) {
        if (_uiState.value.isRegisteringPush) return
        _uiState.update { it.copy(isRegisteringPush = true) }
        viewModelScope.launch {
            when (val result = repository.unregisterPushDevice(token)) {
                is GotravelResult.Success -> _uiState.update { state ->
                    state.copy(
                        isRegisteringPush = false,
                        pushDevices = state.pushDevices.filterNot { it.token == token },
                        message = "Push-токен удалён"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isRegisteringPush = false, message = result.message)
                }
            }
        }
    }

    private suspend fun fetchFcmToken(): String? = suspendCancellableCoroutine { cont ->
        try {
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (cont.isActive) {
                    val token = if (task.isSuccessful) task.result else null
                    cont.resume(token)
                }
            }
        } catch (_: Exception) {
            if (cont.isActive) cont.resume(null)
        }
    }

    // --- выход ---

    fun logout() {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(isLoggingOut = true) }

        viewModelScope.launch {
            repository.logout()
            clearSessionState()
        }
    }

    fun logoutAll() {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(isLoggingOut = true) }

        viewModelScope.launch {
            repository.logoutAll(keepCurrent = false)
            clearSessionState()
        }
    }

    private fun clearSessionState() {
        _uiState.update {
            it.copy(
                isLoggingOut = false,
                isAuthorized = false,
                loggedOut = true,
                sessions = emptyList(),
                devices = emptyList(),
                loginHistory = emptyList(),
                pushDevices = emptyList(),
                profile = null,
                summary = null,
                mfaStatus = null,
                mfaSetup = null,
                sessionIps = null
            )
        }
    }
}
