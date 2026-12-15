package com.example.khlink.core.network

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

/**
 * Конверт всех ответов khLink:
 * { "success": true, "data": ..., "error": {...}, "meta": {...} }
 */
data class ApiEnvelope<T>(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("data") val data: T? = null,
    @SerializedName("error") val error: ApiErrorDto? = null,
    @SerializedName("meta") val meta: MetaDto? = null
)

data class ApiErrorDto(
    @SerializedName("code") val code: String? = null,
    @SerializedName("message") val message: String? = null
)

data class MetaDto(
    @SerializedName("page") val page: Int? = null,
    @SerializedName("limit") val limit: Int? = null,
    @SerializedName("total") val total: Int? = null
)

/** Удобный алиас для ручек, где структура data заранее неизвестна. */
typealias JsonEnvelope = ApiEnvelope<JsonElement>
