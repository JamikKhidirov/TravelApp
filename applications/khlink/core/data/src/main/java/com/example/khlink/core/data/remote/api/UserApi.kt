package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import com.example.khlink.core.data.remote.dto.BlockRequest
import com.example.khlink.core.data.remote.dto.StatusRequest
import com.example.khlink.core.data.remote.dto.UpdateProfileRequest
import com.example.khlink.core.data.remote.dto.UpdateSettingsRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Профиль, настройки, поиск людей, онлайн-статусы, устройства, блокировки. */
interface UserApi {

    @GET("user/me")
    suspend fun me(): JsonEnvelope

    @GET("user/profile")
    suspend fun profile(): JsonEnvelope

    @PUT("user/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): JsonEnvelope

    @POST("user/avatar")
    suspend fun updateAvatar(@Body request: UpdateProfileRequest): JsonEnvelope

    @GET("user/search")
    suspend fun search(@Query("q") query: String): JsonEnvelope

    @GET("user/settings")
    suspend fun settings(): JsonEnvelope

    @PUT("user/settings")
    suspend fun updateSettings(@Body request: UpdateSettingsRequest): JsonEnvelope

    @GET("user/presence")
    suspend fun presence(@Query("ids") ids: String): JsonEnvelope

    @GET("user/online")
    suspend fun online(): JsonEnvelope

    @POST("user/status")
    suspend fun setStatus(@Body request: StatusRequest): JsonEnvelope

    @GET("user/devices")
    suspend fun devices(): JsonEnvelope

    @DELETE("user/devices/{platform}")
    suspend fun removeDevice(@Path("platform") platform: String): JsonEnvelope

    @POST("user/block")
    suspend fun block(@Body request: BlockRequest): JsonEnvelope

    @DELETE("user/block/{user_id}")
    suspend fun unblock(@Path("user_id") userId: String): JsonEnvelope

    @GET("user/blocks")
    suspend fun blocks(): JsonEnvelope
}
