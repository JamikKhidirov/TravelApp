package com.example.khlink.core.data.remote.api

import com.example.khlink.core.network.JsonEnvelope
import com.example.khlink.core.data.remote.dto.AddContactRequest
import com.example.khlink.core.data.remote.dto.SyncContactsRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

/** Контакты и заявки в контакты. */
interface ContactApi {

    @GET("contacts")
    suspend fun contacts(): JsonEnvelope

    @POST("contacts")
    suspend fun add(@Body request: AddContactRequest): JsonEnvelope

    @GET("contacts/requests")
    suspend fun requests(): JsonEnvelope

    @POST("contacts/{user_id}/accept")
    suspend fun accept(@Path("user_id") userId: String): JsonEnvelope

    @DELETE("contacts/{user_id}")
    suspend fun remove(@Path("user_id") userId: String): JsonEnvelope

    @GET("contacts/{user_id}")
    suspend fun contact(@Path("user_id") userId: String): JsonEnvelope

    @POST("contacts/sync")
    suspend fun sync(@Body request: SyncContactsRequest): JsonEnvelope

    @POST("contacts/{user_id}/block")
    suspend fun block(@Path("user_id") userId: String): JsonEnvelope
}
