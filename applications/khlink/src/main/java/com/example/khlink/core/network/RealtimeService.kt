package com.example.khlink.core.network

import android.os.Handler
import android.os.Looper
import com.example.khlink.core.config.KhLinkConfig
import com.google.gson.JsonObject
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

data class RealtimeEvent(
    val type: String,
    val payload: JsonObject? = null
)

/**
 * Realtime-события khLink: message.new, message.edited, message.read,
 * call.started, user.status, presence, typing.
 *
 * Подключение: GET /ws?token=<access_token>. Авторизация идёт query-параметром,
 * потому что WebSocket в Go-сервере не всегда получает заголовки.
 */
interface RealtimeService {
    val events: SharedFlow<RealtimeEvent>
    val isConnected: StateFlow<Boolean>

    fun connect()
    fun disconnect()
}

@Singleton
class KhLinkRealtimeService @Inject constructor(
    private val client: OkHttpClient,
    private val sessionStore: SessionStore
) : RealtimeService, WebSocketListener() {

    private val _events = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 64)
    override val events: SharedFlow<RealtimeEvent> = _events.asSharedFlow()

    private val _isConnected = MutableStateFlow(false)
    override val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val handler = Handler(Looper.getMainLooper())
    private val reconnectRunnable = Runnable { connect() }
    private var socket: WebSocket? = null
    private var shouldReconnect = false

    override fun connect() {
        shouldReconnect = true
        val token = sessionStore.accessToken()
        if (token.isNullOrBlank() || socket != null) return

        val url = runCatching {
            KhLinkConfig.baseUrl.toHttpUrl().newBuilder()
                .addPathSegments("ws")
                .addQueryParameter("token", token)
                .build()
        }.getOrNull() ?: return

        val request = Request.Builder().url(url).build()
        socket = client.newWebSocket(request, this)
    }

    override fun disconnect() {
        shouldReconnect = false
        handler.removeCallbacks(reconnectRunnable)
        socket?.close(1000, "client closed")
        socket = null
        _isConnected.value = false
    }

    override fun onOpen(webSocket: WebSocket, response: Response) {
        _isConnected.value = true
    }

    override fun onMessage(webSocket: WebSocket, text: String) {
        val root = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull() ?: return
        // Сервер присылает и {type, payload}, и просто {event, data}.
        val type = root.stringAny("type", "event", "name") ?: return
        val payload = root.objectAny("payload", "data")
        _events.tryEmit(RealtimeEvent(type = type, payload = payload))
    }

    override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
        socket = null
        _isConnected.value = false
        webSocket.close(1000, null)
    }

    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
        socket = null
        _isConnected.value = false
    }

    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
        socket = null
        _isConnected.value = false
        if (shouldReconnect) {
            handler.removeCallbacks(reconnectRunnable)
            handler.postDelayed(reconnectRunnable, RECONNECT_DELAY_MS)
        }
    }

    private companion object {
        const val RECONNECT_DELAY_MS = 5_000L
    }
}
