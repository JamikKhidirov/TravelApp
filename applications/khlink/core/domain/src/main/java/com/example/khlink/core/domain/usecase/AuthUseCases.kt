package com.example.khlink.core.domain.usecase

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): KhResult<User> =
        repository.login(email, password)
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

class LogoutUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): KhResult<Unit> = repository.logout()
}

class GetMeUseCase @Inject constructor(
    private val repository: AuthRepository
) {
    suspend operator fun invoke(): KhResult<User> = repository.me()
}
