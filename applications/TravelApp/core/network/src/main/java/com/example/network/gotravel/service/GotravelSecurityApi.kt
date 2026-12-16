package com.example.network.gotravel.service

import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.BlockDeviceRequest
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.DeviceTokenDto
import com.example.network.gotravel.dto.DevicesDto
import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.MessageDto
import com.example.network.gotravel.dto.RegisterDeviceTokenRequest
import com.example.network.gotravel.dto.SecuritySummaryDto
import com.example.network.gotravel.dto.SessionIpsDto
import com.example.network.gotravel.dto.SessionsDto
import com.example.network.gotravel.dto.TrustDeviceRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * БЕЗОПАСНОСТЬ АККАУНТА: сессии, устройства, история входов, сводка,
 * а также push-токены устройств.
 *
 * Отдельный интерфейс — отдельный экран «Безопасность»:
 * можно выкинуть сессию, доверять/блокировать устройство, посмотреть,
 * откуда заходили.
 */
@GotravelApi
interface GotravelSecurityApi {

    @GET("api/v1/auth/sessions")
    suspend fun getSessions(): GotravelResponse<SessionsDto>

    @DELETE("api/v1/auth/sessions/{id}")
    suspend fun revokeSession(@Path("id") id: String): GotravelResponse<MessageDto>

    @GET("api/v1/auth/sessions/{id}/ips")
    suspend fun getSessionIps(@Path("id") id: String): GotravelResponse<SessionIpsDto>

    @GET("api/v1/auth/devices")
    suspend fun getDevices(): GotravelResponse<DevicesDto>

    @GET("api/v1/auth/devices/{id}")
    suspend fun getDevice(@Path("id") id: String): GotravelResponse<DeviceDto>

    @DELETE("api/v1/auth/devices/{id}")
    suspend fun deleteDevice(@Path("id") id: String): GotravelResponse<MessageDto>

    @POST("api/v1/auth/devices/{id}/trust")
    suspend fun trustDevice(
        @Path("id") id: String,
        @Body request: TrustDeviceRequest
    ): GotravelResponse<MessageDto>

    @POST("api/v1/auth/devices/{id}/block")
    suspend fun blockDevice(
        @Path("id") id: String,
        @Body request: BlockDeviceRequest
    ): GotravelResponse<MessageDto>

    @GET("api/v1/auth/login-history")
    suspend fun getLoginHistory(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): GotravelResponse<List<AuthEventDto>>

    @GET("api/v1/auth/security/summary")
    suspend fun getSecuritySummary(): GotravelResponse<SecuritySummaryDto>

    // --- push-токены устройств (не путать с /auth/devices) ---

    @POST("api/v1/devices/register")
    suspend fun registerPushDevice(
        @Body request: RegisterDeviceTokenRequest
    ): GotravelResponse<DeviceTokenDto>

    @GET("api/v1/devices")
    suspend fun getPushDevices(): GotravelResponse<List<DeviceTokenDto>>

    @DELETE("api/v1/devices/{token}")
    suspend fun unregisterPushDevice(@Path("token") token: String): GotravelResponse<MessageDto>
}
