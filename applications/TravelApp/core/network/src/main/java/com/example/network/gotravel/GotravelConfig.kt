package com.example.network.gotravel

import com.example.network.BuildConfig

/**
 * Единственное место, где задаётся адрес GoTravel API.
 *
 * Значение приходит из Gradle-свойства `gotravel.baseUrl` (см. build.gradle.kts
 * модуля core:network и gradle.properties), поэтому адрес можно поменять
 * без правки кода:
 *
 *  - Android Emulator     -> http://10.0.2.2:8080/   (10.0.2.2 = "localhost" компьютера)
 *  - Реальный телефон     -> http://<IP-компьютера>:8080/  (например http://192.168.31.15:8080/)
 *  - Genymotion           -> http://10.0.3.2:8080/
 *
 *  ВАЖНО: Retrofit требует, чтобы baseUrl заканчивался на "/".
 *  Все эндпоинты в [com.example.network.gotravel.service.GotravelApiService]
 *  указаны БЕЗ ведущего "/", поэтому они "приклеиваются" к базе:
 *  baseUrl + "api/v1/destinations" = http://10.0.2.2:8080/api/v1/destinations
 */
object GotravelConfig {

    /** Итоговый адрес сервера, всегда с завершающим слешем. */
    val baseUrl: String = BuildConfig.GOTRAVEL_BASE_URL.let {
        if (it.endsWith("/")) it else "$it/"
    }

    /** Сколько минут живёт access_token (из документации: expires_in = 1800 сек). */
    const val ACCESS_TOKEN_TTL_MINUTES = 30

    /** Retrofit-таймауты: каталог иногда отвечает долго (агрегация внешних источников). */
    const val CONNECT_TIMEOUT_SECONDS = 30L
    const val READ_TIMEOUT_SECONDS = 60L
}
