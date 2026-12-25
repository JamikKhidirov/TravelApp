package com.example.network.gotravel

import com.example.network.BuildConfig

/**
 * Единственное место, где задаётся адрес GoTravel API.
 *
 * Значение приходит из Gradle-свойства `gotravel.baseUrl` (см. build.gradle.kts
 * модуля core:network и gradle.properties), поэтому адрес можно поменять
 * без правки кода:
 *
 *  - Реальный телефон и Android Emulator в одной сети -> http://192.168.31.15:8080/
 *  - Android Emulator (через localhost ПК)            -> http://10.0.2.2:8080/
 *  - Genymotion                                       -> http://10.0.3.2:8080/
 *
 *  ВАЖНО: Retrofit требует, чтобы baseUrl заканчивался на "/".
 *  Все эндпоинты в [com.example.network.gotravel.service.GotravelAuthApi]
 *  указаны БЕЗ ведущего "/", поэтому они "приклеиваются" к базе:
 *  baseUrl + "api/v1/destinations" = http://10.0.2.2:8080/api/v1/destinations
 */
object GotravelConfig {

    private const val FALLBACK_BASE_URL = "http://192.168.31.15:8080/"

    /** Итоговый адрес сервера, всегда с завершающим слешем. */
    val baseUrl: String = normalizeBaseUrl(BuildConfig.GOTRAVEL_BASE_URL)

    /** Приводит адрес к виду, который принимает Retrofit (со слешем в конце). */
    fun normalizeBaseUrl(raw: String?): String {
        val trimmed = raw?.trim().orEmpty().ifBlank { FALLBACK_BASE_URL }
        return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
    }

    /** Адрес WebSocket-хаба GoTravel: http(s) -> ws(s), путь /ws добавляет клиент. */
    fun webSocketBaseUrl(baseUrl: String = this.baseUrl): String {
        val trimmed = normalizeBaseUrl(baseUrl).removeSuffix("/")
        return when {
            trimmed.startsWith("https://") -> "wss://" + trimmed.removePrefix("https://")
            trimmed.startsWith("http://") -> "ws://" + trimmed.removePrefix("http://")
            else -> trimmed
        }
    }

    /** Сколько минут живёт access_token (из документации: expires_in = 1800 сек). */
    const val ACCESS_TOKEN_TTL_MINUTES = 30

    /** Retrofit-таймауты: каталог иногда отвечает долго (агрегация внешних источников). */
    const val CONNECT_TIMEOUT_SECONDS = 30L
    const val READ_TIMEOUT_SECONDS = 60L
}
