package com.example.khlink.core.domain.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.CallIceConfig
import com.example.khlink.core.domain.model.CallRecord
import com.example.khlink.core.domain.model.CallSession
import com.example.khlink.core.domain.model.CallToken

interface CallRepository {
    suspend fun history(limit: Int = 50, offset: Int = 0): KhResult<List<CallRecord>>
    suspend fun active(): KhResult<List<CallRecord>>
    suspend fun call(callId: String): KhResult<CallRecord>

    /** Создаёт LiveKit-комнату и запись звонка (`POST /calls/livekit/start`). */
    suspend fun start(chatId: String, video: Boolean, group: Boolean = false): KhResult<CallSession>

    /** Токен для входа в LiveKit-комнату (`GET /calls/livekit/{id}/token`). */
    suspend fun token(callId: String): KhResult<CallToken>

    /** Завершает LiveKit-звонок (`POST /calls/livekit/{id}/end`). */
    suspend fun end(callId: String): KhResult<Unit>

    /** Серверный mute (`POST /calls/livekit/{id}/mute`). */
    suspend fun mute(callId: String, kind: String, muted: Boolean): KhResult<Unit>

    suspend fun record(callId: String, start: Boolean): KhResult<CallRecord>
    suspend fun iceServers(): KhResult<CallIceConfig>
}
