package com.example.khlink.core.domain.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.DeviceInfo
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserSettings

interface UserRepository {
    suspend fun profile(): KhResult<User>

    /** Профиль пользователя по id: свой — из /user/profile, чужой — из контактов/поиска/кэша. */
    suspend fun user(userId: String): KhResult<User>

    suspend fun updateProfile(
        displayName: String?,
        username: String?,
        avatarUrl: String?
    ): KhResult<User>

    suspend fun updateAvatar(avatarUrl: String): KhResult<User>

    suspend fun searchUsers(query: String): KhResult<List<User>>

    suspend fun settings(): KhResult<UserSettings>

    suspend fun updateSettings(
        theme: String? = null,
        language: String? = null,
        notificationsEnabled: Boolean? = null,
        onlineVisible: Boolean? = null
    ): KhResult<UserSettings>

    suspend fun setStatus(status: String): KhResult<Unit>

    suspend fun presence(ids: List<String>): KhResult<Map<String, Boolean>>

    suspend fun devices(): KhResult<List<DeviceInfo>>

    suspend fun removeDevice(platform: String): KhResult<Unit>

    suspend fun blockUser(userId: String): KhResult<Unit>

    suspend fun unblockUser(userId: String): KhResult<Unit>

    suspend fun blockedUsers(): KhResult<List<User>>
}
