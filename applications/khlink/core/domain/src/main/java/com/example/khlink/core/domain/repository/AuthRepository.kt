package com.example.khlink.core.domain.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.AuthSessionInfo
import com.example.khlink.core.domain.model.TwoFactorSetup
import com.example.khlink.core.domain.model.User
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val isAuthorized: StateFlow<Boolean>
    val currentUserId: StateFlow<String?>
    val currentUserName: StateFlow<String?>
    val currentUserAvatar: StateFlow<String?>
    /** Токен промежуточного шага логина, если у пользователя включена 2FA. */
    val pendingTwoFactorToken: StateFlow<String?>

    suspend fun login(email: String, password: String): KhResult<User>
    suspend fun verifyTwoFactor(code: String, twoFactorToken: String? = null): KhResult<User>
    suspend fun register(
        email: String,
        password: String,
        username: String,
        phone: String?
    ): KhResult<User>

    suspend fun forgotPassword(email: String): KhResult<Unit>
    suspend fun resetPassword(email: String, code: String, password: String): KhResult<Unit>
    suspend fun changePassword(oldPassword: String, newPassword: String): KhResult<Unit>
    suspend fun changeEmail(newEmail: String, code: String? = null): KhResult<Unit>
    suspend fun requestEmailChange(newEmail: String): KhResult<Unit>
    suspend fun verifyEmail(code: String): KhResult<Unit>
    suspend fun resendVerification(): KhResult<Unit>
    suspend fun enableTwoFactor(): KhResult<TwoFactorSetup>
    suspend fun disableTwoFactor(): KhResult<Unit>
    suspend fun sessions(): KhResult<List<AuthSessionInfo>>
    suspend fun logout(): KhResult<Unit>
    suspend fun logoutAll(): KhResult<Unit>
    suspend fun me(): KhResult<User>
}
