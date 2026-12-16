package com.example.network.gotravel

import jakarta.inject.Qualifier

/**
 * Маркер для зависимостей GoTravel API.
 *
 * Нужен, потому что в проекте уже есть несколько Retrofit-инстансов
 * (Sputnik, WeGo CITIES, WeGo ATTRACTION). Без квалификатора Hilt
 * не поймёт, какой именно OkHttpClient/Retrofit отдать в [GotravelApiService].
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class GotravelApi
