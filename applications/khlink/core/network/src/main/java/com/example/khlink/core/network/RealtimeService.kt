package com.example.khlink.core.network

import android.os.Handler
import android.os.Looper
import com.example.khlink.core.domain.realtime.RealtimeEvent
import com.example.khlink.core.domain.realtime.RealtimeService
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
 * WebSocket-транспорт khLink (Jeogram-Go): GET /ws?token=<access_token>.
 * Сервер присылает события в формате `{"type":"message.new","payload":{...}}`.
 * При 401 выполняется однократный refresh access-токена; при неудаче
 * переподключение прекращается и сессия очищается.
 */
@Singleton
class KhLinkRealtimeService @Inject constructor(
    private val client: OkHttpClient,
    private val sessionStore: SessionStore,
    private val tokenRefresher: TokenRefresher
) : RealtimeService, WebSocketListener() {

    private val lock = Any()
    private val handler = Handler(Looper.getMainLooper())

    private val _events = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 128)
    override val events: SharedFlow<RealtimeEvent> = _events.asSharedFlow()

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private var socket: WebSocket? = null
    private var shouldReconnect = false
    private var reconnectAttempts = 0
    private var reconnectScheduled = false
    private var currentToken: String? = null

    private val reconnectRunnable = Runnable {
        synchronized(lock) {
            reconnectScheduled = false
            socket = null
        }
        connect()
    }

    override fun connect() {
        synchronized(lock) {
            shouldReconnect = true
            if (socket != null) return
            val token = sessionStore.accessToken()
            if (token.isNullOrBlank()) return

            val url = runCatching {
                KhLinkConfig.baseUrl.toHttpUrl().newBuilder()
                    .addPathSegments("ws")
                    .addQueryParameter("token", token)
                    .build()
            }.getOrNull() ?: return

            currentToken = token
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .build()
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
            currentToken = null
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
        val type = root.stringAny("type", "event", "name") ?: return
        if (type.equals("ping", ignoreCase = true) || type.equals("pong", ignoreCase = true)) return
        val payload = root.objectAny("payload", "data")
        val body = payload ?: root
        val lowerType = type.lowercase()
        val callObject = body.objectAny("call", "data")
        val chatId = body.stringAny("chat_id", "chatId")
            ?: callObject?.stringAny("chat_id", "chatId")
            ?: root.stringAny("chat_id", "chatId")
        val userId = body.stringAny("user_id", "sender_id", "from")
            ?: callObject?.stringAny("initiator")
            ?: root.stringAny("user_id", "sender_id", "from")
        val messageId = when {
            lowerType.contains("message") || lowerType == "notification" ->
                body.stringAny("message_id")
                    ?: body.stringAny("id").takeIf { lowerType == "message.new" }
                    ?: body.objectAny("message")?.stringAny("id", "message_id")

            else -> body.stringAny("message_id")
        }
        val callId = when {
            lowerType.startsWith("call") ->
                body.stringAny("call_id")
                    ?: callObject?.stringAny("id")
                    ?: body.stringAny("id")

            else -> body.stringAny("call_id")
        }
        val presenceNested = body.objectAny("user", "presence", "data")
        val statusText = (body.stringAny("status", "presence", "state")
            ?: presenceNested?.stringAny("status", "presence", "state"))?.lowercase()
        val online = body.boolAny("online", "is_online")
            ?: presenceNested?.boolAny("online", "is_online")
            ?: when (statusText) {
                "online" -> true
                "offline" -> false
                else -> null
            }
        _events.tryEmit(
            RealtimeEvent(
                type = type,
                chatId = chatId,
                payload = body.toString(),
                userId = userId,
                messageId = messageId,
                callId = callId,
                online = online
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
        val code = response?.code
        if (code == 401 || code == 403) {
            val failed = synchronized(lock) { currentToken }
            val refreshed = if (code == 401) tokenRefresher.refreshIfNeeded(failed) else null
            if (!refreshed.isNullOrBlank()) {
                synchronized(lock) {
                    if (socket === webSocket) socket = null
                }
                _isConnected.value = false
                scheduleReconnect(immediate = true)
                return
            }
            synchronized(lock) {
                shouldReconnect = false
                if (socket === webSocket) socket = null
                handler.removeCallbacks(reconnectRunnable)
                reconnectScheduled = false
            }
            _isConnected.value = false
            sessionStore.clear()
            return
        }
        handleDisconnect(webSocket)
    }

    private fun handleDisconnect(webSocket: WebSocket) {
        synchronized(lock) {
            if (socket === webSocket || socket == null) {
                socket = null
            }
        }
        _isConnected.value = false
        scheduleReconnect(immediate = false)
    }

    private fun scheduleReconnect(immediate: Boolean) {
        val shouldSchedule = synchronized(lock) {
            if (!shouldReconnect || reconnectScheduled) return@synchronized false
            if (sessionStore.accessToken().isNullOrBlank()) return@synchronized false
            reconnectScheduled = true
            true
        }
        if (!shouldSchedule) return

        val delayMs = if (immediate) {
            100L
        } else {
            val exponent = min(reconnectAttempts, MAX_BACKOFF_SHIFT)
            val baseDelay = BASE_RECONNECT_DELAY_MS * (1L shl exponent)
            val jitter = (0..500L).random()
            min(baseDelay, MAX_RECONNECT_DELAY_MS) + jitter
        }
        if (!immediate) reconnectAttempts += 1

        handler.removeCallbacks(reconnectRunnable)
        handler.postDelayed(reconnectRunnable, delayMs)
    }

    private companion object {
        const val BASE_RECONNECT_DELAY_MS = 1_000L
        const val MAX_RECONNECT_DELAY_MS = 30_000L
        const val MAX_BACKOFF_SHIFT = 5
    }
}
