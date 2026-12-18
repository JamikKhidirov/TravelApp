package com.example.khlink.core.network

import com.google.gson.JsonParser
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single-flight обновление access/refresh пары Jeogram-Go.
 *
 * Используется и HTTP-интерцептором, и WebSocket-транспортом. Если несколько
 * запросов одновременно получили 401, обновление выполняется один раз, а
 * остальные потоки просто получают уже обновлённый access-токен.
 */
@Singleton
class TokenRefresher @Inject constructor(
    private val sessionStore: SessionStore
) {
    private val lock = Any()
    private val plainClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    /**
     * @param failedToken токен, с которым запрос получил 401. Если в хранилище
     * уже лежит другой токен, повторный refresh не выполняется.
     * @return актуальный access-токен или null, если сессия недействительна.
     */
    fun refreshIfNeeded(failedToken: String?): String? = synchronized(lock) {
        val currentAccess = sessionStore.accessToken()
        if (!currentAccess.isNullOrBlank() && currentAccess != failedToken) {
            return currentAccess
        }
        val refresh = sessionStore.refreshToken()
        if (refresh.isNullOrBlank()) {
            sessionStore.clear()
            return null
        }
        val baseUrl = KhLinkConfig.baseUrl.let { if (it.endsWith("/")) it else "$it/" }
        val body = """{"refresh_token":${quote(refresh)}}"""
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("${baseUrl}auth/refresh")
            .post(body)
            .build()
        val newTokens = runCatching {
            plainClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                val text = response.body?.string().orEmpty()
                parseTokens(text)
            }
        }.getOrNull()
        if (newTokens?.first.isNullOrBlank()) {
            sessionStore.clear()
            return null
        }
        sessionStore.saveTokens(newTokens.first, newTokens.second ?: refresh)
        newTokens.first
    }

    /** Принудительное обновление (например, после 401 на WebSocket). */
    fun forceRefresh(): String? = synchronized(lock) {
        val refresh = sessionStore.refreshToken() ?: run {
            sessionStore.clear()
            return null
        }
        val baseUrl = KhLinkConfig.baseUrl.let { if (it.endsWith("/")) it else "$it/" }
        val body = """{"refresh_token":${quote(refresh)}}"""
            .toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url("${baseUrl}auth/refresh")
            .post(body)
            .build()
        val newTokens = runCatching {
            plainClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use null
                parseTokens(response.body?.string().orEmpty())
            }
        }.getOrNull()
        if (newTokens?.first.isNullOrBlank()) {
            sessionStore.clear()
            return null
        }
        sessionStore.saveTokens(newTokens.first, newTokens.second ?: refresh)
        newTokens.first
    }

    private fun parseTokens(text: String): Pair<String?, String?>? {
        val root = runCatching { JsonParser.parseString(text).asJsonObject }.getOrNull() ?: return null
        val data = root.getAsJsonObject("data") ?: root
        val tokens = data.getAsJsonObject("tokens")
        val access = sequenceOf(
            data.stringAny("access_token", "accessToken", "token"),
            tokens?.stringAny("access_token", "accessToken", "token")
        ).firstOrNull { !it.isNullOrBlank() }
        val newRefresh = sequenceOf(
            data.stringAny("refresh_token", "refreshToken"),
            tokens?.stringAny("refresh_token", "refreshToken")
        ).firstOrNull { !it.isNullOrBlank() }
        return access to newRefresh
    }

    private fun quote(value: String): String =
        "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}
