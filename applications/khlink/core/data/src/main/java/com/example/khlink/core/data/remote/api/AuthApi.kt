package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import com.example.khlink.core.data.remote.dto.ForgotPasswordRequest
import com.example.khlink.core.data.remote.dto.LoginRequest
import com.example.khlink.core.data.remote.dto.RefreshRequest
import com.example.khlink.core.data.remote.dto.RegisterRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Авторизация: вход, регистрация, обновление токена, выход. */
interface AuthApi {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): JsonEnvelope

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): JsonEnvelope

    @POST("auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): JsonEnvelope

    @POST("auth/logout")
    suspend fun logout(): JsonEnvelope

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): JsonEnvelope

    @GET("auth/me")
    suspend fun me(): JsonEnvelope
}
