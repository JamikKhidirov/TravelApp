package com.example.network.gotravel.service

import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.DevicesDto
import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.MessageDto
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
 * БЕЗОПАСНОСТЬ АККАУНТА: сессии, устройства, история входов, сводка.
 *
 * Отдельный интерфейс — отдельный экран «Безопасность»:
 * можно выкинуть сессию, доверять устройству, посмотреть, откуда заходили.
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

    @DELETE("api/v1/auth/devices/{id}")
    suspend fun deleteDevice(@Path("id") id: String): GotravelResponse<MessageDto>

    @POST("api/v1/auth/devices/{id}/trust")
    suspend fun trustDevice(
        @Path("id") id: String,
        @Body request: TrustDeviceRequest
    ): GotravelResponse<MessageDto>

    @GET("api/v1/auth/login-history")
    suspend fun getLoginHistory(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<AuthEventDto>>

    @GET("api/v1/auth/security/summary")
    suspend fun getSecuritySummary(): GotravelResponse<SecuritySummaryDto>
}
