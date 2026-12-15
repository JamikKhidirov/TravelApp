package com.example.khlink.core.domain.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.User
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val isAuthorized: StateFlow<Boolean>
    val currentUserId: StateFlow<String?>
    val currentUserName: StateFlow<String?>
    val currentUserAvatar: StateFlow<String?>

    suspend fun login(email: String, password: String): KhResult<User>
    suspend fun register(
        email: String,
        password: String,
        username: String,
        phone: String?
    ): KhResult<User>

    suspend fun forgotPassword(email: String): KhResult<Unit>
    suspend fun logout(): KhResult<Unit>
    suspend fun me(): KhResult<User>
}
