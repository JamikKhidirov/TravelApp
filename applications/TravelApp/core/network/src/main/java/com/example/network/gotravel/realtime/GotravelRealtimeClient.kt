package com.example.network.gotravel.realtime

import com.example.network.gotravel.GotravelConfig
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/**
 * Клиент realtime-хаба GoTravel (`/ws`).
 *
 * Протокол публичный: подключение идёт на `ws(s)://<host>/ws?room=...&user_id=...&name=...`.
 * Входящие сообщения — JSON-объекты с полем `type` (`snapshot`, `presence`,
 * `location`, `chat` и произвольные broadcast-события). Отправка:
 *  - [sendLocation] — `{type:"location", location:{lat,lng,accuracy}}`;
 *  - [joinRoom] — `{type:"join", room:"..."}`;
 *  - [sendMessage] — произвольное событие/чат `{type, message}`.
 */
class GotravelRealtimeClient(
    private val client: OkHttpClient,
    private val baseUrl: String = GotravelConfig.baseUrl
) {
    @Volatile
    private var socket: WebSocket? = null

    fun connect(
        room: String = "global",
        userId: String? = null,
        name: String? = null,
        onConnected: () -> Unit = {},
        onMessage: (JsonObject) -> Unit,
        onClosed: (String?) -> Unit = {}
    ) {
        close()
        val httpBase = GotravelConfig.normalizeBaseUrl(baseUrl).toHttpUrl()
        val urlBuilder = httpBase.newBuilder()
            .encodedPath("/ws")
            .addQueryParameter("room", room.ifBlank { "global" })
        if (!userId.isNullOrBlank()) urlBuilder.addQueryParameter("user_id", userId)
        if (!name.isNullOrBlank()) urlBuilder.addQueryParameter("name", name)

        val wsUrl = urlBuilder.build().toString()
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")

        val request = Request.Builder().url(wsUrl).build()
        socket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                onConnected()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val parsed = runCatching { JsonParser.parseString(text) }.getOrNull()
                if (parsed != null && parsed.isJsonObject) {
                    onMessage(parsed.asJsonObject)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                onClosed(reason.takeIf { it.isNotBlank() })
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                onClosed(t.message)
            }
        })
    }

    fun sendLocation(lat: Double, lng: Double, accuracy: Double? = null): Boolean {
        val location = JsonObject().apply {
            addProperty("lat", lat)
            addProperty("lng", lng)
            if (accuracy != null) addProperty("accuracy", accuracy)
        }
        return send(
            JsonObject().apply {
                addProperty("type", "location")
                add("location", location)
            }
        )
    }

    fun joinRoom(room: String): Boolean = send(
        JsonObject().apply {
            addProperty("type", "join")
            addProperty("room", room)
        }
    )

    fun sendMessage(type: String, message: String? = null, payload: JsonObject? = null): Boolean {
        val obj = JsonObject().apply {
            addProperty("type", type)
            if (message != null) addProperty("message", message)
            if (payload != null) add("payload", payload)
        }
        return send(obj)
    }

    fun send(json: JsonObject): Boolean = socket?.send(json.toString()) ?: false

    fun close() {
        socket?.close(1000, "client closed")
        socket = null
    }
}
