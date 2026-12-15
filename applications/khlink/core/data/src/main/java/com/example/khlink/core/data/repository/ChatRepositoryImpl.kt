package com.example.khlink.core.data.repository

import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.common.KhResult
import com.example.khlink.core.network.KhLinkConfig
import com.example.khlink.core.network.SessionStore
import com.example.khlink.core.data.mapper.KhLinkMapper
import com.example.khlink.core.data.remote.api.ChatApi
import com.example.khlink.core.data.remote.api.MediaApi
import com.example.khlink.core.data.remote.dto.CreatePrivateChatRequest
import com.example.khlink.core.data.remote.dto.SendMessageRequest
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageType
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.repository.ChatRepository
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val chatApi: ChatApi,
    private val mediaApi: MediaApi,
    private val executor: ApiExecutor,
    private val mapper: KhLinkMapper,
    private val sessionStore: SessionStore
) : ChatRepository {

    override suspend fun chats(): KhResult<List<Chat>> =
        executor.call(
            block = { chatApi.chats() },
            transform = { data -> mapper.chats(data, sessionStore.currentUserId.value) }
        )

    override suspend fun searchChats(query: String): KhResult<List<Chat>> =
        executor.call(
            block = { chatApi.searchChats(query.trim()) },
            transform = { data -> mapper.chats(data, sessionStore.currentUserId.value) }
        )

    override suspend fun chat(chatId: String): KhResult<Chat> =
        executor.call(
            block = { chatApi.chat(chatId) },
            transform = { data -> mapper.chat(data, sessionStore.currentUserId.value) }
        )

    override suspend fun messages(
        chatId: String,
        limit: Int,
        offset: Int
    ): KhResult<List<Message>> =
        executor.call(
            block = { chatApi.messages(chatId = chatId, limit = limit, offset = offset) },
            transform = { data -> mapper.messages(data, chatId).map { it.withResolvedMedia() } }
        )

    override suspend fun sendMessage(chatId: String, text: String): KhResult<Message> =
        executor.call(
            block = {
                chatApi.sendMessage(
                    chatId = chatId,
                    request = SendMessageRequest(
                        chatId = chatId,
                        type = "text",
                        text = text.trim()
                    )
                )
            },
            transform = { data -> mapper.message(data, chatId) }
        )

    override suspend fun sendMediaMessage(
        chatId: String,
        type: MessageType,
        text: String,
        mediaUrl: String?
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
                        mediaUrl = mediaUrl?.trim()?.takeIf { it.isNotBlank() }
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
                mediaApi.upload(
                    type = type.toRequestBody("text/plain".toMediaType()),
                    file = filePart
                )
            },
            transform = { data ->
                mapper.uploadedMediaUrl(data)?.let(::resolveAbsoluteUrl)
            }
        )

    override suspend fun markRead(chatId: String): KhResult<Unit> =
        executor.unitCall { chatApi.markRead(chatId) }

    override suspend fun typing(chatId: String): KhResult<Unit> =
        executor.unitCall { chatApi.typing(chatId) }

    override suspend fun createPrivateChat(userId: String): KhResult<Chat> =
        executor.call(
            block = { chatApi.createPrivateChat(CreatePrivateChatRequest(userId)) },
            transform = { data -> mapper.chat(data, sessionStore.currentUserId.value) }
        )

    override suspend fun participants(chatId: String): KhResult<List<User>> =
        executor.call(
            block = { chatApi.participants(chatId) },
            transform = { data -> mapper.users(data) }
        )

    override suspend fun mute(chatId: String, muted: Boolean): KhResult<Unit> =
        if (muted) {
            executor.unitCall { chatApi.mute(chatId) }
        } else {
            executor.unitCall { chatApi.unmute(chatId) }
        }

    private fun Message.withResolvedMedia(): Message {
        val raw = mediaUrl ?: return this
        if (raw.isBlank() || raw.startsWith("http://") || raw.startsWith("https://")) return this
        return copy(mediaUrl = resolveAbsoluteUrl(raw))
    }

    private fun resolveAbsoluteUrl(raw: String): String {
        if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
        val base = KhLinkConfig.baseUrl.let { if (it.endsWith("/")) it else "$it/" }
        return base + raw.trimStart('/')
    }
}
