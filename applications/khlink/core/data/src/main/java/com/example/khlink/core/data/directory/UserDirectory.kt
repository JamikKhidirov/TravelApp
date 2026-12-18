package com.example.khlink.core.data.directory

import com.example.khlink.core.domain.model.User
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Локальный справочник пользователей.
 *
 * Jeogram-Go не отдаёт `GET /users/{id}`: имена и аватары приходят только
 * вместе с контактами, результатами поиска, профилем и участниками чатов.
 * Справочник запоминает всё, что удалось увидеть, и позволяет подставлять
 * имена в чаты/сообщения/звонки, где сервер вернул только UUID.
 */
@Singleton
class UserDirectory @Inject constructor() {

    private val users = ConcurrentHashMap<String, User>()
    private val chatParticipants = ConcurrentHashMap<String, List<String>>()

    fun put(user: User): User {
        if (user.id.isBlank()) return user
        val merged = users.compute(user.id) { _, old -> merge(old, user) } ?: user
        return merged
    }

    fun putAll(list: Iterable<User>) {
        list.forEach { put(it) }
    }

    fun get(id: String?): User? {
        val key = id?.takeIf { it.isNotBlank() } ?: return null
        return users[key]
    }

    /** Возвращает известного пользователя либо кэширует «заглушку» с одним id. */
    fun resolve(id: String?): User? {
        val key = id?.takeIf { it.isNotBlank() } ?: return null
        users[key]?.let { return it }
        val placeholder = User(id = key)
        return users.putIfAbsent(key, placeholder) ?: placeholder
    }

    fun setOnline(id: String, online: Boolean) {
        if (id.isBlank()) return
        users.compute(id) { _, old ->
            (old ?: User(id = id)).copy(isOnline = online)
        }
    }

    fun setLastSeen(id: String, lastSeen: String?) {
        if (id.isBlank() || lastSeen.isNullOrBlank()) return
        users.compute(id) { _, old ->
            (old ?: User(id = id)).copy(lastSeen = lastSeen)
        }
    }

    fun setPresence(id: String, online: Boolean, lastSeen: String? = null) {
        if (id.isBlank()) return
        users.compute(id) { _, old ->
            val base = old ?: User(id = id)
            base.copy(
                isOnline = online,
                lastSeen = lastSeen?.takeIf { it.isNotBlank() } ?: base.lastSeen
            )
        }
    }

    fun putChatParticipants(chatId: String, participantIds: List<String>) {
        if (chatId.isBlank()) return
        chatParticipants[chatId] = participantIds.filter { it.isNotBlank() }.distinct()
    }

    fun chatParticipants(chatId: String): List<String> =
        chatParticipants[chatId].orEmpty()

    /** Собеседники чата, кроме текущего пользователя. */
    fun chatPeers(chatId: String, currentUserId: String?): List<User> =
        chatParticipants(chatId)
            .filter { it != currentUserId }
            .mapNotNull { resolve(it) }

    fun peer(chatId: String, currentUserId: String?): User? =
        chatPeers(chatId, currentUserId).firstOrNull()

    fun clear() {
        users.clear()
        chatParticipants.clear()
    }

    private fun merge(old: User?, fresh: User): User {
        if (old == null) return fresh
        return old.copy(
            username = fresh.username.ifBlank { old.username },
            displayName = fresh.displayName.ifBlank { old.displayName },
            avatarUrl = fresh.avatarUrl ?: old.avatarUrl,
            email = fresh.email ?: old.email,
            phone = fresh.phone ?: old.phone,
            bio = fresh.bio ?: old.bio,
            status = fresh.status ?: old.status,
            isOnline = if (fresh.isOnline) true else old.isOnline,
            lastSeen = fresh.lastSeen ?: old.lastSeen,
            role = fresh.role ?: old.role,
            emailVerified = fresh.emailVerified || old.emailVerified,
            phoneVerified = fresh.phoneVerified || old.phoneVerified,
            twoFactorEnabled = fresh.twoFactorEnabled || old.twoFactorEnabled
        )
    }
}
