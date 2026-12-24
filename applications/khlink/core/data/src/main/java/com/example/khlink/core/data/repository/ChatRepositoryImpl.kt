package com.example.khlink.core.data.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.data.directory.UserDirectory
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.ChatApi
import com.example.khlink.core.data.remote.api.MediaApi
import com.example.khlink.core.data.remote.api.MessageApi
import com.example.khlink.core.data.remote.dto.AddParticipantRequest
import com.example.khlink.core.data.remote.dto.CreateGroupChatRequest
import com.example.khlink.core.data.remote.dto.CreatePrivateChatRequest
import com.example.khlink.core.data.remote.dto.EditMessageRequest
import com.example.khlink.core.data.remote.dto.ForwardRequest
import com.example.khlink.core.data.remote.dto.MarkReadRequest
import com.example.khlink.core.data.remote.dto.ReactRequest
import com.example.khlink.core.data.remote.dto.SendMessageRequest
import com.example.khlink.core.data.remote.dto.UpdateChatRequest
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageType
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.repository.ChatRepository
import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.network.SessionStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val chatApi: ChatApi,
    private val messageApi: MessageApi,
    private val mediaApi: MediaApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper,
    private val sessionStore: SessionStore,
    private val directory: UserDirectory
) : ChatRepository {

    override suspend fun chats(): KhResult<List<Chat>> =
        when (val result = fetchChats { chatApi.chats() }) {
            is KhResult.Success -> KhResult.Success(enrichChats(result.data))
            is KhResult.Failure -> result
        }

    override suspend fun searchChats(query: String): KhResult<List<Chat>> =
        when (val result = fetchChats { chatApi.searchChats(query.trim()) }) {
            is KhResult.Success -> KhResult.Success(enrichChats(result.data))
            is KhResult.Failure -> result
        }

    private suspend fun fetchChats(
        block: suspend () -> com.example.khlink.core.network.JsonEnvelope
    ): KhResult<List<Chat>> = executor.call(
        block = block,
        transform = { data -> mapper.chats(data, sessionStore.currentUserId.value) }
    )

    override suspend fun chat(chatId: String): KhResult<Chat> =
        when (
            val result = executor.call(
                block = { chatApi.chat(chatId) },
                transform = { data -> mapper.chat(data, sessionStore.currentUserId.value) }
            )
        ) {
            is KhResult.Success -> KhResult.Success(enrichChat(result.data))
            is KhResult.Failure -> result
        }

    /** Jeogram-Go отдаёт PublicChat без last_message/unread — добираем по чату. */
    private suspend fun enrichChats(chats: List<Chat>): List<Chat> = coroutineScope {
        val semaphore = Semaphore(6)
        chats.map { chat ->
            async { semaphore.withPermit { enrichChat(chat) } }
        }.awaitAll()
    }

    private suspend fun enrichChat(chat: Chat): Chat {
        val latest = try {
            val envelope = chatApi.messages(chat.id, limit = 1, offset = 0)
            if (envelope.success) {
                mapper.messages(envelope.data, chat.id).maxByOrNull { it.createdAt.orEmpty() }
            } else null
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            null
        }
        val unread = try {
            val envelope = chatApi.unread(chat.id)
            if (envelope.success) mapper.unreadCount(envelope.data) else 0
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Throwable) {
            0
        }
        val last = latest?.let { msg ->
            val sender = directory.get(msg.senderId)
            if (msg.senderName.isNullOrBlank() && sender != null &&
                (sender.displayName.isNotBlank() || sender.username.isNotBlank())
            ) {
                msg.copy(senderName = sender.shownName, senderAvatar = sender.avatarUrl)
            } else msg
        }
        return chat.copy(
            lastMessage = last,
            unreadCount = unread.coerceAtLeast(0),
            updatedAt = last?.createdAt ?: chat.updatedAt
        )
    }

    override suspend fun messages(
        chatId: String,
        limit: Int,
        offset: Int
    ): KhResult<List<Message>> =
        executor.call(
            block = { chatApi.messages(chatId = chatId, limit = limit, offset = offset) },
            transform = { data -> mapper.messages(data, chatId).map { it.withResolvedMedia() } }
        )

    override suspend fun sendMessage(
        chatId: String,
        text: String,
        replyTo: String?,
        scheduledAt: String?
    ): KhResult<Message> =
        executor.call(
            block = {
                chatApi.sendMessage(
                    chatId = chatId,
                    request = SendMessageRequest(
                        chatId = chatId,
                        type = "text",
                        text = text.trim(),
                        replyTo = replyTo?.trim()?.takeIf { it.isNotBlank() },
                        scheduledAt = scheduledAt?.trim()?.takeIf { it.isNotBlank() }
                    )
                )
            },
            transform = { data -> mapper.message(data, chatId)?.withResolvedMedia() }
        )

    override suspend fun sendMediaMessage(
        chatId: String,
        type: MessageType,
        text: String,
        mediaUrl: String?,
        replyTo: String?
    ): KhResult<Message> =
        executor.call(
            block = {
                chatApi.sendMessage(
                    chatId = chatId,
                    request = SendMessageRequest(
                        chatId = chatId,
                        type = when (type) {
                            MessageType.VOICE -> "voice"
                            MessageType.IMAGE -> "image"
                            MessageType.VIDEO -> "video"
                            MessageType.DOCUMENT -> "document"
                            else -> "text"
                        },
                        text = text.trim().takeIf { it.isNotBlank() },
                        mediaUrl = mediaUrl?.trim()?.takeIf { it.isNotBlank() },
                        replyTo = replyTo?.trim()?.takeIf { it.isNotBlank() }
                    )
                )
            },
            transform = { data -> mapper.message(data, chatId)?.withResolvedMedia() }
        )

    override suspend fun uploadMedia(
        type: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): KhResult<String> =
        executor.call(
            block = {
                val mediaType = mimeType.substringBefore(';').trim().toMediaTypeOrNull()
                val filePart = MultipartBody.Part.createFormData(
                    "file",
                    fileName.ifBlank { "file" },
                    bytes.toRequestBody(mediaType)
                )
                val uploadType = when (type.lowercase()) {
                    "image" -> "image"
                    "voice" -> "voice"
                    "video" -> "video"
                    else -> "document"
                }
                mediaApi.upload(
                    type = uploadType.toRequestBody("text/plain".toMediaType()),
                    file = filePart
                )
            },
            transform = { data ->
                mapper.uploadedMediaUrl(data)?.let(::resolveAbsoluteUrl)
            }
        )

    override suspend fun markRead(chatId: String, messageIds: List<String>): KhResult<Unit> {
        var ids = messageIds.filter { it.isNotBlank() }
        if (ids.isEmpty()) {
            // Jeogram-Go требует непустой message_ids — сами находим непрочитанные.
            val loaded = messages(chatId, limit = 100, offset = 0)
            val me = sessionStore.currentUserId.value
            val list = (loaded as? KhResult.Success)?.data.orEmpty()
            ids = list
                .filter { it.senderId.isNotBlank() && it.senderId != me }
                .filter { me == null || !it.readBy.contains(me) }
                .map { it.id }
                .filter { it.isNotBlank() }
        }
        if (ids.isEmpty()) return KhResult.Success(Unit)
        return executor.unitCall { chatApi.markRead(chatId, MarkReadRequest(ids)) }
    }

    override suspend fun markMessageRead(messageId: String): KhResult<Unit> =
        executor.unitCall { messageApi.markRead(messageId) }

    override suspend fun typing(chatId: String): KhResult<Unit> =
        executor.unitCall { chatApi.typing(chatId) }

    override suspend fun createPrivateChat(userId: String): KhResult<Chat> {
        if (userId.isNotBlank() && userId == sessionStore.currentUserId.value) {
            return KhResult.Failure("Нельзя создать чат с самим собой")
        }
        return executor.call(
            block = { chatApi.createPrivateChat(CreatePrivateChatRequest(userId)) },
            transform = { data -> mapper.chat(data, sessionStore.currentUserId.value) }
        )
    }

    override suspend fun createGroupChat(
        title: String,
        participantIds: List<String>,
        avatarUrl: String?
    ): KhResult<Chat> =
        executor.call(
            block = {
                chatApi.createGroupChat(
                    CreateGroupChatRequest(
                        title = title.trim(),
                        participantIds = participantIds.filter { it.isNotBlank() },
                        avatarUrl = avatarUrl?.trim()?.takeIf { it.isNotBlank() }
                    )
                )
            },
            transform = { data -> mapper.chat(data, sessionStore.currentUserId.value) }
        )

    override suspend fun updateChat(chatId: String, title: String?, avatarUrl: String?): KhResult<Chat> =
        executor.call(
            block = {
                chatApi.updateChat(
                    chatId,
                    UpdateChatRequest(
                        title = title?.trim()?.takeIf { it.isNotBlank() },
                        avatarUrl = avatarUrl?.trim()?.takeIf { it.isNotBlank() }
                    )
                )
            },
            transform = { data -> mapper.chat(data, sessionStore.currentUserId.value) }
        )

    override suspend fun leaveChat(chatId: String): KhResult<Unit> =
        executor.unitCall { chatApi.leave(chatId) }

    override suspend fun enableE2ee(chatId: String): KhResult<Chat> =
        executor.call(
            block = { chatApi.enableE2ee(chatId) },
            transform = { data -> mapper.chat(data, sessionStore.currentUserId.value) }
        )

    override suspend fun clearMessages(chatId: String): KhResult<Unit> =
        executor.unitCall { chatApi.clearMessages(chatId) }

    override suspend fun participants(chatId: String): KhResult<List<User>> =
        executor.call(
            block = { chatApi.participants(chatId) },
            transform = { data ->
                val ids = mapper.ids(data)
                directory.putChatParticipants(chatId, ids)
                ids.mapNotNull { directory.resolve(it) }
            }
        )

    override suspend fun participantIds(chatId: String): KhResult<List<String>> =
        executor.call(
            block = { chatApi.participants(chatId) },
            transform = { data ->
                val ids = mapper.ids(data)
                directory.putChatParticipants(chatId, ids)
                ids
            }
        )

    override suspend fun addParticipant(chatId: String, userId: String): KhResult<Chat> =
        executor.call(
            block = { chatApi.addParticipant(chatId, AddParticipantRequest(userId)) },
            transform = { data -> mapper.chat(data, sessionStore.currentUserId.value) }
        )

    override suspend fun removeParticipant(chatId: String, userId: String): KhResult<Unit> =
        executor.unitCall { chatApi.removeParticipant(chatId, userId) }

    override suspend fun promote(chatId: String, userId: String): KhResult<Unit> =
        executor.unitCall { chatApi.promote(chatId, userId) }

    override suspend fun demote(chatId: String, userId: String): KhResult<Unit> =
        executor.unitCall { chatApi.demote(chatId, userId) }

    override suspend fun unreadCount(chatId: String): KhResult<Int> =
        executor.call(
            block = { chatApi.unread(chatId) },
            transform = { data -> mapper.unreadCount(data) }
        )

    override suspend fun mute(chatId: String, muted: Boolean): KhResult<Unit> =
        if (muted) {
            executor.unitCall { chatApi.mute(chatId) }
        } else {
            executor.unitCall { chatApi.unmute(chatId) }
        }

    override suspend fun pin(chatId: String, messageId: String, pinned: Boolean): KhResult<Unit> =
        if (pinned) {
            executor.unitCall { chatApi.pin(chatId, messageId) }
        } else {
            executor.unitCall { chatApi.unpin(chatId, messageId) }
        }

    override suspend fun editMessage(messageId: String, text: String): KhResult<Message> =
        executor.call(
            block = { messageApi.edit(messageId, EditMessageRequest(text.trim())) },
            transform = { data -> mapper.message(data)?.withResolvedMedia() }
        )

    override suspend fun deleteMessage(messageId: String): KhResult<Unit> =
        executor.unitCall { messageApi.delete(messageId) }

    override suspend fun deleteMessageForAll(chatId: String, messageId: String): KhResult<Unit> =
        executor.unitCall { messageApi.deleteForAll(chatId, messageId) }

    override suspend fun forwardMessage(messageId: String, chatId: String): KhResult<Message> =
        executor.call(
            block = { messageApi.forward(messageId, ForwardRequest(chatId)) },
            transform = { data -> mapper.message(data, chatId)?.withResolvedMedia() }
        )

    override suspend fun react(messageId: String, emoji: String): KhResult<Unit> =
        executor.unitCall { messageApi.react(messageId, ReactRequest(emoji)) }

    override suspend fun removeReaction(messageId: String, emoji: String): KhResult<Unit> =
        executor.unitCall { messageApi.removeReaction(messageId, emoji) }

    override suspend fun searchMessages(query: String): KhResult<List<Message>> =
        executor.call(
            block = { messageApi.search(query.trim()) },
            transform = { data -> mapper.messages(data).map { it.withResolvedMedia() } }
        )

    override suspend fun searchMessagesInChat(chatId: String, query: String): KhResult<List<Message>> =
        executor.call(
            block = { messageApi.searchInChat(chatId, query.trim()) },
            transform = { data -> mapper.messages(data, chatId).map { it.withResolvedMedia() } }
        )

    override suspend fun pinnedMessages(chatId: String, limit: Int): KhResult<List<Message>> =
        executor.call(
            block = { messageApi.pinned(chatId, limit) },
            transform = { data -> mapper.messages(data, chatId).map { it.withResolvedMedia() } }
        )

    override suspend fun mediaMessages(chatId: String, limit: Int): KhResult<List<Message>> =
        executor.call(
            block = { messageApi.media(chatId, limit) },
            transform = { data -> mapper.messages(data, chatId).map { it.withResolvedMedia() } }
        )

    private fun Message.withResolvedMedia(): Message {
        val resolved = mapper.absoluteUrl(mediaUrl)
        val resolvedAvatar = mapper.absoluteUrl(senderAvatar)
        if (resolved == mediaUrl && resolvedAvatar == senderAvatar) return this
        return copy(mediaUrl = resolved, senderAvatar = resolvedAvatar)
    }

    private fun resolveAbsoluteUrl(raw: String): String = mapper.absoluteUrl(raw) ?: raw
}
