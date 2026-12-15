package com.example.khlink.core.domain.usecase

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserSettings
import com.example.khlink.core.domain.repository.UserRepository
import javax.inject.Inject

class GetProfileUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(): KhResult<User> = repository.profile()
}

class UpdateProfileUseCase @Inject constructor(
    private val repository: UserRepository
) {
    suspend operator fun invoke(
        displayName: String?,
        username: String?,
        avatarUrl: String?,
        bio: String?
    ): KhResult<User> = repository.updateProfile(displayName, username, avatarUrl, bio)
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
