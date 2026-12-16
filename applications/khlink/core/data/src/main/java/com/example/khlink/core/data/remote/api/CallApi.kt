package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import com.example.khlink.core.data.remote.dto.MuteCallRequest
import com.example.khlink.core.data.remote.dto.RecordCallRequest
import com.example.khlink.core.data.remote.dto.SetRecordingRequest
import com.example.khlink.core.data.remote.dto.StartCallRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** Звонки: старт/завершение, история, активные, ICE, запись и mute. */
interface CallApi {

    @POST("calls")
    suspend fun start(@Body request: StartCallRequest): JsonEnvelope

    @POST("calls/{id}/end")
    suspend fun end(@Path("id") callId: String): JsonEnvelope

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

    @POST("calls/{id}/join")
    suspend fun join(@Path("id") callId: String): JsonEnvelope

    @POST("calls/{id}/mute")
    suspend fun mute(
        @Path("id") callId: String,
        @Body request: MuteCallRequest
    ): JsonEnvelope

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
