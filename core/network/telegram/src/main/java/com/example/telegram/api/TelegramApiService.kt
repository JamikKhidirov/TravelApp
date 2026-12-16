package com.example.telegram.api

import com.example.telegram.data.TelegramResponse
import retrofit2.http.POST
import retrofit2.http.Query


interface TelegramApiService {

    @POST("sendLocation")
    suspend fun sendLocation(
        @Query("chat_id") chatId: String,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double
    ): TelegramResponse
}