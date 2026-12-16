package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import com.example.khlink.core.data.remote.dto.EditMessageRequest
import com.example.khlink.core.data.remote.dto.ForwardRequest
import com.example.khlink.core.data.remote.dto.ReactRequest
import com.example.khlink.core.data.remote.dto.SendMessageRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Сообщения: отправка, редактирование, реакции, пересылка, поиск, закрепления. */
interface MessageApi {

    @POST("messages")
    suspend fun send(@Body request: SendMessageRequest): JsonEnvelope

    @GET("messages/{id}")
    suspend fun message(@Path("id") messageId: String): JsonEnvelope

    @PUT("messages/{id}")
    suspend fun edit(
        @Path("id") messageId: String,
        @Body request: EditMessageRequest
    ): JsonEnvelope

    @DELETE("messages/{id}")
    suspend fun delete(@Path("id") messageId: String): JsonEnvelope

    @DELETE("chats/{chat_id}/messages/{id}/admin")
    suspend fun deleteForAll(
        @Path("chat_id") chatId: String,
        @Path("id") messageId: String
    ): JsonEnvelope

    @POST("messages/{id}/forward")
    suspend fun forward(
        @Path("id") messageId: String,
        @Body request: ForwardRequest
    ): JsonEnvelope

    @GET("messages/{id}/reactions")
    suspend fun reactions(@Path("id") messageId: String): JsonEnvelope

    @POST("messages/{id}/reactions")
    suspend fun react(
        @Path("id") messageId: String,
        @Body request: ReactRequest
    ): JsonEnvelope

    @DELETE("messages/{id}/reactions")
    suspend fun removeReaction(
        @Path("id") messageId: String,
        @Query("emoji") emoji: String
    ): JsonEnvelope

    @POST("messages/{id}/read")
    suspend fun markRead(@Path("id") messageId: String): JsonEnvelope

    @GET("messages/search")
    suspend fun search(@Query("q") query: String): JsonEnvelope

    @GET("chats/{chat_id}/messages/search")
    suspend fun searchInChat(
        @Path("chat_id") chatId: String,
        @Query("q") query: String
    ): JsonEnvelope

    @GET("chats/{chat_id}/pinned")
    suspend fun pinned(
        @Path("chat_id") chatId: String,
        @Query("limit") limit: Int = 50
    ): JsonEnvelope

    @GET("chats/{chat_id}/media")
    suspend fun media(
        @Path("chat_id") chatId: String,
        @Query("limit") limit: Int = 50
    ): JsonEnvelope
}
