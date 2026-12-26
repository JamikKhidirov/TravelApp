package com.example.khlink.core.domain.repository

import com.example.khlink.core.domain.model.UserPresence
import kotlinx.coroutines.flow.StateFlow

/**
 * Онлайн-присутствие пользователей.
 *
 * Наполняется из WebSocket-событий (`presence`/`user.status` и активности
 * собеседников) и периодически/по запросу сверяется с `GET /user/presence`.
 */
interface PresenceRepository {
    val presences: StateFlow<Map<String, UserPresence>>

    /** Запускает подписку на realtime-события (идемпотентно). */
    fun start()

    /** Запрашивает актуальный онлайн-статус у backend и обновляет кэш. */
    suspend fun refresh(ids: List<String>)
}
