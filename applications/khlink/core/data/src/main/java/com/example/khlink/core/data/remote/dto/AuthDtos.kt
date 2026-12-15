package com.example.khlink.core.data.remote.dto

import com.google.gson.annotations.SerializedName

data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class RegisterRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("username") val username: String,
    @SerializedName("phone") val phone: String? = null
)

data class RefreshRequest(
    @SerializedName("refresh_token") val refreshToken: String
)

data class ForgotPasswordRequest(
    @SerializedName("email") val email: String
)

/**
 * Ответ логина/регистрации может прийти в разных формах:
 *   { access_token, refresh_token, user }
 *   { tokens: { access_token, refresh_token }, user }
 * Поэтому парсим его из JsonElement в AuthRepository, а не жёстким DTO.
 */
data class AuthSessionDto(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("expires_in") val expiresIn: Long? = null
)
