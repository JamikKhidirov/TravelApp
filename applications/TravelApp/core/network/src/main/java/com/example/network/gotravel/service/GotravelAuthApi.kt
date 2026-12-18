package com.example.network.gotravel.service

import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.dto.AuthResultDto
import com.example.network.gotravel.dto.ChangePasswordRequest
import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.LoginMfaRequest
import com.example.network.gotravel.dto.LoginRequest
import com.example.network.gotravel.dto.MeDto
import com.example.network.gotravel.dto.MessageDto
import com.example.network.gotravel.dto.MfaCodeRequest
import com.example.network.gotravel.dto.MfaSetupDto
import com.example.network.gotravel.dto.MfaStatusDto
import com.example.network.gotravel.dto.RefreshRequest
import com.example.network.gotravel.dto.RegisterRequest
import com.example.network.gotravel.dto.TokenPairDto
import com.example.network.gotravel.dto.UpdateProfileRequest
import com.example.network.gotravel.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

/**
 * РЕГИСТРАЦИЯ И ПРОФИЛЬ.
 *
 * Всё, что связано с аккаунтом: вход, выход, токены, «кто я», правка профиля.
 * Отдельный интерфейс => отдельный экран и отдельный репозиторий,
 * не нужно тащить в авторизацию методы корзины или билетов.
 */
@GotravelApi
interface GotravelAuthApi {

    /** POST /api/v1/auth/register — создаёт пользователя и сразу выдаёт токены. */
    @POST("api/v1/auth/register")
    suspend fun register(@Body request: RegisterRequest): GotravelResponse<AuthResultDto>

    /** POST /api/v1/auth/login — обмен email/password на пару токенов либо mfa_required. */
    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): GotravelResponse<AuthResultDto>

    /** POST /api/v1/auth/login/mfa — второй шаг входа при включённой MFA. */
    @POST("api/v1/auth/login/mfa")
    suspend fun loginMfa(@Body request: LoginMfaRequest): GotravelResponse<AuthResultDto>

    /** POST /api/v1/auth/refresh — ротация refresh_token (старый становится невалидным). */
    @POST("api/v1/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): GotravelResponse<TokenPairDto>

    /** POST /api/v1/auth/logout — гасит текущую сессию. */
    @POST("api/v1/auth/logout")
    suspend fun logout(): GotravelResponse<MessageDto>

    /** POST /api/v1/auth/logout-all — гасит все сессии (кроме текущей при keep_current=true). */
    @POST("api/v1/auth/logout-all")
    suspend fun logoutAll(
        @Query("keep_current") keepCurrent: Boolean? = null
    ): GotravelResponse<MessageDto>

    /** POST /api/v1/auth/logout-others — гасит все сессии, кроме текущей. */
    @POST("api/v1/auth/logout-others")
    suspend fun logoutOthers(): GotravelResponse<MessageDto>

    /** GET /api/v1/auth/me — текущий пользователь по токену. */
    @GET("api/v1/auth/me")
    suspend fun me(): GotravelResponse<MeDto>

    /** GET /api/v1/auth/profile */
    @GET("api/v1/auth/profile")
    suspend fun getProfile(): GotravelResponse<UserDto>

    /** PUT /api/v1/auth/profile */
    @PUT("api/v1/auth/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): GotravelResponse<UserDto>

    /** POST /api/v1/auth/change-password */
    @POST("api/v1/auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): GotravelResponse<MessageDto>

    /** GET /api/v1/auth/mfa/status — включён ли TOTP у аккаунта. */
    @GET("api/v1/auth/mfa/status")
    suspend fun mfaStatus(): GotravelResponse<MfaStatusDto>

    /** POST /api/v1/auth/mfa/setup — генерирует секрет и otpauth_url для приложения. */
    @POST("api/v1/auth/mfa/setup")
    suspend fun mfaSetup(): GotravelResponse<MfaSetupDto>

    /** POST /api/v1/auth/mfa/enable — подтверждает 6-значный код и включает MFA. */
    @POST("api/v1/auth/mfa/enable")
    suspend fun mfaEnable(@Body request: MfaCodeRequest): GotravelResponse<MessageDto>

    /** POST /api/v1/auth/mfa/disable — отключает MFA по текущему коду. */
    @POST("api/v1/auth/mfa/disable")
    suspend fun mfaDisable(@Body request: MfaCodeRequest): GotravelResponse<MessageDto>
}
