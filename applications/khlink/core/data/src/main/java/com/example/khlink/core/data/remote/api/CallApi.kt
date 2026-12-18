package com.example.khlink.core.data.remote.api

import com.example.khlink.core.data.remote.dto.LiveKitMuteRequest
import com.example.khlink.core.data.remote.dto.RecordCallRequest
import com.example.khlink.core.data.remote.dto.SetRecordingRequest
import com.example.khlink.core.data.remote.dto.StartLiveKitCallRequest
import com.example.khlink.core.network.JsonEnvelope
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Звонки LiveKit: старт/токен/завершение, история, активные, ICE, запись и mute. */
interface CallApi {

    @POST("calls/livekit/start")
    suspend fun startLiveKit(@Body request: StartLiveKitCallRequest): JsonEnvelope

    @GET("calls/livekit/{id}/token")
    suspend fun liveKitToken(@Path("id") callId: String): JsonEnvelope

    @POST("calls/livekit/{id}/end")
    suspend fun endLiveKit(@Path("id") callId: String): JsonEnvelope

    @POST("calls/livekit/{id}/mute")
    suspend fun muteLiveKit(
        @Path("id") callId: String,
        @Body request: LiveKitMuteRequest
    ): JsonEnvelope

    @GET("calls/{id}")
    suspend fun call(@Path("id") callId: String): JsonEnvelope

    @GET("calls/history")
    suspend fun history(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): JsonEnvelope

    @GET("calls/active")
    suspend fun active(): JsonEnvelope

    @GET("calls/ice-servers")
    suspend fun iceServers(): JsonEnvelope

    @POST("calls/{id}/record")
    suspend fun record(
        @Path("id") callId: String,
        @Body request: RecordCallRequest
    ): JsonEnvelope

    @POST("calls/{id}/recording")
    suspend fun setRecording(
        @Path("id") callId: String,
        @Body request: SetRecordingRequest
    ): JsonEnvelope
}
