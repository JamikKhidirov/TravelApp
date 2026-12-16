package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import com.example.khlink.core.data.remote.dto.AddParticipantRequest
import com.example.khlink.core.data.remote.dto.CreateGroupChatRequest
import com.example.khlink.core.data.remote.dto.CreatePrivateChatRequest
import com.example.khlink.core.data.remote.dto.MarkReadRequest
import com.example.khlink.core.data.remote.dto.SendMessageRequest
import com.example.khlink.core.data.remote.dto.UpdateChatRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Чаты: список, создание, участники, сообщения внутри чата, прочтение. */
interface ChatApi {

    @GET("chats")
    suspend fun chats(): JsonEnvelope

    @GET("chats/search")
    suspend fun searchChats(@Query("q") query: String): JsonEnvelope

    @GET("chats/{chat_id}")
    suspend fun chat(@Path("chat_id") chatId: String): JsonEnvelope

    @PUT("chats/{chat_id}")
    suspend fun updateChat(
        @Path("chat_id") chatId: String,
        @Body request: UpdateChatRequest
    ): JsonEnvelope

    @POST("chats/private")
    suspend fun createPrivateChat(@Body request: CreatePrivateChatRequest): JsonEnvelope

    @POST("chats/group")
    suspend fun createGroupChat(@Body request: CreateGroupChatRequest): JsonEnvelope

    @POST("chats/{chat_id}/leave")
    suspend fun leave(@Path("chat_id") chatId: String): JsonEnvelope

    @POST("chats/{chat_id}/e2ee/enable")
    suspend fun enableE2ee(@Path("chat_id") chatId: String): JsonEnvelope

    @GET("chats/{chat_id}/messages")
    suspend fun messages(
        @Path("chat_id") chatId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): JsonEnvelope

    @POST("chats/{chat_id}/messages")
    suspend fun sendMessage(
        @Path("chat_id") chatId: String,
        @Body request: SendMessageRequest
    ): JsonEnvelope

    @DELETE("chats/{chat_id}/messages")
    suspend fun clearMessages(@Path("chat_id") chatId: String): JsonEnvelope

    /** Jeogram-Go требует непустой message_ids; пустой список вернёт 422. */
    @POST("chats/{chat_id}/read")
    suspend fun markRead(
        @Path("chat_id") chatId: String,
        @Body request: MarkReadRequest
    ): JsonEnvelope

    @POST("chats/{chat_id}/typing")
    suspend fun typing(@Path("chat_id") chatId: String): JsonEnvelope

    @GET("chats/{chat_id}/participants")
    suspend fun participants(@Path("chat_id") chatId: String): JsonEnvelope

    @POST("chats/{chat_id}/participants")
    suspend fun addParticipant(
        @Path("chat_id") chatId: String,
        @Body request: AddParticipantRequest
    ): JsonEnvelope

    @DELETE("chats/{chat_id}/participants/{user_id}")
    suspend fun removeParticipant(
        @Path("chat_id") chatId: String,
        @Path("user_id") userId: String
    ): JsonEnvelope

    @POST("chats/{chat_id}/participants/{user_id}/promote")
    suspend fun promote(
        @Path("chat_id") chatId: String,
        @Path("user_id") userId: String
    ): JsonEnvelope

    @POST("chats/{chat_id}/participants/{user_id}/demote")
    suspend fun demote(
        @Path("chat_id") chatId: String,
        @Path("user_id") userId: String
    ): JsonEnvelope

    @GET("chats/{chat_id}/unread")
    suspend fun unread(@Path("chat_id") chatId: String): JsonEnvelope

    @POST("chats/{chat_id}/mute")
    suspend fun mute(@Path("chat_id") chatId: String): JsonEnvelope

    @DELETE("chats/{chat_id}/mute")
    suspend fun unmute(@Path("chat_id") chatId: String): JsonEnvelope

    @POST("chats/{chat_id}/pin/{message_id}")
    suspend fun pin(
        @Path("chat_id") chatId: String,
        @Path("message_id") messageId: String
    ): JsonEnvelope

    @DELETE("chats/{chat_id}/pin/{message_id}")
    suspend fun unpin(
        @Path("chat_id") chatId: String,
        @Path("message_id") messageId: String
    ): JsonEnvelope
}
