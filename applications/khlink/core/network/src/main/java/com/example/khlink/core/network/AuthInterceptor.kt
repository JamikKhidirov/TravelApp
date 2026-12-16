package com.example.khlink.core.network

import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Подставляет `Authorization: Bearer <access_token>` и при 401 один раз
 * обновляет пару токенов через `/auth/refresh`, после чего повторяет запрос.
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val sessionStore: SessionStore,
    private val tokenRefresher: TokenRefresher
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val path = request.url.encodedPath

        if (isPublicPath(path)) return chain.proceed(request)

        val token = sessionStore.accessToken()
        val authorized = request.withBearer(token)
        val response = chain.proceed(authorized)

        if (response.code != 401) return response
        if (request.header("X-KhLink-Retry") == "1") return response

        val newToken = tokenRefresher.refreshIfNeeded(token) ?: return response
        response.close()
        val retried = request.newBuilder()
            .header("X-KhLink-Retry", "1")
            .removeHeader("Authorization")
            .apply {
                if (!newToken.isNullOrBlank()) header("Authorization", "Bearer $newToken")
            }
            .build()
        return chain.proceed(retried)
    }

    private fun isPublicPath(path: String): Boolean = PUBLIC_SUFFIXES.any { path.endsWith(it) }

    private fun okhttp3.Request.withBearer(token: String?): okhttp3.Request {
        if (token.isNullOrBlank()) return this
        return newBuilder()
            .header("Authorization", "Bearer $token")
            .build()
    }

    private companion object {
        val PUBLIC_SUFFIXES = listOf(
            "/auth/login",
            "/auth/register",
            "/auth/refresh",
            "/auth/forgot-password",
            "/auth/reset-password",
            "/auth/request-otp",
            "/auth/verify-otp",
            "/auth/2fa/verify"
        )
    }
}
