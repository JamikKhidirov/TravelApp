package com.example.khlink.core.domain.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.CallIceConfig
import com.example.khlink.core.domain.model.CallRecord

interface CallRepository {
    suspend fun history(limit: Int = 50, offset: Int = 0): KhResult<List<CallRecord>>
    suspend fun active(): KhResult<List<CallRecord>>
    suspend fun call(callId: String): KhResult<CallRecord>
    suspend fun start(chatId: String, video: Boolean, group: Boolean = false): KhResult<CallRecord>
    suspend fun end(callId: String): KhResult<Unit>
    suspend fun join(callId: String): KhResult<Unit>
    suspend fun mute(callId: String, kind: String, muted: Boolean): KhResult<Unit>
    suspend fun record(callId: String, start: Boolean): KhResult<CallRecord>
    suspend fun iceServers(): KhResult<CallIceConfig>
}
