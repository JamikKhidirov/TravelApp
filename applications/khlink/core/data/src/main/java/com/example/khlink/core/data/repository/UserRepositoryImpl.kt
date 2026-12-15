package com.example.khlink.core.data.repository

import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.network.SessionStore
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.UserApi
import com.example.khlink.core.data.remote.dto.StatusRequest
import com.example.khlink.core.data.remote.dto.UpdateProfileRequest
import com.example.khlink.core.data.remote.dto.UpdateSettingsRequest
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserSettings
import com.example.khlink.core.domain.repository.UserRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val userApi: UserApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper,
    private val sessionStore: SessionStore
) : UserRepository {

    override suspend fun profile(): KhResult<User> {
        val result = executor.call(
            block = { userApi.profile() },
            transform = { data -> mapper.user(data) }
        )
        if (result is KhResult.Success) {
            sessionStore.saveUser(result.data.id, result.data.shownName, result.data.avatarUrl)
        }
        return result
    }

    override suspend fun updateProfile(
        displayName: String?,
        username: String?,
        avatarUrl: String?,
        bio: String?
    ): KhResult<User> {
        val result = executor.call(
            block = {
                userApi.updateProfile(
                    UpdateProfileRequest(
                        displayName = displayName?.trim()?.takeIf { it.isNotBlank() },
                        username = username?.trim()?.takeIf { it.isNotBlank() },
                        avatarUrl = avatarUrl?.trim()?.takeIf { it.isNotBlank() },
                        bio = bio?.trim()?.takeIf { it.isNotBlank() }
                    )
                )
            },
            transform = { data -> mapper.user(data) }
        )
        if (result is KhResult.Success) {
            sessionStore.saveUser(result.data.id, result.data.shownName, result.data.avatarUrl)
        }
        return result
    }

    override suspend fun searchUsers(query: String): KhResult<List<User>> =
        executor.call(
            block = { userApi.search(query.trim()) },
            transform = { data -> mapper.users(data) }
        )

    override suspend fun settings(): KhResult<UserSettings> =
        executor.call(
            block = { userApi.settings() },
            transform = { data -> mapper.settings(data) }
        )

    override suspend fun updateSettings(
        theme: String?,
        language: String?,
        notificationsEnabled: Boolean?,
        onlineVisible: Boolean?
    ): KhResult<UserSettings> =
        executor.call(
            block = {
                userApi.updateSettings(
                    UpdateSettingsRequest(
                        theme = theme,
                        language = language,
                        notificationsEnabled = notificationsEnabled,
                        onlineVisible = onlineVisible
                    )
                )
            },
            transform = { data -> mapper.settings(data) }
        )

    override suspend fun setStatus(status: String): KhResult<Unit> =
        executor.unitCall { userApi.setStatus(StatusRequest(status)) }
}
