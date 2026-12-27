package com.example.network.gotravel.dto

import com.google.gson.annotations.SerializedName

/**
 * Общий конверт ответа GoTravel API.
 *
 * Сервер ВСЕГДА отвечает в таком виде:
 * ```json
 * { "success": true, "data": {...}, "meta": {...} }
 * { "success": false, "error": "insufficient role" }
 * ```
 *
 * Поэтому любой запрос в [com.example.network.gotravel.service.GotravelApiService]
 * возвращает [GotravelResponse] с нужным типом внутри.
 */
data class GotravelResponse<T>(
    val success: Boolean = false,
    val data: T? = null,
    val error: String? = null,
    val meta: GotravelMeta? = null
)

/**
 * Метаданные пагинации. Поля отличаются у разных ручек:
 *  - списки: `page`, `page_size`, `total`, `total_pages`
 *  - история логинов: `limit`, `offset`, `total`
 *  - источники: `count`
 */
data class GotravelMeta(
    val page: Int? = null,
    @SerializedName("page_size") val pageSize: Int? = null,
    val total: Int? = null,
    @SerializedName("total_pages") val totalPages: Int? = null,
    val limit: Int? = null,
    val offset: Int? = null,
    val count: Int? = null
)

/** Ответ ручек-действий (delete/update/cancel): `{"success":true,"data":{"message":"removed"}}`. */
data class MessageDto(
    val message: String? = null
)

data class HealthDto(
    val status: String? = null,
    val db: String? = null,
    val env: String? = null,
    /** Сервер может вернуть строку вида "12m2s" или число секунд. */
    val uptime: com.google.gson.JsonElement? = null,
    val version: String? = null
)
