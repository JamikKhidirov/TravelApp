package com.example.network.gotravel.service

import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.dto.AuthResultDto
import com.example.network.gotravel.dto.EventDto
import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.MessageDto
import com.example.network.gotravel.dto.OAuthAuthorizeRequest
import com.example.network.gotravel.dto.OAuthAuthorizeResponseDto
import com.example.network.gotravel.dto.OAuthJson
import com.example.network.gotravel.dto.OAuthRevokeRequest
import com.example.network.gotravel.dto.OAuthTokenRequest
import com.example.network.gotravel.dto.OAuthUserInfo
import com.example.network.gotravel.dto.PasskeyDto
import com.example.network.gotravel.dto.PasskeyLoginBeginDto
import com.example.network.gotravel.dto.PasskeyLoginBeginRequest
import com.example.network.gotravel.dto.PasskeyLoginFinishRequest
import com.example.network.gotravel.dto.PasskeyRegisterFinishRequest
import com.example.network.gotravel.dto.PasskeyRegistrationBeginDto
import com.example.network.gotravel.dto.SyncJobDto
import com.example.network.gotravel.dto.TokenPairDto
import com.google.gson.JsonObject
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * СОБЫТИЯ КАТАЛОГА: лента изменений (destination/tour/ticket ...).
 * Публичная ручка, поддерживает фильтры aggregate / aggregate_id / limit.
 */
@GotravelApi
interface GotravelEventsApi {

    @GET("api/v1/events")
    suspend fun getEvents(
        @Query("aggregate") aggregate: String? = null,
        @Query("aggregate_id") aggregateId: String? = null,
        @Query("limit") limit: Int = 50
    ): GotravelResponse<List<EventDto>>
}

/**
 * PASSKEYS (WebAuthn): управление ключами доступа и вход по ним.
 */
@GotravelApi
interface GotravelPasskeysApi {

    @GET("api/v1/auth/passkeys")
    suspend fun listPasskeys(): GotravelResponse<List<PasskeyDto>>

    @DELETE("api/v1/auth/passkeys/{id}")
    suspend fun deletePasskey(@Path("id") id: String): GotravelResponse<MessageDto>

    @POST("api/v1/auth/passkeys/register/begin")
    suspend fun registerBegin(): GotravelResponse<PasskeyRegistrationBeginDto>

    @POST("api/v1/auth/passkeys/register/finish")
    suspend fun registerFinish(
        @Body request: PasskeyRegisterFinishRequest
    ): GotravelResponse<JsonObject>

    @POST("api/v1/auth/passkeys/login/begin")
    suspend fun loginBegin(
        @Body request: PasskeyLoginBeginRequest
    ): GotravelResponse<PasskeyLoginBeginDto>

    @POST("api/v1/auth/passkeys/login/finish")
    suspend fun loginFinish(
        @Body request: PasskeyLoginFinishRequest
    ): GotravelResponse<AuthResultDto>
}

/**
 * OAUTH2 / OIDC.
 *
 * Часть ответов (token, userinfo, jwks, discovery) сервер отдаёт без
 * конверта Response — они приходят «как есть», поэтому возвращаем сырые модели.
 * authorize и revoke работают в обычном конверте.
 */
@GotravelApi
interface GotravelOAuthApi {

    @POST("api/v1/oauth/authorize")
    suspend fun authorize(
        @Body request: OAuthAuthorizeRequest
    ): GotravelResponse<OAuthAuthorizeResponseDto>

    @POST("api/v1/oauth/token")
    suspend fun token(@Body request: OAuthTokenRequest): TokenPairDto

    @GET("api/v1/oauth/userinfo")
    suspend fun userinfo(): OAuthUserInfo

    @POST("api/v1/oauth/userinfo")
    suspend fun userinfoPost(): OAuthUserInfo

    @POST("api/v1/oauth/revoke")
    suspend fun revoke(@Body request: OAuthRevokeRequest): GotravelResponse<JsonObject>

    @GET("api/v1/oauth/jwks")
    suspend fun jwks(): OAuthJson

    @GET("api/v1/.well-known/openid-configuration")
    suspend fun discovery(): OAuthJson
}

/**
 * СИНХРОНИЗАЦИЯ КАТАЛОГА (верхнеуровневые ручки Swagger: /sync, /sync/jobs).
 * Доступны только роли admin.
 */
@GotravelApi
interface GotravelSyncApi {

    /** POST /api/v1/sync — запустить полную синхронизацию, вернёт отчёт по источникам. */
    @POST("api/v1/sync")
    suspend fun triggerSync(): GotravelResponse<JsonObject>

    /** GET /api/v1/sync/jobs — журнал запусков синхронизации. */
    @GET("api/v1/sync/jobs")
    suspend fun getSyncJobs(): GotravelResponse<List<SyncJobDto>>
}
