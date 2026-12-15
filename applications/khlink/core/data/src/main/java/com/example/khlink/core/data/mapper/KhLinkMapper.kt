package com.example.khlink.core.data.mapper

import com.example.khlink.core.network.asObjectOrNull
import com.example.khlink.core.network.boolAny
import com.example.khlink.core.network.extractList
import com.example.khlink.core.network.extractObject
import com.example.khlink.core.network.intAny
import com.example.khlink.core.network.normalized
import com.example.khlink.core.network.objectAny
import com.example.khlink.core.network.stringAny
import com.example.khlink.core.data.remote.dto.CallDto
import com.example.khlink.core.data.remote.dto.ChatDto
import com.example.khlink.core.data.remote.dto.ContactDto
import com.example.khlink.core.data.remote.dto.MessageDto
import com.example.khlink.core.data.remote.dto.NotificationDto
import com.example.khlink.core.data.remote.dto.ParticipantDto
import com.example.khlink.core.data.remote.dto.ReactionDto
import com.example.khlink.core.data.remote.dto.UserDto
import com.example.khlink.core.data.remote.dto.UserSettingsDto
import com.example.khlink.core.domain.model.CallRecord
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.ChatType
import com.example.khlink.core.domain.model.Contact
import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageReaction
import com.example.khlink.core.domain.model.MessageType
import com.example.khlink.core.domain.model.NotificationItem
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserSettings
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Превращает «сырой» JSON сервера в доменные модели.
 *
 * Swagger не фиксирует форму data, поэтому здесь несколько мягких правил:
 *  - объект может быть завёрнут в user/profile/chat/data;
 *  - список может лежать в items/chats/users/messages;
 *  - last_message иногда приходит строкой;
 *  - участники чата могут быть как UserDto, так и { user_id, user: {...} }.
 */
@Singleton
class KhLinkMapper @Inject constructor(
    private val gson: Gson
) {

    data class SessionPayload(
        val accessToken: String?,
        val refreshToken: String?,
        val user: User?
    )

    // ------------------------------------------------------------------ user

    fun user(element: JsonElement?): User? {
        val normalized = element.normalized() ?: return null
        if (normalized is JsonPrimitive && normalized.isString) return null
        val obj = normalized.extractObject("user", "profile", "me", "data") ?: return null
        return user(obj)
    }

    fun user(obj: JsonObject): User? {
        val dto = runCatching { gson.fromJson(obj, UserDto::class.java) }.getOrNull() ?: return null
        return user(dto, fallbackId = obj.stringAny("user_id"))
    }

    fun user(dto: UserDto?, fallbackId: String? = null): User? {
        dto ?: return null
        val id = dto.id ?: fallbackId ?: dto.username ?: return null
        val username = dto.username.orEmpty()
        val display = dto.displayName?.takeIf { it.isNotBlank() } ?: username
        return User(
            id = id,
            username = username,
            displayName = display,
            avatarUrl = dto.avatarUrl,
            email = dto.email,
            phone = dto.phone,
            bio = dto.bio,
            status = dto.status,
            isOnline = dto.isOnline ?: dto.online ?: false,
            lastSeen = dto.lastSeen,
            role = dto.role
        )
    }

    fun session(element: JsonElement?): SessionPayload {
        val normalized = element.normalized()
        if (normalized is JsonPrimitive && normalized.isString) {
            return SessionPayload(normalized.asString, null, null)
        }
        val root = normalized.asObjectOrNull() ?: return SessionPayload(null, null, null)
        val tokenBlock = root.objectAny("tokens", "token_pair", "auth")
        val access = root.stringAny("access_token", "token", "accessToken")
            ?: tokenBlock?.stringAny("access_token", "token", "accessToken")
        val refresh = root.stringAny("refresh_token", "refreshToken")
            ?: tokenBlock?.stringAny("refresh_token", "refreshToken")
        val user = user(root.objectAny("user", "profile") ?: root)
        return SessionPayload(access, refresh, user)
    }

    fun users(element: JsonElement?): List<User> =
        element.extractList("users", "items", "results")
            .mapNotNull { participantUser(it) }

    private fun participantUser(element: JsonElement): User? {
        val obj = element.asObjectOrNull() ?: return null
        val dto = runCatching { gson.fromJson(obj, ParticipantDto::class.java) }.getOrNull()
        dto?.user?.let { return user(it) }
        return user(
            UserDto(
                id = dto?.userId ?: dto?.id,
                username = dto?.username,
                displayName = dto?.displayName,
                avatarUrl = dto?.avatarUrl
            )
        )
    }

    // ------------------------------------------------------------------ chat

    fun chat(element: JsonElement?, currentUserId: String?): Chat? {
        val obj = element.extractObject("chat", "data") ?: return null
        val dto = runCatching { gson.fromJson(obj, ChatDto::class.java) }.getOrNull() ?: return null
        val id = dto.id ?: obj.stringAny("chat_id") ?: return null

        val participants = dto.participants
            ?.extractList("participants", "users", "items")
            .orEmpty()
            .mapNotNull { participantUser(it) }

        val type = when (dto.type?.lowercase()) {
            "private", "direct", "personal" -> ChatType.PRIVATE
            "group" -> ChatType.GROUP
            else -> if (participants.size > 2) ChatType.GROUP else ChatType.UNKNOWN
        }

        return Chat(
            id = id,
            type = type,
            title = dto.title.orEmpty(),
            avatarUrl = dto.avatarUrl,
            participants = participants,
            lastMessage = dto.lastMessage?.let { message(it, id) },
            unreadCount = dto.unreadCount ?: 0,
            isMuted = dto.isMuted ?: dto.muted ?: false,
            isPinned = dto.isPinned ?: dto.pinned ?: false,
            updatedAt = dto.updatedAt ?: dto.createdAt
        )
    }

    fun chats(element: JsonElement?, currentUserId: String?): List<Chat> =
        element.extractList("chats", "items", "results")
            .mapNotNull { chat(it, currentUserId) }

    // --------------------------------------------------------------- message

    fun message(element: JsonElement?, fallbackChatId: String? = null): Message? {
        val normalized = element.normalized() ?: return null
        if (normalized is JsonPrimitive && normalized.isString) {
            return Message(
                id = "preview-${normalized.asString.hashCode()}",
                chatId = fallbackChatId.orEmpty(),
                text = normalized.asString
            )
        }
        val obj = normalized.asObjectOrNull() ?: return null
        val dto = runCatching { gson.fromJson(obj, MessageDto::class.java) }.getOrNull() ?: return null

        val senderDto = dto.sender?.asObjectOrNull()?.let {
            runCatching { gson.fromJson(it, UserDto::class.java) }.getOrNull()
        }
        val senderId = dto.senderId
            ?: senderDto?.id
            ?: obj.stringAny("sender_id", "user_id")
            ?: ""

        val type = when (dto.type?.lowercase()) {
            "text" -> MessageType.TEXT
            "voice", "audio" -> MessageType.VOICE
            "image", "photo", "picture" -> MessageType.IMAGE
            "video" -> MessageType.VIDEO
            "document", "file" -> MessageType.DOCUMENT
            else -> if (dto.mediaUrl.isNullOrBlank()) MessageType.TEXT else MessageType.UNKNOWN
        }

        val reactions = dto.reactions
            ?.extractList("reactions", "items")
            .orEmpty()
            .mapNotNull { item ->
                val reaction = runCatching { gson.fromJson(item, ReactionDto::class.java) }.getOrNull()
                    ?: return@mapNotNull null
                val emoji = reaction.emoji ?: return@mapNotNull null
                MessageReaction(emoji = emoji, count = reaction.count ?: 1)
            }
            .groupBy { it.emoji }
            .map { (emoji, list) -> MessageReaction(emoji, list.sumOf { it.count }) }

        return Message(
            id = dto.id ?: "msg-${dto.createdAt}-${dto.text.hashCode()}",
            chatId = dto.chatId ?: fallbackChatId.orEmpty(),
            senderId = senderId,
            senderName = senderDto?.displayName?.takeIf { it.isNotBlank() }
                ?: senderDto?.username
                ?: obj.stringAny("sender_name", "sender_username"),
            senderAvatar = senderDto?.avatarUrl ?: obj.stringAny("sender_avatar"),
            type = type,
            text = dto.text.orEmpty(),
            mediaUrl = dto.mediaUrl,
            durationSec = dto.durationSec,
            replyTo = dto.replyTo,
            createdAt = dto.createdAt ?: dto.updatedAt,
            isRead = dto.isRead ?: (dto.status == "read"),
            isDeleted = dto.isDeleted ?: false,
            reactions = reactions
        )
    }

    fun messages(element: JsonElement?, fallbackChatId: String? = null): List<Message> =
        element.extractList("messages", "items", "results")
            .mapNotNull { message(it, fallbackChatId) }

    // --------------------------------------------------------------- contact

    fun contact(element: JsonElement?): Contact? {
        val obj = element.extractObject("contact", "data") ?: return null
        val dto = runCatching { gson.fromJson(obj, ContactDto::class.java) }.getOrNull() ?: return null
        val user = dto.user?.let { user(it) } ?: user(
            UserDto(
                id = dto.userId ?: dto.id,
                username = dto.username,
                displayName = dto.displayName,
                avatarUrl = dto.avatarUrl,
                isOnline = dto.isOnline,
                online = dto.online,
                status = dto.status
            )
        )
        return user?.let { Contact(user = it, addedAt = dto.createdAt) }
    }

    fun contacts(element: JsonElement?): List<Contact> =
        element.extractList("contacts", "items", "results")
            .mapNotNull { contact(it) }

    // ------------------------------------------------------------------ call

    fun call(element: JsonElement?): CallRecord? {
        val obj = element.extractObject("call", "data") ?: return null
        val dto = runCatching { gson.fromJson(obj, CallDto::class.java) }.getOrNull() ?: return null
        val id = dto.id ?: return null
        val peer = dto.participants
            ?.extractList("participants", "users", "items")
            .orEmpty()
            .mapNotNull { participantUser(it) }
            .firstOrNull()

        val direction = dto.direction?.lowercase()
        val missed = dto.isMissed ?: (dto.status?.lowercase() == "missed")
        return CallRecord(
            id = id,
            peerName = dto.peerName ?: peer?.shownName ?: "Собеседник",
            peerAvatar = dto.peerAvatar ?: peer?.avatarUrl,
            isVideo = dto.type?.lowercase() == "video",
            isIncoming = direction != "outgoing",
            isMissed = missed,
            startedAt = dto.startedAt ?: dto.createdAt,
            durationSec = dto.durationSec
        )
    }

    fun calls(element: JsonElement?): List<CallRecord> =
        element.extractList("calls", "items", "history", "results")
            .mapNotNull { call(it) }

    // ---------------------------------------------------------- notifications

    fun notification(element: JsonElement?): NotificationItem? {
        val obj = element.extractObject("notification", "data") ?: return null
        val dto = runCatching { gson.fromJson(obj, NotificationDto::class.java) }.getOrNull() ?: return null
        val id = dto.id ?: return null
        return NotificationItem(
            id = id,
            title = dto.title?.takeIf { it.isNotBlank() } ?: dto.type ?: "Уведомление",
            body = dto.body?.takeIf { it.isNotBlank() } ?: dto.text.orEmpty(),
            type = dto.type,
            isRead = dto.isRead ?: false,
            createdAt = dto.createdAt
        )
    }

    fun notifications(element: JsonElement?): List<NotificationItem> =
        element.extractList("notifications", "items", "results")
            .mapNotNull { notification(it) }

    // --------------------------------------------------------------- settings

    fun settings(element: JsonElement?): UserSettings? {
        val obj = element.extractObject("settings", "data") ?: return null
        val dto = runCatching { gson.fromJson(obj, UserSettingsDto::class.java) }.getOrNull() ?: return null
        return UserSettings(
            theme = dto.theme ?: "system",
            language = dto.language ?: "ru",
            notificationsEnabled = dto.notificationsEnabled ?: true,
            onlineVisible = dto.onlineVisible ?: true
        )
    }

    /**
     * Достаёт ссылку на загруженный файл из ответа /media/upload.
     * Сервер может вернуть строку, {url}, {media_url}, {path} или только {id}.
     */
    fun uploadedMediaUrl(element: JsonElement?): String? {
        val normalized = element.normalized() ?: return null
        if (normalized is JsonPrimitive && normalized.isString) {
            return normalized.asString.trim().takeIf { it.isNotBlank() }
        }
        val obj = normalized.asObjectOrNull() ?: return null
        val inner = obj.extractObject("media", "file", "data")
        val value = obj.stringAny("url", "media_url", "file_url", "path", "location")
            ?: inner?.stringAny("url", "media_url", "file_url", "path", "location")
        if (!value.isNullOrBlank()) return value.trim()
        val id = obj.stringAny("id") ?: obj.stringAny("media_id")
            ?: inner?.stringAny("id") ?: inner?.stringAny("media_id")
        return id?.takeIf { it.isNotBlank() }?.let { "media/$it" }
    }

    fun unreadCount(element: JsonElement?): Int =
        element.normalized()?.let { element -> element.intValueCompat() } ?: 0

    private fun JsonElement.intValueCompat(): Int? {
        if (this is JsonObject) return intAny("count", "unread", "value", "total")
        if (this is JsonPrimitive) {
            return runCatching { asInt }.getOrNull()
                ?: runCatching { asString.toInt() }.getOrNull()
        }
        return null
    }
}
