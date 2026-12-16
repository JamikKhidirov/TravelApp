package com.example.khlink.core.data.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.CallApi
import com.example.khlink.core.data.remote.dto.LiveKitMuteRequest
import com.example.khlink.core.data.remote.dto.RecordCallRequest
import com.example.khlink.core.data.remote.dto.StartLiveKitCallRequest
import com.example.khlink.core.domain.model.CallIceConfig
import com.example.khlink.core.domain.model.CallRecord
import com.example.khlink.core.domain.model.CallSession
import com.example.khlink.core.domain.model.CallToken
import com.example.khlink.core.domain.repository.CallRepository
import com.example.khlink.core.network.ApiExecutor
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CallRepositoryImpl @Inject constructor(
    private val callApi: CallApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper
) : CallRepository {

    override suspend fun history(limit: Int, offset: Int): KhResult<List<CallRecord>> =
        executor.call(
            block = { callApi.history(limit = limit, offset = offset) },
            transform = { data -> mapper.calls(data) }
        )

    override suspend fun active(): KhResult<List<CallRecord>> =
        executor.call(
            block = { callApi.active() },
            transform = { data -> mapper.calls(data) }
        )

    override suspend fun call(callId: String): KhResult<CallRecord> =
        executor.call(
            block = { callApi.call(callId) },
            transform = { data -> mapper.call(data) }
        )

    override suspend fun start(
        chatId: String,
        video: Boolean,
        group: Boolean
    ): KhResult<CallSession> =
        executor.call(
            block = {
                callApi.startLiveKit(
                    StartLiveKitCallRequest(
                        chatId = chatId,
                        type = if (video) "video" else "audio",
                        group = group
                    )
                )
            },
            transform = { data -> mapper.callSession(data) }
        )

    override suspend fun token(callId: String): KhResult<CallToken> =
        executor.call(
            block = { callApi.liveKitToken(callId) },
            transform = { data ->
                val token = mapper.callToken(data)
                token?.let { resolved ->
                    if (resolved.roomName.isNotBlank()) resolved
                    else resolved.copy(roomName = "jeogram_$callId")
                }
            }
        )

    override suspend fun end(callId: String): KhResult<Unit> =
        executor.unitCall { callApi.endLiveKit(callId) }

    override suspend fun mute(callId: String, kind: String, muted: Boolean): KhResult<Unit> =
        executor.unitCall {
            callApi.muteLiveKit(
                callId,
                LiveKitMuteRequest(
                    kind = if (kind == "video") "video" else "audio",
                    muted = muted
                )
            )
        }

    override suspend fun record(callId: String, start: Boolean): KhResult<CallRecord> =
        executor.call(
            block = {
                callApi.record(
                    callId,
                    RecordCallRequest(action = if (start) "start" else "stop")
                )
            },
            transform = { data -> mapper.call(data) }
        )

    override suspend fun iceServers(): KhResult<CallIceConfig> =
        executor.call(
            block = { callApi.iceServers() },
            transform = { data -> mapper.iceConfig(data) }
        )
}
