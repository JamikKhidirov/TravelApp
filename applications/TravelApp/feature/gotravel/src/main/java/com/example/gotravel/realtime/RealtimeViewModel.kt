package com.example.gotravel.realtime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.common.prettyJson
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

data class RealtimeLogEntry(
    val id: Long,
    val time: String,
    val direction: String,
    val text: String
)

data class RealtimeUiState(
    val room: String = "global",
    val userId: String = "",
    val name: String = "",
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,

    val lat: String = "55.7558",
    val lng: String = "37.6173",
    val accuracy: String = "12",

    val messageType: String = "chat",
    val messageText: String = "",

    val entries: List<RealtimeLogEntry> = emptyList(),
    val error: String? = null
)

/**
 * Realtime-хаб (/ws): подключение к комнате, геолокация, чат/события.
 * Все входящие и исходящие кадры журналируются в ленте.
 */
@HiltViewModel
class RealtimeViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RealtimeUiState())
    val uiState = _uiState.asStateFlow()

    private var nextEntryId = 1L
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    init {
        if (repository.isAuthorized) {
            viewModelScope.launch {
                when (val result = repository.me()) {
                    is GotravelResult.Success -> _uiState.update {
                        it.copy(
                            userId = result.data.userId ?: it.userId,
                            name = listOfNotNull(
                                result.data.user?.firstName,
                                result.data.user?.lastName
                            ).joinToString(" ").trim().ifBlank {
                                result.data.user?.email.orEmpty()
                            }
                        )
                    }

                    is GotravelResult.Failure -> Unit
                }
            }
        }
    }

    fun onRoomChange(value: String) = _uiState.update { it.copy(room = value.take(48)) }
    fun onUserIdChange(value: String) = _uiState.update { it.copy(userId = value.trim().take(64)) }
    fun onNameChange(value: String) = _uiState.update { it.copy(name = value.take(64)) }
    fun onLatChange(value: String) = _uiState.update { it.copy(lat = value.take(24)) }
    fun onLngChange(value: String) = _uiState.update { it.copy(lng = value.take(24)) }
    fun onAccuracyChange(value: String) = _uiState.update { it.copy(accuracy = value.take(12)) }
    fun onMessageTypeChange(value: String) = _uiState.update { it.copy(messageType = value.take(32)) }
    fun onMessageTextChange(value: String) = _uiState.update { it.copy(messageText = value.take(500)) }

    fun connect() {
        val state = _uiState.value
        if (state.isConnecting || state.isConnected) return
        val room = state.room.trim().ifBlank { "global" }
        _uiState.update { it.copy(isConnecting = true, error = null) }
        append("system", "Подключение к /ws?room=$room…")
        repository.realtime.connect(
            room = room,
            userId = state.userId.trim().takeIf { it.isNotBlank() },
            name = state.name.trim().takeIf { it.isNotBlank() },
            onConnected = {
                _uiState.update { it.copy(isConnected = true, isConnecting = false, error = null) }
                append("system", "Соединение открыто")
            },
            onMessage = { json ->
                append("in", prettyJson(json))
            },
            onClosed = { reason ->
                _uiState.update { it.copy(isConnected = false, isConnecting = false) }
                append("system", "Соединение закрыто: ${reason ?: "без причины"}")
            }
        )
    }

    fun disconnect() {
        repository.realtime.close()
        _uiState.update { it.copy(isConnected = false, isConnecting = false) }
        append("system", "Клиент отключён")
    }

    fun joinRoom() {
        val room = _uiState.value.room.trim().ifBlank { "global" }
        val sent = repository.realtime.joinRoom(room)
        if (sent) {
            append("out", """{"type":"join","room":"$room"}""")
        } else {
            _uiState.update { it.copy(error = "Сокет не подключён — сначала нажмите «Подключиться»") }
        }
    }

    fun sendLocation() {
        val state = _uiState.value
        val lat = state.lat.replace(',', '.').toDoubleOrNull()
        val lng = state.lng.replace(',', '.').toDoubleOrNull()
        if (lat == null || lng == null || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
            _uiState.update { it.copy(error = "Широта должна быть от -90 до 90, долгота от -180 до 180") }
            return
        }
        val accuracy = state.accuracy.replace(',', '.').toDoubleOrNull()
        val sent = repository.realtime.sendLocation(lat, lng, accuracy)
        if (sent) {
            _uiState.update { it.copy(error = null) }
            append(
                "out",
                prettyJson(
                    mapOf(
                        "type" to "location",
                        "location" to mapOf("lat" to lat, "lng" to lng, "accuracy" to accuracy)
                    )
                )
            )
        } else {
            _uiState.update { it.copy(error = "Сокет не подключён — сначала нажмите «Подключиться»") }
        }
    }

    fun sendMessage() {
        val state = _uiState.value
        val type = state.messageType.trim().ifBlank { "chat" }
        val text = state.messageText.trim()
        val sent = repository.realtime.sendMessage(
            type = type,
            message = text.takeIf { it.isNotBlank() }
        )
        if (sent) {
            _uiState.update { it.copy(error = null, messageText = "") }
            append(
                "out",
                prettyJson(
                    mapOf(
                        "type" to type,
                        "message" to text.takeIf { it.isNotBlank() }
                    )
                )
            )
        } else {
            _uiState.update { it.copy(error = "Сокет не подключён — сначала нажмите «Подключиться»") }
        }
    }

    fun clearLog() = _uiState.update { it.copy(entries = emptyList()) }

    private fun append(direction: String, text: String) {
        val entry = RealtimeLogEntry(
            id = nextEntryId++,
            time = timeFormat.format(Date()),
            direction = direction,
            text = text
        )
        _uiState.update { state ->
            state.copy(entries = (listOf(entry) + state.entries).take(MAX_LOG))
        }
    }

    override fun onCleared() {
        repository.realtime.close()
        super.onCleared()
    }

    private companion object {
        const val MAX_LOG = 120
    }
}
