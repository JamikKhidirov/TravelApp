package com.example.khlink.data.repository

import com.example.khlink.core.network.ApiExecutor
import com.example.khlink.core.network.KhResult
import com.example.khlink.core.network.SessionStore
import com.example.khlink.data.mapper.KhLinkMapper
import com.example.khlink.data.remote.api.ChatApi
import com.example.khlink.data.remote.dto.CreatePrivateChatRequest
import com.example.khlink.data.remote.dto.SendMessageRequest
import com.example.khlink.domain.model.Chat
import com.example.khlink.domain.model.Message
import com.example.khlink.domain.model.User
import com.example.khlink.domain.repository.ChatRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val chatApi: ChatApi,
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
            transform = { data -> mapper.messages(data, chatId) }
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
}
