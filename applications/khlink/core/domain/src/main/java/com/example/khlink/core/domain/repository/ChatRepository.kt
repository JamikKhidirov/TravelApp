package com.example.khlink.core.domain.repository

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageType
import com.example.khlink.core.domain.model.User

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

    suspend fun sendMediaMessage(
        chatId: String,
        type: MessageType,
        text: String,
        mediaUrl: String?
    ): KhResult<Message>

    suspend fun uploadMedia(
        type: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): KhResult<String>

    suspend fun markRead(chatId: String): KhResult<Unit>

    suspend fun typing(chatId: String): KhResult<Unit>

    suspend fun createPrivateChat(userId: String): KhResult<Chat>

    suspend fun participants(chatId: String): KhResult<List<User>>

    suspend fun mute(chatId: String, muted: Boolean): KhResult<Unit>
}
