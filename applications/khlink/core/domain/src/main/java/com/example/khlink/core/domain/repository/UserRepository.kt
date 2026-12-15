package com.example.khlink.core.domain.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserSettings

interface UserRepository {
    suspend fun profile(): KhResult<User>

    suspend fun updateProfile(
        displayName: String?,
        username: String?,
        avatarUrl: String?,
        bio: String?
    ): KhResult<User>

    suspend fun searchUsers(query: String): KhResult<List<User>>

    suspend fun settings(): KhResult<UserSettings>

    suspend fun updateSettings(
        theme: String? = null,
        language: String? = null,
        notificationsEnabled: Boolean? = null,
        onlineVisible: Boolean? = null
    ): KhResult<UserSettings>

    suspend fun setStatus(status: String): KhResult<Unit>
}
