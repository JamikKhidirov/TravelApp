package com.example.gotravel.developer

import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.OAuthAuthorizeRequest
import com.example.network.gotravel.dto.OAuthRevokeRequest
import com.example.network.gotravel.dto.OAuthTokenRequest
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject

data class DeveloperUiState(
    val isAuthorized: Boolean = false,

    val clientId: String = "gotravel-mobile",
    val redirectUri: String = "gotravel://oauth/callback",
    val scope: String = "openid profile email",
    val state: String = "",
    val email: String = "",
    val password: String = "",
    val codeVerifier: String = "",
    val codeChallenge: String = "",
    val authCode: String = "",
    val accessToken: String = "",
    val refreshToken: String = "",
    val revokeToken: String = "",
    val revokeHint: String = "access_token",

    val isBusy: Boolean = false,
    val busyAction: String? = null,
    val outputTitle: String? = null,
    val output: String? = null,
    val error: String? = null,
    val successNote: String? = null
) {
    val pkceReady: Boolean get() = codeChallenge.isNotBlank()
}

/**
 * OAuth2 / OIDC-песочница: реальные вызовы authorize (POST),
 * token (PKCE S256, raw), userinfo (GET/POST), revoke, jwks,
 * .well-known/openid-configuration.
 */
@HiltViewModel
class DeveloperViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DeveloperUiState(
            isAuthorized = repository.isAuthorized,
            state = randomToken(8)
        ).withFreshPkce()
    )
    val uiState = _uiState.asStateFlow()

    private val secureRandom = SecureRandom()

    init {
        // Discovery — публичная ручка: показываем при открытии, чтобы экран не был пустым.
        loadDiscovery()
    }

    fun syncAuth() = _uiState.update { it.copy(isAuthorized = repository.isAuthorized) }

    fun onClientIdChange(value: String) = _uiState.update { it.copy(clientId = value.trim()) }
    fun onRedirectUriChange(value: String) = _uiState.update { it.copy(redirectUri = value.trim()) }
    fun onScopeChange(value: String) = _uiState.update { it.copy(scope = value.trim()) }
    fun onStateChange(value: String) = _uiState.update { it.copy(state = value.trim()) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value.trim()) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value) }
    fun onCodeVerifierChange(value: String) = _uiState.update {
        it.copy(codeVerifier = value.trim(), codeChallenge = s256Challenge(value.trim()))
    }
    fun onAuthCodeChange(value: String) = _uiState.update { it.copy(authCode = value.trim()) }
    fun onRevokeTokenChange(value: String) = _uiState.update { it.copy(revokeToken = value.trim()) }
    fun onRevokeHintChange(value: String) = _uiState.update { it.copy(revokeHint = value) }

    fun regeneratePkce() = _uiState.update { it.withFreshPkce() }

    fun loadDiscovery() {
        runRaw("OIDC discovery") {
            when (val result = repository.oauthDiscovery()) {
                is GotravelResult.Success -> showOutput(
                    "GET /.well-known/openid-configuration",
                    com.example.gotravel.common.prettyJson(result.data)
                )

                is GotravelResult.Failure -> showError(result.message)
            }
        }
    }

    fun loadJwks() {
        runRaw("JWKS") {
            when (val result = repository.oauthJwks()) {
                is GotravelResult.Success -> showOutput(
                    "GET /api/v1/oauth/jwks",
                    com.example.gotravel.common.prettyJson(result.data)
                )

                is GotravelResult.Failure -> showError(result.message)
            }
        }
    }

    fun authorize() {
        val state = _uiState.value
        if (state.isBusy) return
        if (state.clientId.isBlank() || state.redirectUri.isBlank() || state.codeChallenge.isBlank()) {
            showError("Заполните client_id, redirect_uri и сгенерируйте PKCE")
            return
        }
        if (!state.isAuthorized && (state.email.isBlank() || state.password.isBlank())) {
            showError("POST /oauth/authorize требует Bearer-токен: войдите в аккаунт или укажите email/password")
            return
        }
        busy("authorize")
        viewModelScope.launch {
            val result = repository.oauthAuthorize(
                OAuthAuthorizeRequest(
                    clientId = state.clientId,
                    redirectUri = state.redirectUri,
                    scope = state.scope.takeIf { it.isNotBlank() },
                    state = state.state.takeIf { it.isNotBlank() },
                    codeChallenge = state.codeChallenge,
                    codeChallengeMethod = "S256",
                    email = state.email.takeIf { it.isNotBlank() },
                    password = state.password.takeIf { it.isNotBlank() }
                )
            )
            when (result) {
                is GotravelResult.Success -> {
                    val data = result.data
                    val code = data.code.orEmpty()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyAction = null,
                            authCode = code.ifBlank { it.authCode },
                            outputTitle = "POST /api/v1/oauth/authorize",
                            output = com.example.gotravel.common.prettyJson(
                                mapOf(
                                    "code" to data.code,
                                    "state" to data.state,
                                    "redirect_uri" to data.redirectUri,
                                    "expires_in" to data.expiresIn,
                                    "token_endpoint" to data.tokenEndpoint
                                )
                            ),
                            error = null,
                            successNote = if (code.isNotBlank()) {
                                "Код авторизации получен (живёт ${data.expiresIn ?: 300} сек). Теперь обменяйте его на токен."
                            } else {
                                "Ответ получен"
                            }
                        )
                    }
                }

                is GotravelResult.Failure -> showError(result.message)
            }
        }
    }

    fun exchangeCode() {
        val state = _uiState.value
        if (state.isBusy) return
        if (state.authCode.isBlank()) {
            showError("Сначала получите code через authorize")
            return
        }
        if (state.codeVerifier.isBlank()) {
            showError("Пустой code_verifier — сгенерируйте PKCE")
            return
        }
        busy("token")
        viewModelScope.launch {
            val result = repository.oauthToken(
                OAuthTokenRequest(
                    grantType = "authorization_code",
                    code = state.authCode,
                    redirectUri = state.redirectUri,
                    clientId = state.clientId,
                    codeVerifier = state.codeVerifier
                )
            )
            when (result) {
                is GotravelResult.Success -> {
                    val pair = result.data
                    val access = pair.accessToken ?: pair.token.orEmpty()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyAction = null,
                            accessToken = access,
                            refreshToken = pair.refreshToken.orEmpty(),
                            revokeToken = access,
                            revokeHint = "access_token",
                            outputTitle = "POST /api/v1/oauth/token (raw TokenPair)",
                            output = com.example.gotravel.common.prettyJson(
                                mapOf(
                                    "access_token" to access,
                                    "refresh_token" to pair.refreshToken,
                                    "id_token" to pair.idToken,
                                    "token_type" to pair.tokenType,
                                    "expires_in" to pair.expiresIn,
                                    "scope" to pair.scope
                                )
                            ),
                            error = null,
                            successNote = "Токен получен. Доступны userinfo и revoke."
                        )
                    }
                }

                is GotravelResult.Failure -> showError(result.message)
            }
        }
    }

    fun refreshOauthToken() {
        val state = _uiState.value
        if (state.isBusy) return
        if (state.refreshToken.isBlank()) {
            showError("Нет refresh_token — сначала получите токен по коду")
            return
        }
        busy("refresh")
        viewModelScope.launch {
            val result = repository.oauthToken(
                OAuthTokenRequest(
                    grantType = "refresh_token",
                    clientId = state.clientId,
                    refreshToken = state.refreshToken
                )
            )
            when (result) {
                is GotravelResult.Success -> {
                    val pair = result.data
                    val access = pair.accessToken ?: pair.token.orEmpty()
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyAction = null,
                            accessToken = access.ifBlank { it.accessToken },
                            refreshToken = pair.refreshToken?.takeIf { value -> value.isNotBlank() }
                                ?: it.refreshToken,
                            outputTitle = "POST /api/v1/oauth/token (grant_type=refresh_token)",
                            output = com.example.gotravel.common.prettyJson(
                                mapOf(
                                    "access_token" to access,
                                    "refresh_token" to pair.refreshToken,
                                    "token_type" to pair.tokenType,
                                    "expires_in" to pair.expiresIn,
                                    "scope" to pair.scope
                                )
                            ),
                            error = null,
                            successNote = "Токены обновлены"
                        )
                    }
                }

                is GotravelResult.Failure -> showError(result.message)
            }
        }
    }

    fun userinfo(post: Boolean) {
        if (_uiState.value.isBusy) return
        busy(if (post) "userinfo-post" else "userinfo-get")
        viewModelScope.launch {
            when (val result = repository.oauthUserinfo(post = post)) {
                is GotravelResult.Success -> showOutput(
                    "${if (post) "POST" else "GET"} /api/v1/oauth/userinfo",
                    com.example.gotravel.common.prettyJson(result.data)
                )

                is GotravelResult.Failure -> showError(result.message)
            }
        }
    }

    fun revoke() {
        val state = _uiState.value
        if (state.isBusy) return
        val token = state.revokeToken.ifBlank { state.accessToken }
        if (token.isBlank()) {
            showError("Нечего отзывать: получите токен или вставьте токен в поле")
            return
        }
        busy("revoke")
        viewModelScope.launch {
            when (
                val result = repository.oauthRevoke(
                    OAuthRevokeRequest(
                        token = token,
                        tokenTypeHint = state.revokeHint.takeIf { it.isNotBlank() }
                    )
                )
            ) {
                is GotravelResult.Success -> {
                    val clearedAccess = state.revokeToken == state.accessToken
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            busyAction = null,
                            accessToken = if (clearedAccess) "" else it.accessToken,
                            revokeToken = if (clearedAccess) "" else it.revokeToken,
                            outputTitle = "POST /api/v1/oauth/revoke",
                            output = com.example.gotravel.common.prettyJson(result.data),
                            error = null,
                            successNote = "Ответ revoke получен"
                        )
                    }
                }

                is GotravelResult.Failure -> showError(result.message)
            }
        }
    }

    private fun runRaw(action: String, block: suspend () -> Unit) {
        if (_uiState.value.isBusy) return
        busy(action)
        viewModelScope.launch {
            try {
                block()
            } finally {
                _uiState.update { it.copy(isBusy = false, busyAction = null) }
            }
        }
    }

    private fun busy(action: String) = _uiState.update {
        it.copy(isBusy = true, busyAction = action, error = null, successNote = null)
    }

    private fun showOutput(title: String, output: String) = _uiState.update {
        it.copy(
            isBusy = false,
            busyAction = null,
            outputTitle = title,
            output = output,
            error = null,
            successNote = null
        )
    }

    private fun showError(message: String) = _uiState.update {
        it.copy(isBusy = false, busyAction = null, error = message, successNote = null)
    }

    private fun DeveloperUiState.withFreshPkce(): DeveloperUiState {
        val verifier = randomToken(48)
        return copy(codeVerifier = verifier, codeChallenge = s256Challenge(verifier))
    }

    private fun randomToken(byteCount: Int): String {
        val bytes = ByteArray(byteCount)
        secureRandom.nextBytes(bytes)
        return Base64.encodeToString(
            bytes,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
    }

    private fun s256Challenge(verifier: String): String {
        if (verifier.isBlank()) return ""
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(verifier.toByteArray(Charsets.US_ASCII))
            Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        }.getOrDefault("")
    }
}
