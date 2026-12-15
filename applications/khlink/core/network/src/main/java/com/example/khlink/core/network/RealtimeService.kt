package com.example.khlink.core.network

import android.os.Handler
import android.os.Looper
import com.example.khlink.core.domain.realtime.RealtimeEvent
import com.example.khlink.core.domain.realtime.RealtimeService
import com.example.khlink.core.network.KhLinkConfig
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min

/**
 * WebSocket-транспорт khLink: message.new, message.edited, message.read,
 * call.started, user.status, presence, typing.
 *
 * Подключение: GET /ws?token=<access_token>. Токен передаётся query-параметром,
 * потому что WebSocket в Go-сервере не всегда поддерживает заголовки при апгрейде.
 *
 * Устойчивость: heartbeat средствами OkHttp (pingInterval), экспоненциальный
 * backoff переподключения с джиттером, автоматическое переподключение после
 * разрыва/закрытия сокета и сброс счётчика попыток после успешного onOpen.
 */
@Singleton
class KhLinkRealtimeService @Inject constructor(
    private val client: OkHttpClient,
    private val sessionStore: SessionStore
) : RealtimeService, WebSocketListener() {

    private val lock = Any()
    private val handler = Handler(Looper.getMainLooper())

    private val _events = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 64)
    override val events: SharedFlow<RealtimeEvent> = _events.asSharedFlow()

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var socket: WebSocket? = null
    private var shouldReconnect = false
    private var reconnectAttempts = 0
    private var reconnectScheduled = false

    private val reconnectRunnable = Runnable {
        synchronized(lock) {
            reconnectScheduled = false
            socket = null
        }
        connect()
    }

    override fun connect() {
        val token = sessionStore.accessToken()
        synchronized(lock) {
            shouldReconnect = true
            if (socket != null) return
            if (token.isNullOrBlank()) return

            val url = runCatching {
                KhLinkConfig.baseUrl.toHttpUrl().newBuilder()
                    .addPathSegments("ws")
                    .addQueryParameter("token", token)
                    .build()
            }.getOrNull() ?: return

            val request = Request.Builder().url(url).build()
            socket = client.newWebSocket(request, this)
        }
    }

    override fun disconnect() {
        synchronized(lock) {
            shouldReconnect = false
            reconnectScheduled = false
            handler.removeCallbacks(reconnectRunnable)
            socket?.close(1000, "client closed")
            socket = null
        }
        reconnectAttempts = 0
        _isConnected.value = false
    }

    override fun onOpen(webSocket: WebSocket, response: Response) {
        synchronized(lock) {
            if (socket === webSocket || socket == null) {
                socket = webSocket
            }
        }
        reconnectAttempts = 0
        _isConnected.value = true
    }

    override fun onMessage(webSocket: WebSocket, text: String) {
        val root = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull() ?: return
        // Поддержка форматов {type, payload}, {event, data} и плоских событий.
        val type = root.stringAny("type", "event", "name") ?: return
        if (type.equals("ping", ignoreCase = true) || type.equals("pong", ignoreCase = true)) return
        val payload = root.objectAny("payload", "data")
        val chatId = payload?.stringAny("chat_id", "chatId")
            ?: root.stringAny("chat_id", "chatId")
        _events.tryEmit(
            RealtimeEvent(
                type = type,
                chatId = chatId,
                payload = (payload ?: root).toString()
            )
        )
    }

    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
        webSocket.close(1000, null)
    }

    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
        handleDisconnect(webSocket)
    }

    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        handleDisconnect(webSocket)
    }

    private fun handleDisconnect(webSocket: WebSocket) {
        synchronized(lock) {
            if (socket === webSocket || socket == null) {
                socket = null
            }
        }
        _isConnected.value = false
        scheduleReconnect()
    }

    private fun scheduleReconnect() {
        val shouldSchedule = synchronized(lock) {
            if (!shouldReconnect || reconnectScheduled) return@synchronized false
            if (sessionStore.accessToken().isNullOrBlank()) return@synchronized false
            reconnectScheduled = true
            true
        }
        if (!shouldSchedule) return

        val exponent = min(reconnectAttempts, MAX_BACKOFF_SHIFT)
        val baseDelay = BASE_RECONNECT_DELAY_MS * (1L shl exponent)
        val jitter = (0..500L).random()
        val delayMs = min(baseDelay, MAX_RECONNECT_DELAY_MS) + jitter
        reconnectAttempts += 1

        handler.removeCallbacks(reconnectRunnable)
        handler.postDelayed(reconnectRunnable, delayMs)
    }

    private companion object {
        const val BASE_RECONNECT_DELAY_MS = 1_000L
        const val MAX_RECONNECT_DELAY_MS = 30_000L
        const val MAX_BACKOFF_SHIFT = 5
    }
}
