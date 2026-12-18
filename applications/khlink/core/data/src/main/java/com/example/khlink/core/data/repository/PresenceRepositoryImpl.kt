package com.example.khlink.core.data.repository

import com.example.khlink.core.data.directory.UserDirectory
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.UserApi
import com.example.khlink.core.domain.model.UserPresence
import com.example.khlink.core.domain.realtime.RealtimeEvent
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.domain.repository.PresenceRepository
import com.example.khlink.core.network.SessionStore
import com.example.khlink.core.network.boolAny
import com.example.khlink.core.network.objectAny
import com.example.khlink.core.network.stringAny
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Присутствие пользователей: WebSocket-события presence/user.status и
 * активность (сообщения, звонки) + сверка через `GET /user/presence`.
 */
@Singleton
class PresenceRepositoryImpl @Inject constructor(
    private val realtimeService: RealtimeService,
    private val userApi: UserApi,
    private val mapper: KhLinkMapper,
    private val directory: UserDirectory,
    private val sessionStore: SessionStore
) : PresenceRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val started = AtomicBoolean(false)
    private val _presences = MutableStateFlow<Map<String, UserPresence>>(emptyMap())
    override val presences: StateFlow<Map<String, UserPresence>> = _presences.asStateFlow()

    override fun start() {
        if (!started.compareAndSet(false, true)) return

        scope.launch {
            realtimeService.events.collect { event ->
                runCatching { handleRealtimeEvent(event) }
            }
        }

        scope.launch {
            realtimeService.isConnected.collect { connected ->
                val selfId = sessionStore.currentUserId.value
                if (!selfId.isNullOrBlank()) {
                    applyPresence(
                        userId = selfId,
                        online = connected,
                        lastSeen = if (connected) null else nowIso()
                    )
                }
            }
        }

        scope.launch {
            sessionStore.currentUserId.collect { id ->
                if (!id.isNullOrBlank()) {
                    val connected = realtimeService.isConnected.value
                    applyPresence(
                        userId = id,
                        online = connected,
                        lastSeen = if (connected) null else nowIso()
                    )
                }
            }
        }
    }

    override suspend fun refresh(ids: List<String>) {
        val clean = ids.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return
        val onlineMap = try {
            val envelope = userApi.presence(clean.joinToString(","))
            if (envelope.success) mapper.presence(envelope.data) else emptyMap()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            emptyMap()
        }
        if (onlineMap.isEmpty()) return
        onlineMap.forEach { (id, online) ->
            applyPresence(userId = id, online = online, lastSeen = null)
        }
    }

    private fun handleRealtimeEvent(event: RealtimeEvent) {
        val type = event.type.lowercase()
        val userId = event.userId?.takeIf { it.isNotBlank() } ?: return
        val isPresenceType = type.contains("presence") ||
            type == "user.status" ||
            type == "user.online" ||
            type == "user.offline" ||
            type == "online.status"
        val isActivity = type == "message.new" ||
            type == "notification" ||
            type == "call.started"
        if (!isPresenceType && !isActivity) return

        val payloadObj = parseObject(event.payload)
        val nested = payloadObj?.objectAny("user", "presence", "data")
        val online = if (isPresenceType) {
            event.online
                ?: payloadObj?.boolAny("online", "is_online")
                ?: nested?.boolAny("online", "is_online")
                ?: when (
                    (payloadObj?.stringAny("status", "presence", "state")
                        ?: nested?.stringAny("status", "presence", "state"))
                        ?.lowercase()
                ) {
                    "online" -> true
                    "offline" -> false
                    else -> null
                }
                ?: when {
                    type.contains("offline") -> false
                    type.contains("online") -> true
                    else -> null
                }
        } else {
            true
        } ?: return

        val lastSeen = payloadObj?.stringAny(
            "last_seen_at", "lastSeenAt", "last_seen", "lastSeen"
        ) ?: nested?.stringAny("last_seen_at", "lastSeenAt", "last_seen", "lastSeen")
        applyPresence(userId, online, lastSeen)
    }

    private fun applyPresence(userId: String, online: Boolean, lastSeen: String?) {
        if (userId.isBlank()) return
        val existing = _presences.value[userId]
        val resolvedLastSeen = when {
            !lastSeen.isNullOrBlank() -> lastSeen
            online -> existing?.lastSeen
            existing?.isOnline == true || existing == null -> nowIso()
            else -> existing.lastSeen
        }
        val updated = UserPresence(
            userId = userId,
            isOnline = online,
            lastSeen = resolvedLastSeen
        )
        if (updated == existing) return
        _presences.update { it + (userId to updated) }
        directory.setPresence(userId, online, updated.lastSeen)
    }

    private fun parseObject(raw: String?): JsonObject? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val element = JsonParser.parseString(raw)
            if (element.isJsonObject) element.asJsonObject else null
        }.getOrNull()
    }

    private fun nowIso(): String {
        val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date())
    }
}
