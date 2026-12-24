package com.example.khlink.core.domain.usecase

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.DeviceInfo
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserSettings
import com.example.khlink.core.domain.repository.UserRepository
import javax.inject.Inject

class GetProfileUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(): KhResult<User> = repository.profile()
}

class GetUserUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(userId: String): KhResult<User> = repository.user(userId)
}

class UpdateProfileUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(
        displayName: String?,
        username: String?,
        avatarUrl: String?
    ): KhResult<User> = repository.updateProfile(displayName, username, avatarUrl)
}

class UpdateAvatarUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(avatarUrl: String): KhResult<User> =
        repository.updateAvatar(avatarUrl)
}

class SearchUsersUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(query: String): KhResult<List<User>> =
        repository.searchUsers(query)
}

class GetSettingsUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(): KhResult<UserSettings> = repository.settings()
}

class UpdateSettingsUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(
        theme: String? = null,
        language: String? = null,
        notificationsEnabled: Boolean? = null,
        onlineVisible: Boolean? = null
    ): KhResult<UserSettings> = repository.updateSettings(
        theme = theme,
        language = language,
        notificationsEnabled = notificationsEnabled,
        onlineVisible = onlineVisible
    )
}

class SetStatusUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(status: String): KhResult<Unit> = repository.setStatus(status)
}

class GetPresenceUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(ids: List<String>): KhResult<Map<String, Boolean>> =
        repository.presence(ids)
}

class GetDevicesUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(): KhResult<List<DeviceInfo>> = repository.devices()
}

class RemoveDeviceUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(platform: String): KhResult<Unit> = repository.removeDevice(platform)
}

class BlockUserUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(userId: String): KhResult<Unit> = repository.blockUser(userId)
}

class UnblockUserUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(userId: String): KhResult<Unit> = repository.unblockUser(userId)
}

class GetBlockedUsersUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(): KhResult<List<User>> = repository.blockedUsers()
}
