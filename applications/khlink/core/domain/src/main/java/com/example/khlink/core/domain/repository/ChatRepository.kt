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

    suspend fun sendMessage(
        chatId: String,
        text: String,
        replyTo: String? = null,
        scheduledAt: String? = null
    ): KhResult<Message>

    suspend fun sendMediaMessage(
        chatId: String,
        type: MessageType,
        text: String,
        mediaUrl: String?,
        replyTo: String? = null
    ): KhResult<Message>

    suspend fun uploadMedia(
        type: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): KhResult<String>

    suspend fun markRead(chatId: String, messageIds: List<String> = emptyList()): KhResult<Unit>

    suspend fun markMessageRead(messageId: String): KhResult<Unit>

    suspend fun typing(chatId: String): KhResult<Unit>

    suspend fun createPrivateChat(userId: String): KhResult<Chat>

    suspend fun createGroupChat(
        title: String,
        participantIds: List<String>,
        avatarUrl: String? = null
    ): KhResult<Chat>

    suspend fun updateChat(chatId: String, title: String?, avatarUrl: String?): KhResult<Chat>

    suspend fun leaveChat(chatId: String): KhResult<Unit>

    suspend fun enableE2ee(chatId: String): KhResult<Chat>

    suspend fun clearMessages(chatId: String): KhResult<Unit>

    suspend fun participants(chatId: String): KhResult<List<User>>

    suspend fun participantIds(chatId: String): KhResult<List<String>>

    suspend fun addParticipant(chatId: String, userId: String): KhResult<Chat>

    suspend fun removeParticipant(chatId: String, userId: String): KhResult<Unit>

    suspend fun promote(chatId: String, userId: String): KhResult<Unit>

    suspend fun demote(chatId: String, userId: String): KhResult<Unit>

    suspend fun unreadCount(chatId: String): KhResult<Int>

    suspend fun mute(chatId: String, muted: Boolean): KhResult<Unit>

    suspend fun pin(chatId: String, messageId: String, pinned: Boolean): KhResult<Unit>

    suspend fun editMessage(messageId: String, text: String): KhResult<Message>

    suspend fun deleteMessage(messageId: String): KhResult<Unit>

    suspend fun deleteMessageForAll(chatId: String, messageId: String): KhResult<Unit>

    suspend fun forwardMessage(messageId: String, chatId: String): KhResult<Message>

    suspend fun react(messageId: String, emoji: String): KhResult<Unit>

    suspend fun removeReaction(messageId: String, emoji: String): KhResult<Unit>

    suspend fun searchMessages(query: String): KhResult<List<Message>>

    suspend fun searchMessagesInChat(chatId: String, query: String): KhResult<List<Message>>

    suspend fun pinnedMessages(chatId: String, limit: Int = 50): KhResult<List<Message>>

    suspend fun mediaMessages(chatId: String, limit: Int = 50): KhResult<List<Message>>
}
