package com.example.khlink.core.domain.realtime

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Доменный порт realtime-канала khLink.
 *
 * Транспорт (WebSocket) живёт в data/network-слое; фичи и ViewModel
 * зависят только от этого интерфейса.
 *
 * [messageId] и [callId] нормализуются WS-транспортом из payload,
 * чтобы фичи не разбирали сырой JSON (например, для `message.read`).
 */
data class RealtimeEvent(
    val type: String,
    val chatId: String? = null,
    val payload: String? = null,
    val userId: String? = null,
    val messageId: String? = null,
    val callId: String? = null,
    /** Онлайн-флаг из presence/user.status/активности (null — не присутствие). */
    val online: Boolean? = null
)

interface RealtimeService {
    val events: SharedFlow<RealtimeEvent>
    val isConnected: StateFlow<Boolean>

    fun connect()
    fun disconnect()
}
