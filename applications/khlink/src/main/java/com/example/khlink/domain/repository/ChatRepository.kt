package com.example.khlink.domain.repository

import com.example.khlink.core.network.KhResult
import com.example.khlink.domain.model.Chat
import com.example.khlink.domain.model.Message
import com.example.khlink.domain.model.User

interface ChatRepository {
    suspend fun chats(): KhResult<List<Chat>>

    suspend fun searchChats(query: String): KhResult<List<Chat>>

    suspend fun chat(chatId: String): KhResult<Chat>

    suspend fun messages(
        chatId: String,
        limit: Int = 50,
        offset: Int = 0
    ): KhResult<List<Message>>

    suspend fun sendMessage(chatId: String, text: String): KhResult<Message>

    suspend fun markRead(chatId: String): KhResult<Unit>

    suspend fun typing(chatId: String): KhResult<Unit>

    suspend fun createPrivateChat(userId: String): KhResult<Chat>

    suspend fun participants(chatId: String): KhResult<List<User>>

    suspend fun mute(chatId: String, muted: Boolean): KhResult<Unit>
}
