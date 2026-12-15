package com.example.khlink.core.data.repository

import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.network.SessionStore
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.AuthApi
import com.example.khlink.core.data.remote.api.UserApi
import com.example.khlink.core.data.remote.dto.ForgotPasswordRequest
import com.example.khlink.core.data.remote.dto.LoginRequest
import com.example.khlink.core.data.remote.dto.RegisterRequest
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val userApi: UserApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper,
    private val sessionStore: SessionStore
) : AuthRepository {

    override val isAuthorized = sessionStore.isAuthorized
    override val currentUserId = sessionStore.currentUserId
    override val currentUserName = sessionStore.currentUserName
    override val currentUserAvatar = sessionStore.currentUserAvatar

    override suspend fun login(email: String, password: String): KhResult<User> =
        authenticate {
            executor.call(
                block = { authApi.login(LoginRequest(email = email.trim(), password = password)) },
                transform = { data -> mapper.session(data) }
            )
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

    override suspend fun logout(): KhResult<Unit> {
        // Локальную сессию очищаем в любом случае — выйти должно быть можно офлайн.
        runCatching { authApi.logout() }
        sessionStore.clear()
        return KhResult.Success(Unit)
    }

    override suspend fun me(): KhResult<User> = loadMe()

    private suspend fun authenticate(
        block: suspend () -> KhResult<KhLinkMapper.SessionPayload>
    ): KhResult<User> = when (val result = block()) {
        is KhResult.Success -> {
            val payload = result.data
            if (payload.accessToken.isNullOrBlank()) {
                KhResult.Failure("Сервер не вернул токен доступа")
            } else {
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
