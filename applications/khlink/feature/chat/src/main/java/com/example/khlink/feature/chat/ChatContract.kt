package com.example.khlink.feature.chat

import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageType

/** Навигационный запрос на открытие экрана звонка из чата. */
data class ChatCallLaunch(
    val callId: String,
    val chatId: String,
    val isVideo: Boolean,
    val isIncoming: Boolean
)

/** Пользовательские намерения экрана чата (MVI). */
sealed interface ChatIntent {
    data object Refresh : ChatIntent
    data class DraftChanged(val value: String) : ChatIntent
    data class ReplyTo(val message: Message) : ChatIntent
    data object CancelReply : ChatIntent
    data class EditMessage(val message: Message) : ChatIntent
    data object Send : ChatIntent
    data class SendAttachment(
        val type: MessageType,
        val fileName: String,
        val mimeType: String,
        val bytes: ByteArray
    ) : ChatIntent

    data class DeleteMessage(val message: Message, val forAll: Boolean = false) : ChatIntent
    data class ToggleReaction(val message: Message, val emoji: String) : ChatIntent
    data class TogglePin(val message: Message) : ChatIntent
    data class StartCall(val video: Boolean) : ChatIntent
    data object DismissError : ChatIntent

    data object StartVoiceRecording : ChatIntent
    data object StopVoiceRecording : ChatIntent
    data object CancelVoiceRecording : ChatIntent
    data class ToggleVoicePlayback(val message: Message) : ChatIntent
    data class SeekVoicePlayback(val message: Message, val fraction: Float) : ChatIntent
    data object StopVoicePlayback : ChatIntent
}

/** Метаданные одного голосового сообщения для отрисовки волны и длительности. */
data class VoiceMetadataUi(
    val durationMs: Int = 0,
    val amplitudes: List<Float> = emptyList()
)

/** Состояние воспроизведения голосового сообщения в UI. */
data class VoicePlaybackUi(
    val messageId: String? = null,
    val isPreparing: Boolean = false,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0
) {
    fun isFor(messageId: String): Boolean = this.messageId == messageId
}

/** Одноразовые эффекты экрана чата (тосты, навигация в звонок). */
sealed interface ChatEffect {
    data class ShowNotice(val message: String) : ChatEffect
    data class OpenCall(val launch: ChatCallLaunch) : ChatEffect
}
