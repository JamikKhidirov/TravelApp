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

data class ResetPasswordRequest(
    @SerializedName("email") val email: String,
    @SerializedName("code") val code: String,
    @SerializedName("password") val password: String
)

data class ChangePasswordRequest(
    @SerializedName("old_password") val oldPassword: String,
    @SerializedName("new_password") val newPassword: String
)

data class ChangeEmailRequest(
    @SerializedName("new_email") val newEmail: String,
    @SerializedName("code") val code: String? = null
)

data class ChangePhoneRequest(
    @SerializedName("new_phone") val newPhone: String,
    @SerializedName("code") val code: String? = null
)

data class VerifyEmailRequest(
    @SerializedName("code") val code: String
)

data class RequestOtpRequest(
    @SerializedName("phone") val phone: String
)

data class VerifyOtpRequest(
    @SerializedName("phone") val phone: String,
    @SerializedName("code") val code: String
)

data class VerifyTwoFactorRequest(
    @SerializedName("two_factor_token") val twoFactorToken: String,
    @SerializedName("code") val code: String
)

/**
 * Ответ логина/регистрации:
 *   { access_token, refresh_token, user }
 *   { tokens: { access_token, refresh_token }, user }
 *   { two_factor_required: true, two_factor_token }
 */
data class AuthSessionDto(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("expires_in") val expiresIn: Long? = null,
    @SerializedName("two_factor_required") val twoFactorRequired: Boolean? = null,
    @SerializedName("two_factor_token") val twoFactorToken: String? = null
)

/** GET /auth/sessions. */
data class AuthSessionInfoDto(
    val id: String? = null,
    @SerializedName("device_id") val deviceId: String? = null,
    @SerializedName("device_info") val deviceInfo: String? = null,
    @SerializedName("ip_address") val ipAddress: String? = null,
    @SerializedName("user_agent") val userAgent: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("expires_at") val expiresAt: String? = null,
    @SerializedName("revoked") val revoked: Boolean? = null,
    @SerializedName("current") val current: Boolean? = null
)

/** POST /auth/2fa/enable. */
data class EnableTwoFactorResponse(
    val secret: String? = null,
    @SerializedName("otpauth_url") val otpauthUrl: String? = null
)
