package com.example.khlink.domain.usecase

import com.example.khlink.core.network.KhResult
import com.example.khlink.domain.model.Chat
import com.example.khlink.domain.model.Message
import com.example.khlink.domain.model.User
import com.example.khlink.domain.repository.ChatRepository
import javax.inject.Inject

class GetChatsUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(): KhResult<List<Chat>> = repository.chats()
}

class SearchChatsUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(query: String): KhResult<List<Chat>> =
        repository.searchChats(query)
}

class GetChatUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String): KhResult<Chat> = repository.chat(chatId)
}

class GetMessagesUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(
        chatId: String,
        limit: Int = 50,
        offset: Int = 0
    ): KhResult<List<Message>> = repository.messages(chatId, limit, offset)
}

class SendMessageUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String, text: String): KhResult<Message> =
        repository.sendMessage(chatId, text)
}

class MarkChatReadUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String): KhResult<Unit> = repository.markRead(chatId)
}

class StartPrivateChatUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(userId: String): KhResult<Chat> =
        repository.createPrivateChat(userId)
}

class GetChatParticipantsUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String): KhResult<List<User>> =
        repository.participants(chatId)
}
