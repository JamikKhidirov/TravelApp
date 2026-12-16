package com.example.khlink.core.domain.usecase

import com.example.khlink.core.common.KhResult
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.Message
import com.example.khlink.core.domain.model.MessageType
import com.example.khlink.core.domain.model.User
import com.example.khlink.core.domain.repository.ChatRepository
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
    suspend operator fun invoke(
        chatId: String,
        text: String,
        replyTo: String? = null,
        scheduledAt: String? = null
    ): KhResult<Message> = repository.sendMessage(chatId, text, replyTo, scheduledAt)
}

class SendMediaMessageUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(
        chatId: String,
        type: MessageType,
        text: String,
        mediaUrl: String?,
        replyTo: String? = null
    ): KhResult<Message> = repository.sendMediaMessage(chatId, type, text, mediaUrl, replyTo)
}

class UploadMediaUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(
        type: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): KhResult<String> = repository.uploadMedia(type, fileName, mimeType, bytes)
}

class MarkChatReadUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String, messageIds: List<String> = emptyList()): KhResult<Unit> =
        repository.markRead(chatId, messageIds)
}

class MarkMessageReadUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(messageId: String): KhResult<Unit> =
        repository.markMessageRead(messageId)
}

class TypingUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String): KhResult<Unit> = repository.typing(chatId)
}

class StartPrivateChatUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(userId: String): KhResult<Chat> =
        repository.createPrivateChat(userId)
}

class CreateGroupChatUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(
        title: String,
        participantIds: List<String>,
        avatarUrl: String? = null
    ): KhResult<Chat> = repository.createGroupChat(title, participantIds, avatarUrl)
}

class UpdateChatUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String, title: String?, avatarUrl: String?): KhResult<Chat> =
        repository.updateChat(chatId, title, avatarUrl)
}

class LeaveChatUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String): KhResult<Unit> = repository.leaveChat(chatId)
}

class ClearChatUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String): KhResult<Unit> = repository.clearMessages(chatId)
}

class GetChatParticipantsUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String): KhResult<List<User>> =
        repository.participants(chatId)
}

class AddParticipantUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String, userId: String): KhResult<Chat> =
        repository.addParticipant(chatId, userId)
}

class RemoveParticipantUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String, userId: String): KhResult<Unit> =
        repository.removeParticipant(chatId, userId)
}

class PinMessageUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String, messageId: String, pinned: Boolean): KhResult<Unit> =
        repository.pin(chatId, messageId, pinned)
}

class EditMessageUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(messageId: String, text: String): KhResult<Message> =
        repository.editMessage(messageId, text)
}

class DeleteMessageUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(messageId: String): KhResult<Unit> =
        repository.deleteMessage(messageId)
}

class DeleteMessageForAllUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String, messageId: String): KhResult<Unit> =
        repository.deleteMessageForAll(chatId, messageId)
}

class ForwardMessageUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(messageId: String, chatId: String): KhResult<Message> =
        repository.forwardMessage(messageId, chatId)
}

class ReactMessageUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(messageId: String, emoji: String): KhResult<Unit> =
        repository.react(messageId, emoji)
}

class RemoveReactionUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(messageId: String, emoji: String): KhResult<Unit> =
        repository.removeReaction(messageId, emoji)
}

class SearchMessagesUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(query: String): KhResult<List<Message>> =
        repository.searchMessages(query)
}

class SearchMessagesInChatUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String, query: String): KhResult<List<Message>> =
        repository.searchMessagesInChat(chatId, query)
}

class GetPinnedMessagesUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String, limit: Int = 50): KhResult<List<Message>> =
        repository.pinnedMessages(chatId, limit)
}

class GetMediaMessagesUseCase @Inject constructor(
    private val repository: ChatRepository
) {
    suspend operator fun invoke(chatId: String, limit: Int = 50): KhResult<List<Message>> =
        repository.mediaMessages(chatId, limit)
}
