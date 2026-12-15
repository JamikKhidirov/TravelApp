package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import retrofit2.http.GET
import retrofit2.http.Query

/** История и активные звонки. Медиа-часть (WebRTC/LiveKit) — следующий этап. */
interface CallApi {

    @GET("calls/history")
    suspend fun history(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): JsonEnvelope

    @GET("calls/active")
    suspend fun active(): JsonEnvelope
}
