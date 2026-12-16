package com.example.network.gotravel.interceptors

import android.os.Build
import com.example.network.gotravel.GotravelConfig
import com.example.network.gotravel.auth.GotravelTokenStore
import com.example.network.gotravel.dto.RefreshRequest
import com.example.network.gotravel.dto.TokenPairDto
import com.google.gson.Gson
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.util.concurrent.TimeUnit

/**
 * Подставляет `Authorization: Bearer <access_token>` во все запросы GoTravel,
 * а при ответе 401 один раз обновляет пару токенов через `/api/v1/auth/refresh`
 * и повторяет исходный запрос.
 *
 * Обновление single-flight: несколько параллельных 401 ждут один запрос
 * refresh (ротация refresh_token не должна выполняться дважды — старый токен
 * сразу становится невалидным). При неудачном refresh локальная сессия
 * очищается, чтобы UI показал экран входа.
 */
class GotravelAuthInterceptor(
    private val tokenStore: GotravelTokenStore,
    private val baseUrl: String = GotravelConfig.baseUrl,
    private val gson: Gson = Gson(),
    private val refreshClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(GotravelConfig.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(GotravelConfig.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()
) : Interceptor {

    private val refreshLock = Any()

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val isRefreshCall = original.url.encodedPath.endsWith("/auth/refresh")
        val usedToken = tokenStore.accessToken()?.takeIf { it.isNotBlank() }

        val request = original.newBuilder()
            .header("Accept", "application/json")
            .applyDeviceHeaders()
            .apply {
                if (!isRefreshCall && usedToken != null) {
                    header("Authorization", "Bearer $usedToken")
                }
            }
            .build()

        val response = chain.proceed(request)
        if (response.code != 401 || isRefreshCall) return response
        if (original.header(RETRY_HEADER) != null) return response

        val refreshToken = tokenStore.refreshToken()?.takeIf { it.isNotBlank() } ?: return response

        val newAccessToken = synchronized(refreshLock) {
            val currentAccess = tokenStore.accessToken()
            // Пока ждали блокировку, другой запрос уже обновил пару.
            if (!currentAccess.isNullOrBlank() && currentAccess != usedToken) {
                currentAccess
            } else {
                refreshTokens(refreshToken)
            }
        } ?: return response

        response.close()
        val retry = original.newBuilder()
            .header(RETRY_HEADER, "1")
            .header("Accept", "application/json")
            .applyDeviceHeaders()
            .header("Authorization", "Bearer $newAccessToken")
            .build()
        return chain.proceed(retry)
    }

    private fun Request.Builder.applyDeviceHeaders(): Request.Builder {
        val model = Build.MODEL?.takeIf { it.isNotBlank() }?.let { "Android $it" } ?: "Android device"
        return header("X-Device-Platform", "android")
            .header("X-Device-Name", model)
    }

    /** Должен вызываться под [refreshLock]. Возвращает новый access_token или null. */
    private fun refreshTokens(fallbackRefreshToken: String): String? {
        // Другой поток мог успеть ротировать refresh_token до входа в блокировку.
        val refreshToken = tokenStore.refreshToken()?.takeIf { it.isNotBlank() } ?: fallbackRefreshToken
        val url = GotravelConfig.normalizeBaseUrl(baseUrl) + "api/v1/auth/refresh"
        val body = gson.toJson(RefreshRequest(refreshToken))
            .toRequestBody(JSON_MEDIA_TYPE)

        return try {
            val request = Request.Builder()
                .url(url)
                .post(body)
                .header("Accept", "application/json")
                .header("X-Device-Platform", "android")
                .build()

            refreshClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    tokenStore.clear()
                    return null
                }
                val envelope = runCatching {
                    gson.fromJson(raw, RefreshEnvelope::class.java)
                }.getOrNull()
                val pair = envelope?.data
                val access = pair?.accessToken ?: pair?.token
                if (envelope?.success == true && pair != null && !access.isNullOrBlank()) {
                    tokenStore.saveTokens(pair)
                    access
                } else {
                    tokenStore.clear()
                    null
                }
            }
        } catch (_: Exception) {
            tokenStore.clear()
            null
        }
    }

    private data class RefreshEnvelope(
        val success: Boolean = false,
        val data: TokenPairDto? = null,
        val error: String? = null
    )

    private companion object {
        const val RETRY_HEADER = "X-Gotravel-Retry"
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
