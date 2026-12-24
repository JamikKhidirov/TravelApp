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
        val userId: String? = null,
        val callerName: String? = null,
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
 *
 * Сервер в разных версиях/событиях присылает id пользователя под разными именами
 * (`sender_id`, `user_id`, `from`, `initiator_id`, `userId`, `initiatorId`, вложенный
 * `sender`/`initiator` объект), поэтому парсер поддерживает алиасы.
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
                val callObject = json.optJSONObject("call")
                val callId = json.firstString("call_id", "callId")
                    ?: callObject?.firstString("id", "call_id", "callId")
                    ?: json.firstString("id")
                    ?: fallbackCallId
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
        val chatId = json.firstString("chat_id", "chatId")
            ?: fallbackChatId
            ?: return null
        val messageId = json.firstString("id", "message_id", "messageId")
            ?: fallbackMessageId
        val senderId = json.userIdValue()
        val type = json.firstString("type")
        val text = json.firstString("text")
        val senderName = json.firstString("sender_name", "senderName", "sender_username")
            ?: json.optJSONObject("sender")?.firstString("name", "display_name", "username")
        return ParsedNotification.Message(
            messageId = messageId,
            chatId = chatId,
            senderId = senderId,
            title = senderName ?: json.firstString("title"),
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
        val chatId = json.firstString("chat_id", "chatId")
            ?: fallbackChatId
            ?: return null
        val messageId = json.firstString("message_id", "messageId")
            ?: fallbackMessageId
        val senderId = json.userIdValue()
        val type = json.firstString("type")
        val senderName = json.firstString("sender_name", "senderName", "sender_username")
            ?: json.optJSONObject("sender")?.firstString("name", "display_name", "username")
        val title = json.firstString("title") ?: senderName ?: "Новое сообщение"
        val body = json.firstString("body")?.takeIf { it.isNotBlank() }
            ?: buildMessagePreview(type, json.firstString("text"))
        return ParsedNotification.Message(
            messageId = messageId,
            chatId = chatId,
            senderId = senderId,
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
        val callId = call?.firstString("id", "call_id", "callId")
            ?: json.firstString("call_id", "callId", "id")
            ?: fallbackCallId
            ?: return null
        val chatId = call?.firstString("chat_id", "chatId")
            ?: json.firstString("chat_id", "chatId")
            ?: fallbackChatId
        val initiatorId = call?.firstId("initiator", "initiator_id", "initiatorId", "from", "user_id", "userId")
            ?: json.firstId("initiator", "initiator_id", "initiatorId", "from")
        val userId = call?.firstString("user_id", "userId")
            ?: json.firstString("user_id", "userId")
        val initiatorObject = call?.optJSONObject("initiator")
            ?: json.optJSONObject("initiator")
            ?: call?.optJSONObject("from")
            ?: json.optJSONObject("from")
        val callerName = call?.firstString(
            "caller_name", "callerName", "initiator_name", "initiatorName",
            "peer_name", "peerName", "from_name", "sender_name"
        ) ?: json.firstString(
            "caller_name", "callerName", "initiator_name", "initiatorName",
            "peer_name", "peerName", "from_name", "sender_name"
        ) ?: initiatorObject?.firstString("name", "display_name", "displayName", "username")
        val callType = call?.firstString("type", "call_type", "media_type")
            ?: json.firstString("type", "call_type", "media_type")
        val video = callType.equals("video", ignoreCase = true) ||
            call?.optBoolean("video", false) == true ||
            json.optBoolean("video", false)
        return ParsedNotification.CallStarted(
            callId = callId,
            chatId = chatId,
            initiatorId = initiatorId,
            userId = userId,
            callerName = callerName,
            video = video
        )
    }

    private fun JSONObject.userIdValue(): String? =
        stringOrObjectId("sender_id")
            ?: stringOrObjectId("senderId")
            ?: stringOrObjectId("user_id")
            ?: stringOrObjectId("userId")
            ?: stringOrObjectId("from")
            ?: stringOrObjectId("initiator_id")
            ?: stringOrObjectId("initiatorId")
            ?: stringOrObjectId("sender")
            ?: optJSONObject("sender")?.firstString("id", "user_id", "userId")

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

    private fun JSONObject.firstString(vararg keys: String): String? {
        for (key in keys) {
            stringOrNull(key)?.let { return it }
        }
        return null
    }

    private fun JSONObject.firstId(vararg keys: String): String? {
        for (key in keys) {
            stringOrObjectId(key)?.let { return it }
        }
        return null
    }

    private fun JSONObject.stringOrObjectId(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return when (val raw = opt(key)) {
            is String -> raw.trim().takeIf { it.isNotEmpty() && it != "null" }
            is JSONObject -> raw.firstString("id", "user_id", "userId")
            else -> null
        }
    }

    private fun JSONObject.stringOrNull(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key)
        if (raw !is String) return null
        val value = raw.trim()
        return value.takeIf { it.isNotEmpty() && it != "null" }
    }
}
