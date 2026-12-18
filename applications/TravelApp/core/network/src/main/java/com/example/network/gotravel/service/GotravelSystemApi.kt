package com.example.network.gotravel.service

import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.HealthDto
import com.example.network.gotravel.dto.SourceDto
import retrofit2.http.GET

/**
 * СЛУЖЕБНЫЕ РУЧКИ: состояние сервера и список источников каталога.
 * Нужны для «диагностики»: настройка URL, проверка, что сервер вообще жив.
 */
@GotravelApi
interface GotravelSystemApi {

    @GET("health")
    suspend fun health(): GotravelResponse<HealthDto>

    @GET("api/v1/health")
    suspend fun healthVersioned(): GotravelResponse<HealthDto>

    @GET("api/v1/sources")
    suspend fun getSources(): GotravelResponse<List<SourceDto>>
}
