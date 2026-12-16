package com.example.khlink.core.domain.usecase

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.CallIceConfig
import com.example.khlink.core.domain.model.CallRecord
import com.example.khlink.core.domain.repository.CallRepository
import javax.inject.Inject

class GetCallHistoryUseCase @Inject constructor(
    private val repository: CallRepository
) {
    suspend operator fun invoke(limit: Int = 50, offset: Int = 0): KhResult<List<CallRecord>> =
        repository.history(limit, offset)
}

class GetActiveCallsUseCase @Inject constructor(
    private val repository: CallRepository
) {
    suspend operator fun invoke(): KhResult<List<CallRecord>> = repository.active()
}

class StartCallUseCase @Inject constructor(
    private val repository: CallRepository
) {
    suspend operator fun invoke(
        chatId: String,
        video: Boolean,
        group: Boolean = false
    ): KhResult<CallRecord> = repository.start(chatId, video, group)
}

class EndCallUseCase @Inject constructor(
    private val repository: CallRepository
) {
    suspend operator fun invoke(callId: String): KhResult<Unit> = repository.end(callId)
}

class GetCallIceServersUseCase @Inject constructor(
    private val repository: CallRepository
) {
    suspend operator fun invoke(): KhResult<CallIceConfig> = repository.iceServers()
}
