package com.example.khlink.core.domain.usecase

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.AuthSessionInfo
import com.example.khlink.core.domain.model.TwoFactorSetup
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): KhResult<User> =
        repository.login(email, password)
}

class VerifyTwoFactorUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(code: String, twoFactorToken: String? = null): KhResult<User> =
        repository.verifyTwoFactor(code, twoFactorToken)
}

class RegisterUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(
        email: String,
        password: String,
        username: String,
        phone: String?
    ): KhResult<User> = repository.register(email, password, username, phone)
}

class ForgotPasswordUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String): KhResult<Unit> =
        repository.forgotPassword(email)
}

class ResetPasswordUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String, code: String, password: String): KhResult<Unit> =
        repository.resetPassword(email, code, password)
}

class ChangePasswordUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(oldPassword: String, newPassword: String): KhResult<Unit> =
        repository.changePassword(oldPassword, newPassword)
}

class LogoutUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): KhResult<Unit> = repository.logout()
}

class LogoutAllUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): KhResult<Unit> = repository.logoutAll()
}

class GetMeUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): KhResult<User> = repository.me()
}

class GetSessionsUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): KhResult<List<AuthSessionInfo>> = repository.sessions()
}

class EnableTwoFactorUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): KhResult<TwoFactorSetup> = repository.enableTwoFactor()
}

class DisableTwoFactorUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): KhResult<Unit> = repository.disableTwoFactor()
}
