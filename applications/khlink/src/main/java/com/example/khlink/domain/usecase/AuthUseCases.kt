package com.example.khlink.domain.usecase

import com.example.khlink.core.network.KhResult
import com.example.khlink.domain.model.User
import com.example.khlink.domain.repository.AuthRepository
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
