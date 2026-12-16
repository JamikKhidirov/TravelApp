package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import com.example.khlink.core.data.remote.dto.ChangeEmailRequest
import com.example.khlink.core.data.remote.dto.ChangePasswordRequest
import com.example.khlink.core.data.remote.dto.ChangePhoneRequest
import com.example.khlink.core.data.remote.dto.ForgotPasswordRequest
import com.example.khlink.core.data.remote.dto.LoginRequest
import com.example.khlink.core.data.remote.dto.RefreshRequest
import com.example.khlink.core.data.remote.dto.RegisterRequest
import com.example.khlink.core.data.remote.dto.RequestOtpRequest
import com.example.khlink.core.data.remote.dto.ResetPasswordRequest
import com.example.khlink.core.data.remote.dto.VerifyEmailRequest
import com.example.khlink.core.data.remote.dto.VerifyOtpRequest
import com.example.khlink.core.data.remote.dto.VerifyTwoFactorRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Авторизация, сессии и безопасность аккаунта. */
interface AuthApi {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): JsonEnvelope

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): JsonEnvelope

    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): JsonEnvelope

    @POST("auth/logout")
    suspend fun logout(): JsonEnvelope

    @POST("auth/logout-all")
    suspend fun logoutAll(): JsonEnvelope

    @GET("auth/sessions")
    suspend fun sessions(): JsonEnvelope

    @GET("auth/me")
    suspend fun me(): JsonEnvelope

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): JsonEnvelope

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequest): JsonEnvelope

    @POST("auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): JsonEnvelope

    @POST("auth/change-email/request")
    suspend fun requestEmailChange(@Body request: ChangeEmailRequest): JsonEnvelope

    @POST("auth/change-email")
    suspend fun changeEmail(@Body request: ChangeEmailRequest): JsonEnvelope

    @POST("auth/change-phone/request")
    suspend fun requestPhoneChange(@Body request: ChangePhoneRequest): JsonEnvelope

    @POST("auth/change-phone")
    suspend fun changePhone(@Body request: ChangePhoneRequest): JsonEnvelope

    @POST("auth/verify-email")
    suspend fun verifyEmail(@Body request: VerifyEmailRequest): JsonEnvelope

    @POST("auth/resend-verification")
    suspend fun resendVerification(): JsonEnvelope

    @POST("auth/request-otp")
    suspend fun requestOtp(@Body request: RequestOtpRequest): JsonEnvelope

    @POST("auth/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): JsonEnvelope

    @POST("auth/2fa/enable")
    suspend fun enableTwoFactor(): JsonEnvelope

    @POST("auth/2fa/disable")
    suspend fun disableTwoFactor(): JsonEnvelope

    @POST("auth/2fa/verify")
    suspend fun verifyTwoFactor(@Body request: VerifyTwoFactorRequest): JsonEnvelope
}
