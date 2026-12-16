package com.example.khlink.notifications

import org.json.JSONObject

/** Разобранное realtime-событие, пригодное для показа локального уведомления. */
internal sealed interface ParsedNotification {
    data class Message(
        val messageId: String?,
        val chatId: String,
        val senderId: String?,
        val title: String?,
        val body: String,
        val type: String?
    ) : ParsedNotification

    data class CallStarted(
        val callId: String,
        val chatId: String?,
        val initiatorId: String?,
        val video: Boolean
    ) : ParsedNotification

    data class CallEnded(
        val callId: String?
    ) : ParsedNotification
}

/**
 * Парсер payload-ов WebSocket-событий khLink.
 *
 * Поддерживаются события:
 * - `message.new` — PublicMessage (`id`, `chat_id`, `sender_id`, `type`, `text`, `media_url`);
 * - `notification` — in-app уведомление (`chat_id`, `message_id`, `title`, `body`, `type`, `read`);
 * - `call.started` — `{"call": {...}, "room_name": "..."}`;
 * - `call.ended` — `{"call_id": "..."}`.
 */
internal object NotificationPayloadParser {

    fun parse(
        type: String,
        payload: String?,
        fallbackChatId: String?,
        fallbackMessageId: String?,
        fallbackCallId: String?
    ): ParsedNotification? {
        val json = runCatching {
            if (payload.isNullOrBlank()) JSONObject() else JSONObject(payload)
        }.getOrNull() ?: JSONObject()

        return when (type.lowercase()) {
            "message.new" -> parseMessageNew(
                json = json,
                fallbackChatId = fallbackChatId,
                fallbackMessageId = fallbackMessageId
            )

            "notification" -> parseInAppNotification(
                json = json,
                fallbackChatId = fallbackChatId,
                fallbackMessageId = fallbackMessageId
            )

            "call.started" -> parseCallStarted(
                json = json,
                fallbackChatId = fallbackChatId,
                fallbackCallId = fallbackCallId
            )

            "call.ended" -> {
                val callId = json.stringOrNull("call_id") ?: fallbackCallId
                ParsedNotification.CallEnded(callId)
            }

            else -> null
        }
    }

    private fun parseMessageNew(
        json: JSONObject,
        fallbackChatId: String?,
        fallbackMessageId: String?
    ): ParsedNotification.Message? {
        val chatId = json.stringOrNull("chat_id")
            ?: json.stringOrNull("chatId")
            ?: fallbackChatId
            ?: return null
        val messageId = json.stringOrNull("id")
            ?: json.stringOrNull("message_id")
            ?: fallbackMessageId
        val senderId = json.stringOrNull("sender_id") ?: json.stringOrNull("senderId")
        val type = json.stringOrNull("type")
        val text = json.stringOrNull("text")
        return ParsedNotification.Message(
            messageId = messageId,
            chatId = chatId,
            senderId = senderId,
            title = json.stringOrNull("sender_name") ?: json.stringOrNull("title"),
            body = buildMessagePreview(type, text),
            type = type
        )
    }

    private fun parseInAppNotification(
        json: JSONObject,
        fallbackChatId: String?,
        fallbackMessageId: String?
    ): ParsedNotification.Message? {
        if (json.optBoolean("read", false)) return null
        val chatId = json.stringOrNull("chat_id")
            ?: json.stringOrNull("chatId")
            ?: fallbackChatId
            ?: return null
        val messageId = json.stringOrNull("message_id")
            ?: json.stringOrNull("messageId")
            ?: fallbackMessageId
        val type = json.stringOrNull("type")
        val title = json.stringOrNull("title") ?: "Новое сообщение"
        val body = json.stringOrNull("body")?.takeIf { it.isNotBlank() }
            ?: buildMessagePreview(type, null)
        return ParsedNotification.Message(
            messageId = messageId,
            chatId = chatId,
            senderId = null,
            title = title,
            body = body,
            type = type
        )
    }

    private fun parseCallStarted(
        json: JSONObject,
        fallbackChatId: String?,
        fallbackCallId: String?
    ): ParsedNotification.CallStarted? {
        val call = json.optJSONObject("call")
        val callId = call?.stringOrNull("id")
            ?: json.stringOrNull("call_id")
            ?: json.stringOrNull("id")
            ?: fallbackCallId
            ?: return null
        val chatId = call?.stringOrNull("chat_id")
            ?: json.stringOrNull("chat_id")
            ?: fallbackChatId
        val initiatorId = call?.stringOrNull("initiator")
            ?: json.stringOrNull("initiator")
        val callType = call?.stringOrNull("type") ?: json.stringOrNull("type")
        return ParsedNotification.CallStarted(
            callId = callId,
            chatId = chatId,
            initiatorId = initiatorId,
            video = callType.equals("video", ignoreCase = true)
        )
    }

    private fun buildMessagePreview(type: String?, text: String?): String {
        val trimmedText = text?.trim().orEmpty()
        if (trimmedText.isNotEmpty()) return trimmedText
        return when (type?.lowercase()) {
            "image" -> "Фото"
            "video" -> "Видео"
            "voice" -> "Голосовое сообщение"
            "document" -> "Документ"
            else -> "Новое сообщение"
        }
    }

    private fun JSONObject.stringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = optString(key, "").trim()
        return value.takeIf { it.isNotEmpty() && it != "null" }
    }
}
