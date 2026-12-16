package com.example.telegram.sender

import com.example.telegram.api.TelegramApiService
import javax.inject.Inject


class LocationSender @Inject constructor(
    private val telegramApi: TelegramApiService
) {
    suspend fun sendLocationToBot(lat: Double, lon: Double, chatId: String): Result<Unit> {
        return try {
            val response = telegramApi.sendLocation(chatId, lat, lon)
            if (response.ok) Result.success(Unit)
            else Result.failure(Exception(response.description ?: "Telegram API error"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}