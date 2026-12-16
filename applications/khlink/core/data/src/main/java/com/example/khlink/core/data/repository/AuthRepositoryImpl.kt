package com.example.khlink.core.data.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.data.directory.UserDirectory
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.AuthApi
import com.example.khlink.core.data.remote.api.UserApi
import com.example.khlink.core.data.remote.dto.ChangeEmailRequest
import com.example.khlink.core.data.remote.dto.ChangePasswordRequest
import com.example.khlink.core.data.remote.dto.ForgotPasswordRequest
import com.example.khlink.core.data.remote.dto.LoginRequest
import com.example.khlink.core.data.remote.dto.RegisterRequest
import com.example.khlink.core.data.remote.dto.ResetPasswordRequest
import com.example.khlink.core.data.remote.dto.VerifyEmailRequest
import com.example.khlink.core.data.remote.dto.VerifyTwoFactorRequest
import com.example.khlink.core.domain.model.AuthSessionInfo
import com.example.khlink.core.domain.model.TwoFactorSetup
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.repository.AuthRepository
import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.network.SessionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val userApi: UserApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper,
    private val sessionStore: SessionStore,
    private val directory: UserDirectory
) : AuthRepository {

    override val isAuthorized = sessionStore.isAuthorized
    override val currentUserId = sessionStore.currentUserId
    override val currentUserName = sessionStore.currentUserName
    override val currentUserAvatar = sessionStore.currentUserAvatar

    private val _pendingTwoFactorToken = MutableStateFlow<String?>(null)
    override val pendingTwoFactorToken = _pendingTwoFactorToken.asStateFlow()

    override suspend fun login(email: String, password: String): KhResult<User> =
        authenticate {
            executor.call(
                block = { authApi.login(LoginRequest(email = email.trim(), password = password)) },
                transform = { data -> mapper.session(data) }
            )
        }

    override suspend fun verifyTwoFactor(code: String, twoFactorToken: String?): KhResult<User> {
        val token = twoFactorToken?.takeIf { it.isNotBlank() }
            ?: _pendingTwoFactorToken.value?.takeIf { it.isNotBlank() }
            ?: return KhResult.Failure("Сессия подтверждения истекла. Войдите снова.")
        return authenticate {
            executor.call(
                block = {
                    authApi.verifyTwoFactor(
                        VerifyTwoFactorRequest(twoFactorToken = token, code = code.trim())
                    )
                },
                transform = { data -> mapper.session(data) }
            )
        }
    }

    override suspend fun register(
        email: String,
        password: String,
        username: String,
        phone: String?
    ): KhResult<User> = authenticate {
        executor.call(
            block = {
                authApi.register(
                    RegisterRequest(
                        email = email.trim(),
                        password = password,
                        username = username.trim(),
                        phone = phone?.trim()?.takeIf { it.isNotBlank() }
                    )
                )
            },
            transform = { data -> mapper.session(data) }
        )
    }

    override suspend fun forgotPassword(email: String): KhResult<Unit> =
        executor.unitCall { authApi.forgotPassword(ForgotPasswordRequest(email.trim())) }

    override suspend fun resetPassword(
        email: String,
        code: String,
        password: String
    ): KhResult<Unit> =
        executor.unitCall {
            authApi.resetPassword(
                ResetPasswordRequest(email = email.trim(), code = code.trim(), password = password)
            )
        }

    override suspend fun changePassword(oldPassword: String, newPassword: String): KhResult<Unit> =
        executor.unitCall {
            authApi.changePassword(ChangePasswordRequest(oldPassword, newPassword))
        }

    override suspend fun changeEmail(newEmail: String, code: String?): KhResult<Unit> =
        executor.unitCall {
            authApi.changeEmail(ChangeEmailRequest(newEmail.trim(), code?.trim()?.takeIf { it.isNotBlank() }))
        }

    override suspend fun requestEmailChange(newEmail: String): KhResult<Unit> =
        executor.unitCall { authApi.requestEmailChange(ChangeEmailRequest(newEmail.trim())) }

    override suspend fun verifyEmail(code: String): KhResult<Unit> =
        executor.unitCall { authApi.verifyEmail(VerifyEmailRequest(code.trim())) }

    override suspend fun resendVerification(): KhResult<Unit> =
        executor.unitCall { authApi.resendVerification() }

    override suspend fun enableTwoFactor(): KhResult<TwoFactorSetup> =
        executor.call(
            block = { authApi.enableTwoFactor() },
            transform = { data -> mapper.twoFactorSetup(data) }
        )

    override suspend fun disableTwoFactor(): KhResult<Unit> =
        executor.unitCall { authApi.disableTwoFactor() }

    override suspend fun sessions(): KhResult<List<AuthSessionInfo>> =
        executor.call(
            block = { authApi.sessions() },
            transform = { data -> mapper.authSessions(data) }
        )

    override suspend fun logout(): KhResult<Unit> {
        // Локальную сессию очищаем в любом случае — выйти должно быть можно офлайн.
        runCatching { authApi.logout() }
        clearLocal()
        return KhResult.Success(Unit)
    }

    override suspend fun logoutAll(): KhResult<Unit> {
        val result = executor.unitCall { authApi.logoutAll() }
        clearLocal()
        return result
    }

    override suspend fun me(): KhResult<User> = loadMe()

    private fun clearLocal() {
        _pendingTwoFactorToken.value = null
        sessionStore.clear()
        directory.clear()
    }

    private suspend fun authenticate(
        block: suspend () -> KhResult<KhLinkMapper.SessionPayload>
    ): KhResult<User> = when (val result = block()) {
        is KhResult.Success -> {
            val payload = result.data
            if (payload.twoFactorRequired && payload.accessToken.isNullOrBlank()) {
                _pendingTwoFactorToken.value = payload.twoFactorToken
                KhResult.Failure(
                    message = "Введите код двухфакторной аутентификации",
                    code = "two_factor_required"
                )
            } else if (payload.accessToken.isNullOrBlank()) {
                KhResult.Failure("Сервер не вернул токен доступа")
            } else {
                _pendingTwoFactorToken.value = null
                sessionStore.saveTokens(payload.accessToken, payload.refreshToken)
                val user = payload.user
                if (user != null) {
                    sessionStore.saveUser(user.id, user.shownName, user.avatarUrl)
                    KhResult.Success(user)
                } else {
                    // Токен есть, профиль пришёл отдельно — добираем /user/me.
                    loadMe()
                }
            }
        }

        is KhResult.Failure -> result
    }

    private suspend fun loadMe(): KhResult<User> {
        val result = executor.call(
            block = { userApi.me() },
            transform = { data -> mapper.user(data) }
        )
        if (result is KhResult.Success) {
            sessionStore.saveUser(result.data.id, result.data.shownName, result.data.avatarUrl)
        }
        return result
    }
}
