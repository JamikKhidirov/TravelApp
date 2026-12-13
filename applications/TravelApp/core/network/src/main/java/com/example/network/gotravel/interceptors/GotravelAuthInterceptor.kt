package com.example.network.gotravel.interceptors

import com.example.network.gotravel.auth.GotravelTokenStore
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Подставляет `Authorization: Bearer <access_token>` во все запросы GoTravel
 * (если токен сохранён) и просит JSON-ответ.
 *
 * Если токена нет — заголовок не добавляется, публичные ручки
 * (destinations/tours/tickets) продолжат работать без авторизации.
 */
class GotravelAuthInterceptor(
    private val tokenStore: GotravelTokenStore
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val builder = original.newBuilder()
            .header("Accept", "application/json")

        tokenStore.accessToken()
            ?.takeIf { it.isNotBlank() }
            ?.let { token ->
                builder.header("Authorization", "Bearer $token")
            }

        return chain.proceed(builder.build())
    }
}
