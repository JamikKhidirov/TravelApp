package com.example.khlink.core.data.mapper

import com.example.khlink.core.data.directory.UserDirectory
import com.example.khlink.core.data.remote.dto.CallDto
import com.example.khlink.core.data.remote.dto.ChatDto
import com.example.khlink.core.data.remote.dto.LiveKitTokenDto
import com.example.khlink.core.data.remote.dto.MessageDto
import com.example.khlink.core.data.remote.dto.NotificationDto
import com.example.khlink.core.data.remote.dto.ReactionDto
import com.example.khlink.core.data.remote.dto.UserDto
import com.example.khlink.core.data.remote.dto.UserSettingsDto
import com.example.khlink.core.domain.model.AuthSessionInfo
import com.example.khlink.core.domain.model.CallIceConfig
import com.example.khlink.core.domain.model.CallRecord
import com.example.khlink.core.domain.model.CallSession
import com.example.khlink.core.domain.model.CallToken
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.ChatType
import com.example.khlink.core.domain.model.Contact
import com.example.khlink.core.domain.model.DeviceInfo
import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageReaction
import com.example.khlink.core.domain.model.MessageType
import com.example.khlink.core.domain.model.NotificationItem
import com.example.khlink.core.domain.model.TwoFactorSetup
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.model.UserSettings
import com.example.khlink.core.network.KhLinkConfig
import com.example.khlink.core.network.SessionStore
import com.example.khlink.core.network.asArrayOrNull
import com.example.khlink.core.network.asObjectOrNull
import com.example.khlink.core.network.boolAny
import com.example.khlink.core.network.extractList
import com.example.khlink.core.network.extractObject
import com.example.khlink.core.network.intAny
import com.example.khlink.core.network.normalized
import com.example.khlink.core.network.objectAny
import com.example.khlink.core.network.stringAny
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonPrimitive
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Превращает JSON ответов Jeogram-Go в доменные модели.
 *
 * Контракт backend:
 *  - конверт `{success, data, error, meta}`;
 *  - `PublicUser` без bio/online/last_seen (статус аккаунта != присутствие);
 *  - `PublicChat.participants` — массив UUID;
 *  - `PublicMessage` c reply_to_id/reply_preview/reactions/pinned/edited_at/...;
 *  - контакты и запросы — прямые массивы `[]PublicUser`;
 *  - относительные ссылки на медиа/аватары достраиваются до [KhLinkConfig.baseUrl].
 */
@Singleton
class KhLinkMapper @Inject constructor(
    private val gson: Gson,
    private val directory: UserDirectory,
    private val sessionStore: SessionStore
) {

    data class SessionPayload(
        val accessToken: String?,
        val refreshToken: String?,
        val user: User?,
        val twoFactorRequired: Boolean = false,
        val twoFactorToken: String? = null
    )

    // ------------------------------------------------------------------ user

    fun user(element: JsonElement?): User? = userFromElement(element)

    fun user(obj: JsonObject): User? {
        val nested = obj.objectAny("user", "profile", "me", "data")
        val target = if (nested != null && obj.stringAny("id") == null) nested else obj
        val dto = runCatching { gson.fromJson(target, UserDto::class.java) }.getOrNull()
            ?: return null
        return user(dto, fallbackId = target.stringAny("user_id"))
    }

    fun user(dto: UserDto?, fallbackId: String? = null): User? {
        dto ?: return null
        val id = dto.id ?: fallbackId ?: dto.username ?: return null
        val username = dto.username.orEmpty()
        val display = dto.displayName.orEmpty().ifBlank { username }
        val known = directory.get(id)
        val fresh = User(
            id = id,
            username = username,
            displayName = display,
            avatarUrl = absoluteUrl(dto.avatarUrl),
            email = dto.email,
            phone = dto.phone,
            bio = dto.bio,
            status = dto.status,
            // `status` в PublicUser — статус аккаунта (active/banned), а не онлайн.
            // Присутствие приходит из presence-событий/GET /user/presence и кэшируется в directory.
            isOnline = dto.isOnline ?: known?.isOnline ?: false,
            lastSeen = dto.lastSeenAt?.takeIf { it.isNotBlank() } ?: known?.lastSeen,
            role = dto.role,
            emailVerified = dto.emailVerified ?: false,
            phoneVerified = dto.phoneVerified ?: false,
            twoFactorEnabled = dto.twoFactorEnabled ?: false
        )
        return directory.put(fresh)
    }

    /** Разбирает элемент, который может быть UUID-строкой или объектом пользователя. */
    fun userFromElement(element: JsonElement?): User? {
        val normalized = element.normalized() ?: return null
        if (normalized is JsonPrimitive && normalized.isString) {
            val id = normalized.asString.trim()
            if (id.isBlank()) return null
            return directory.resolve(id)
        }
        val obj = normalized.asObjectOrNull() ?: return null
        // Вложенный объект { user: {...} } / { user_id, user: {...} }.
        val nested = obj.objectAny("user")
        if (nested != null) {
            val inner = runCatching { gson.fromJson(nested, UserDto::class.java) }.getOrNull()
            val id = inner?.id ?: obj.stringAny("user_id")
            user(inner, fallbackId = id)?.let { return it }
        }
        val dto = runCatching { gson.fromJson(obj, UserDto::class.java) }.getOrNull()
        if (dto != null && (dto.id != null || dto.username != null)) {
            user(dto, fallbackId = obj.stringAny("user_id"))?.let { return it }
        }
        val id = obj.stringAny("id", "user_id", "uuid")
        return id?.let { directory.resolve(it) }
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
        val twoFactorRequired = root.boolAny("two_factor_required") ?: false
        val twoFactorToken = root.stringAny("two_factor_token")
        val user = root.objectAny("user", "profile")?.let { user(it) }
            ?: if (access != null) user(root) else null
        return SessionPayload(
            accessToken = access,
            refreshToken = refresh,
            user = user,
            twoFactorRequired = twoFactorRequired,
            twoFactorToken = twoFactorToken
        )
    }

    fun users(element: JsonElement?): List<User> =
        element.extractList("users", "items", "results")
            .mapNotNull { userFromElement(it) }

    /** Массив UUID-строк (участники чата, read_by, reactions.users). */
    fun ids(element: JsonElement?): List<String> {
        val array = element.normalized()?.asArrayOrNull() ?: return emptyList()
        return array.mapNotNull { item ->
            when {
                item is JsonPrimitive && item.isString -> item.asString.trim().takeIf { it.isNotBlank() }
                item is JsonObject -> item.stringAny("id", "user_id", "uuid")
                else -> null
            }
        }
    }

    // ------------------------------------------------------------------ chat

    fun chat(element: JsonElement?, currentUserId: String?): Chat? {
        val obj = element.extractObject("chat", "data") ?: return null
        val dto = runCatching { gson.fromJson(obj, ChatDto::class.java) }.getOrNull() ?: return null
        val id = dto.id ?: obj.stringAny("chat_id") ?: return null

        val memberIds = parseChatMembers(obj.get("members"))
        val participantIds = (parseChatParticipantIds(dto.participants ?: obj.get("participants")) + memberIds)
            .distinct()
        directory.putChatParticipants(id, participantIds)
        val participants = participantIds.mapNotNull { directory.resolve(it) }

        val type = when (dto.type?.lowercase()) {
            "private", "direct", "personal" -> ChatType.PRIVATE
            "group" -> ChatType.GROUP
            else -> if (participants.size > 2) ChatType.GROUP else ChatType.UNKNOWN
        }

        return Chat(
            id = id,
            type = type,
            title = dto.title.orEmpty(),
            avatarUrl = absoluteUrl(dto.avatarUrl),
            participants = participants,
            encryption = dto.encryption ?: "none",
            lastMessage = null,
            unreadCount = 0,
            isMuted = obj.boolAny("muted", "is_muted") ?: false,
            isPinned = obj.boolAny("pinned", "is_pinned") ?: false,
            updatedAt = obj.stringAny("updated_at") ?: dto.createdAt
        )
    }

    fun chats(element: JsonElement?, currentUserId: String?): List<Chat> =
        element.extractList("chats", "items", "results")
            .mapNotNull { chat(it, currentUserId) }

    /**
     * `PublicChat.members` — подробные участники `{user_id, username, display_name, role, joined_at}`.
     * Кладём их в справочник, чтобы имена были доступны без запроса `GET /users/{id}`.
     */
    private fun parseChatMembers(element: JsonElement?): List<String> {
        val array = element.normalized()?.asArrayOrNull() ?: return emptyList()
        return array.mapNotNull { item ->
            val obj = item.asObjectOrNull() ?: return@mapNotNull null
            val memberId = obj.stringAny("user_id", "id", "uuid")
            val dto = runCatching { gson.fromJson(obj, UserDto::class.java) }.getOrNull()
            if (dto != null) {
                user(dto, fallbackId = memberId)
            }
            memberId ?: dto?.id
        }.filter { it.isNotBlank() }.distinct()
    }

    private fun parseChatParticipantIds(element: JsonElement?): List<String> {
        val normalized = element.normalized() ?: return emptyList()
        val array = normalized.asArrayOrNull() ?: return emptyList()
        return array.mapNotNull { item ->
            when {
                item is JsonPrimitive && item.isString ->
                    item.asString.trim().takeIf { it.isNotBlank() }
                item is JsonObject -> {
                    val nested = item.objectAny("user")
                    item.stringAny("id", "user_id", "uuid")
                        ?: nested?.stringAny("id")
                        ?: item.stringAny("user_id")
                }
                else -> null
            }
        }.distinct()
    }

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

        val senderDto = obj.objectAny("sender")?.let {
            runCatching { gson.fromJson(it, UserDto::class.java) }.getOrNull()
        }
        val senderId = dto.senderId
            ?: senderDto?.id
            ?: obj.stringAny("sender_id", "user_id")
            ?: ""
        val senderUser = senderDto?.let { user(it) }
            ?: directory.resolve(senderId)?.takeIf {
                it.displayName.isNotBlank() || it.username.isNotBlank()
            }
        val currentUserId = sessionStore.currentUserId.value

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
                val users = ids(reaction.users)
                MessageReaction(
                    emoji = emoji,
                    count = reaction.count ?: users.size.coerceAtLeast(1),
                    users = users
                )
            }
            .groupBy { it.emoji }
            .map { (emoji, list) ->
                MessageReaction(
                    emoji = emoji,
                    count = list.sumOf { it.count },
                    users = list.flatMap { it.users }.distinct()
                )
            }

        val readBy = ids(dto.readBy)
        val deletedForAll = !dto.deletedForAllAt.isNullOrBlank()
        val isOwnMessage = senderId.isNotBlank() && currentUserId != null && senderId == currentUserId
        val isRead = when {
            currentUserId == null -> readBy.isNotEmpty() || dto.status == "read"
            isOwnMessage -> readBy.any { reader ->
                reader.isNotBlank() && reader != senderId && reader != currentUserId
            }

            else -> readBy.contains(currentUserId) || (readBy.isEmpty() && dto.status == "read")
        }
        return Message(
            id = dto.id ?: "msg-${dto.createdAt}-${dto.text.hashCode()}",
            chatId = dto.chatId ?: fallbackChatId.orEmpty(),
            senderId = senderId,
            senderName = senderUser?.shownName?.takeIf { it.isNotBlank() }
                ?: obj.stringAny("sender_name", "sender_username"),
            senderAvatar = senderUser?.avatarUrl ?: absoluteUrl(obj.stringAny("sender_avatar")),
            type = type,
            text = dto.text.orEmpty(),
            mediaUrl = absoluteUrl(dto.mediaUrl),
            replyTo = dto.replyToId,
            replyPreview = dto.replyPreview,
            createdAt = dto.createdAt,
            isRead = isRead,
            isDeleted = deletedForAll,
            isEdited = !dto.editedAt.isNullOrBlank() || (dto.editVersion ?: 0) > 0,
            isPinned = dto.pinned == true,
            deletedForAllAt = dto.deletedForAllAt,
            scheduledAt = dto.scheduledAt,
            status = dto.status,
            readBy = readBy,
            reactions = reactions
        )
    }

    fun messages(element: JsonElement?, fallbackChatId: String? = null): List<Message> =
        element.extractList("messages", "items", "results")
            .mapNotNull { message(it, fallbackChatId) }

    // --------------------------------------------------------------- contact

    fun contact(element: JsonElement?): Contact? {
        val normalized = element.normalized() ?: return null
        val obj = normalized.asObjectOrNull()
        // Контакт может прийти как прямой PublicUser или как запись { user: PublicUser, created_at }.
        val nestedUser = obj?.objectAny("user", "contact")
        val user = if (nestedUser != null) user(nestedUser) else userFromElement(normalized)
        return user?.let { Contact(user = it, addedAt = obj?.stringAny("created_at", "added_at")) }
    }

    fun contacts(element: JsonElement?): List<Contact> =
        element.extractList("contacts", "items", "results")
            .mapNotNull { contact(it) }

    // ------------------------------------------------------------------ call

    fun call(element: JsonElement?): CallRecord? {
        val obj = element.extractObject("call", "data") ?: return null
        val dto = runCatching { gson.fromJson(obj, CallDto::class.java) }.getOrNull() ?: return null
        val id = dto.id ?: return null
        val currentUserId = sessionStore.currentUserId.value
        val peer = directory.peer(dto.chatId.orEmpty(), currentUserId)
            ?: directory.chatPeers(dto.chatId.orEmpty(), currentUserId).firstOrNull()

        val direction = obj.stringAny("direction")?.lowercase()
        val isIncoming = when {
            direction != null -> direction != "outgoing"
            !dto.initiator.isNullOrBlank() && currentUserId != null ->
                dto.initiator != currentUserId
            else -> true
        }
        val isMissed = obj.boolAny("is_missed") ?: (dto.status?.lowercase() == "missed")
        return CallRecord(
            id = id,
            chatId = dto.chatId,
            initiatorId = dto.initiator,
            peerName = obj.stringAny("peer_name") ?: peer?.shownName ?: "Собеседник",
            peerAvatar = absoluteUrl(obj.stringAny("peer_avatar")) ?: peer?.avatarUrl,
            isVideo = dto.type?.lowercase() == "video",
            isIncoming = isIncoming,
            isMissed = isMissed,
            isGroup = dto.mode.equals("group", ignoreCase = true) ||
                obj.boolAny("group", "is_group") == true,
            startedAt = dto.startedAt,
            durationSec = durationSeconds(dto.startedAt, dto.endedAt),
            status = dto.status,
            recordingUrl = absoluteUrl(dto.recordingUrl)
        )
    }

    fun calls(element: JsonElement?): List<CallRecord> =
        element.extractList("calls", "items", "history", "results")
            .mapNotNull { call(it) }

    /** Ответ POST /calls/livekit/start: `{call, room_name, client_url}`. */
    fun callSession(element: JsonElement?): CallSession? {
        val root = element.normalized()?.asObjectOrNull() ?: return null
        val callElement = root.objectAny("call", "data") ?: root
        val call = call(callElement) ?: return null
        val roomName = root.stringAny("room_name")
            ?.takeIf { it.isNotBlank() }
            ?: "jeogram_${call.id}"
        return CallSession(
            call = call,
            roomName = roomName,
            clientUrl = root.stringAny("client_url")
        )
    }

    /** Ответ GET /calls/livekit/{id}/token: `{token, room_name, client_url}`. */
    fun callToken(element: JsonElement?): CallToken? {
        val obj = element.normalized()?.asObjectOrNull() ?: return null
        val dto = runCatching { gson.fromJson(obj, LiveKitTokenDto::class.java) }.getOrNull()
            ?: return null
        val token = dto.token?.takeIf { it.isNotBlank() } ?: return null
        return CallToken(
            token = token,
            roomName = dto.roomName.orEmpty(),
            clientUrl = dto.clientUrl
        )
    }

    private fun durationSeconds(start: String?, end: String?): Int? {
        if (start.isNullOrBlank() || end.isNullOrBlank()) return null
        return runCatching {
            val a = Instant.parse(start)
            val b = Instant.parse(end)
            Duration.between(a, b).seconds.coerceAtLeast(0).toInt()
        }.getOrNull()
    }

    // ---------------------------------------------------------- notifications

    fun notification(element: JsonElement?): NotificationItem? {
        val obj = element.extractObject("notification", "data") ?: return null
        val dto = runCatching { gson.fromJson(obj, NotificationDto::class.java) }.getOrNull() ?: return null
        val id = dto.id ?: return null
        return NotificationItem(
            id = id,
            title = dto.title?.takeIf { it.isNotBlank() } ?: dto.type ?: "Уведомление",
            body = dto.body?.takeIf { it.isNotBlank() } ?: obj.stringAny("text").orEmpty(),
            type = dto.type,
            chatId = dto.chatId,
            messageId = dto.messageId,
            isRead = dto.read ?: obj.boolAny("is_read") ?: false,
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
            language = dto.language ?: "en",
            notificationsEnabled = dto.notificationsEnabled ?: true,
            onlineVisible = dto.onlineVisible ?: true
        )
    }

    // ---------------------------------------------------------------- presence

    /** GET /user/presence → `{"online": {"<uuid>": true/false}}`. */
    fun presence(element: JsonElement?): Map<String, Boolean> {
        val root = element.normalized()?.asObjectOrNull() ?: return emptyMap()
        val map = root.objectAny("online") ?: root
        val result = LinkedHashMap<String, Boolean>()
        for ((key, value) in map.entrySet()) {
            if (key == "online") continue
            if (value is JsonPrimitive) {
                result[key] = runCatching { value.asBoolean }.getOrNull() ?: false
            }
        }
        return result
    }

    /**
     * Достаёт ссылку на загруженный файл из ответа /media/upload.
     * Jeogram-Go возвращает `{id, url, type}`; поддерживаем и строку/старые формы.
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

    // ------------------------------------------------------------- account extras

    fun authSessions(element: JsonElement?): List<AuthSessionInfo> =
        element.extractList("sessions", "items", "results").mapNotNull { item ->
            val dto = runCatching {
                gson.fromJson(item, com.example.khlink.core.data.remote.dto.AuthSessionInfoDto::class.java)
            }.getOrNull() ?: return@mapNotNull null
            val id = dto.id ?: dto.deviceId ?: dto.createdAt ?: return@mapNotNull null
            AuthSessionInfo(
                id = id,
                deviceInfo = dto.deviceInfo,
                ipAddress = dto.ipAddress,
                userAgent = dto.userAgent,
                createdAt = dto.createdAt,
                expiresAt = dto.expiresAt,
                revoked = dto.revoked ?: false,
                current = dto.current ?: false
            )
        }

    fun twoFactorSetup(element: JsonElement?): TwoFactorSetup? {
        val obj = element.extractObject("data", "2fa") ?: return null
        val dto = runCatching {
            gson.fromJson(obj, com.example.khlink.core.data.remote.dto.EnableTwoFactorResponse::class.java)
        }.getOrNull() ?: return null
        if (dto.secret.isNullOrBlank() && dto.otpauthUrl.isNullOrBlank()) return null
        return TwoFactorSetup(secret = dto.secret, otpauthUrl = dto.otpauthUrl)
    }

    fun devices(element: JsonElement?): List<DeviceInfo> =
        element.extractList("devices", "items", "results").mapNotNull { item ->
            val dto = runCatching {
                gson.fromJson(item, com.example.khlink.core.data.remote.dto.DeviceTokenDto::class.java)
            }.getOrNull() ?: return@mapNotNull null
            DeviceInfo(
                platform = dto.platform.orEmpty(),
                deviceModel = dto.deviceModel,
                osVersion = dto.osVersion,
                appVersion = dto.appVersion,
                updatedAt = dto.updatedAt ?: dto.createdAt
            )
        }

    fun iceConfig(element: JsonElement?): CallIceConfig? {
        val obj = element.extractObject("data", "ice") ?: return null
        val servers = obj.get("ice_servers")?.asArrayOrNull()?.mapNotNull { item ->
            val o = item.asObjectOrNull() ?: return@mapNotNull null
            o.entrySet().associate { (key, value) ->
                key to when {
                    value is JsonPrimitive -> if (value.isBoolean) value.asBoolean else value.asString
                    else -> value.toString()
                }
            }
        }.orEmpty()
        return CallIceConfig(
            iceServers = servers,
            recordingEnabled = obj.boolAny("recording_enabled") ?: false
        )
    }

    private fun JsonElement.intValueCompat(): Int? {
        if (this is JsonObject) return intAny("count", "unread", "value", "total")
        if (this is JsonPrimitive) {
            return runCatching { asInt }.getOrNull()
                ?: runCatching { asString.toInt() }.getOrNull()
        }
        return null
    }

    fun absoluteUrl(raw: String?): String? {
        val value = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        if (value.startsWith("http://") || value.startsWith("https://")) return value
        val base = KhLinkConfig.baseUrl.let { if (it.endsWith("/")) it else "$it/" }
        return base + value.trimStart('/')
    }
}
