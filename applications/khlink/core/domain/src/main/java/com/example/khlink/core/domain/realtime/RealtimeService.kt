package com.example.khlink.core.domain.realtime

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Доменный порт realtime-канала khLink.
 *
 * Транспорт (WebSocket) живёт в data/network-слое; фичи и ViewModel
 * зависят только от этого интерфейса.
 */
data class RealtimeEvent(
    val type: String,
    val chatId: String? = null,
    val payload: String? = null,
    val userId: String? = null
)

interface RealtimeService {
    val events: SharedFlow<RealtimeEvent>
    val isConnected: StateFlow<Boolean>

    fun connect()
    fun disconnect()
}
