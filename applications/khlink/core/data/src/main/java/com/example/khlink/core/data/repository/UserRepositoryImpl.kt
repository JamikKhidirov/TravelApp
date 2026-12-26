package com.example.khlink.core.data.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.data.directory.UserDirectory
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.ContactApi
import com.example.khlink.core.data.remote.api.UserApi
import com.example.khlink.core.data.remote.dto.BlockRequest
import com.example.khlink.core.data.remote.dto.StatusRequest
import com.example.khlink.core.data.remote.dto.UpdateProfileRequest
import com.example.khlink.core.data.remote.dto.UpdateSettingsRequest
import com.example.khlink.core.domain.model.DeviceInfo
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserSettings
import com.example.khlink.core.domain.repository.UserRepository
import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.network.SessionStore
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val userApi: UserApi,
    private val contactApi: ContactApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper,
    private val sessionStore: SessionStore,
    private val directory: UserDirectory
) : UserRepository {

    override suspend fun profile(): KhResult<User> = saveProfileResult(
        executor.call(
            block = { userApi.profile() },
            transform = { data -> mapper.user(data) }
        )
    )

    /**
     * Отдельного `GET /users/{id}` нет: пробуем контакт, поиск по известному username,
     * список контактов, затем отдаём кэш из [UserDirectory] (хотя бы id).
     */
    override suspend fun user(userId: String): KhResult<User> {
        val id = userId.trim()
        if (id.isBlank()) return KhResult.Failure("Не удалось определить пользователя")
        if (id == sessionStore.currentUserId.value) return profile()

        val cached = directory.get(id)
        val contactResult = executor.call(
            block = { contactApi.contact(id) },
            transform = { data -> mapper.contact(data)?.user }
        )
        if (contactResult is KhResult.Success) {
            return KhResult.Success(contactResult.data)
        }

        var resolved: User? = null
        val username = sequenceOf(cached?.username, cached?.displayName)
            .mapNotNull { it?.trim()?.takeIf { value -> value.isNotBlank() } }
            .firstOrNull { value -> !value.contains(' ') }
        if (username != null) {
            val searchResult = executor.call(
                block = { userApi.search(username) },
                transform = { data ->
                    mapper.users(data).firstOrNull { it.id == id }
                }
            )
            if (searchResult is KhResult.Success) resolved = searchResult.data
        }

        if (resolved == null) {
            val contactsResult = executor.call(
                block = { contactApi.contacts() },
                transform = { data ->
                    mapper.contacts(data).map { it.user }.firstOrNull { it.id == id }
                }
            )
            if (contactsResult is KhResult.Success) resolved = contactsResult.data
        }

        val user = resolved ?: cached ?: User(id = id)
        val withPresence = withPresence(listOf(user)).firstOrNull() ?: user
        directory.put(withPresence)
        return KhResult.Success(withPresence)
    }

    override suspend fun updateProfile(
        displayName: String?,
        username: String?,
        avatarUrl: String?
    ): KhResult<User> = saveProfileResult(
        executor.call(
            block = {
                userApi.updateProfile(
                    UpdateProfileRequest(
                        displayName = displayName?.trim()?.takeIf { it.isNotBlank() },
                        username = username?.trim()?.takeIf { it.isNotBlank() },
                        avatarUrl = avatarUrl?.trim()?.takeIf { it.isNotBlank() }
                    )
                )
            },
            transform = { data -> mapper.user(data) }
        )
    )

    override suspend fun updateAvatar(avatarUrl: String): KhResult<User> = saveProfileResult(
        executor.call(
            block = { userApi.updateAvatar(UpdateProfileRequest(avatarUrl = avatarUrl.trim())) },
            transform = { data -> mapper.user(data) }
        )
    )

    private fun saveProfileResult(result: KhResult<User>): KhResult<User> {
        if (result is KhResult.Success) {
            sessionStore.saveUser(result.data.id, result.data.shownName, result.data.avatarUrl)
        }
        return result
    }

    override suspend fun searchUsers(query: String): KhResult<List<User>> {
        val result = executor.call(
            block = { userApi.search(query.trim()) },
            transform = { data -> mapper.users(data) }
        )
        return when (result) {
            is KhResult.Success -> KhResult.Success(withPresence(result.data))
            is KhResult.Failure -> result
        }
    }

    private suspend fun withPresence(users: List<User>): List<User> {
        val ids = users.map { it.id }.filter { it.isNotBlank() }.distinct()
        if (ids.isEmpty()) return users
        val online = try {
            val envelope = userApi.presence(ids.joinToString(","))
            if (envelope.success) mapper.presence(envelope.data) else emptyMap()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            emptyMap()
        }
        online.forEach { (id, isOnline) -> directory.setOnline(id, isOnline) }
        return users.map { user ->
            user.copy(isOnline = online[user.id] == true)
        }
    }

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

    override suspend fun presence(ids: List<String>): KhResult<Map<String, Boolean>> =
        executor.call(
            block = { userApi.presence(ids.filter { it.isNotBlank() }.joinToString(",")) },
            transform = { data ->
                mapper.presence(data).also { map ->
                    map.forEach { (id, isOnline) -> directory.setOnline(id, isOnline) }
                }
            }
        )

    override suspend fun devices(): KhResult<List<DeviceInfo>> =
        executor.call(
            block = { userApi.devices() },
            transform = { data -> mapper.devices(data) }
        )

    override suspend fun removeDevice(platform: String): KhResult<Unit> =
        executor.unitCall { userApi.removeDevice(platform) }

    override suspend fun blockUser(userId: String): KhResult<Unit> {
        if (userId == sessionStore.currentUserId.value) {
            return KhResult.Failure("Нельзя заблокировать самого себя")
        }
        return executor.unitCall { userApi.block(BlockRequest(userId)) }
    }

    override suspend fun unblockUser(userId: String): KhResult<Unit> =
        executor.unitCall { userApi.unblock(userId) }

    override suspend fun blockedUsers(): KhResult<List<User>> =
        executor.call(
            block = { userApi.blocks() },
            transform = { data -> mapper.users(data) }
        )
}
