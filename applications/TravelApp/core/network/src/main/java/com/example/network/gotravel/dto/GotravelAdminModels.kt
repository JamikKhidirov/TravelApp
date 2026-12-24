package com.example.network.gotravel.dto

import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

/*
 * Модели АДМИНСКОГО контура GoTravel.
 *
 * Часть ответов (например /admin/stats) сервер отдаёт без описанной схемы,
 * поэтому они принимаются как JsonObject и показываются в UI как есть —
 * так админка не падает при добавлении новых полей на сервере.
 */

/** Одна задача синхронизации каталога. */
data class SyncJobDto(
    val id: String? = null,
    val source: String? = null,
    /** pending | running | completed | failed */
    val status: String? = null,
    val records: Int? = null,
    val error: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

/** Блоки пользователя. */
data class AdminBlockUserRequest(
    val reason: String? = null
)

/** Назначение партнёра заказу (ABAC). */
data class AdminAssignPartnerRequest(
    @SerializedName("partner_id") val partnerId: String
)

/**
 * Запрос push-рассылки.
 * user_id = null и platform = null означают «всем устройствам».
 */
data class AdminPushRequest(
    @SerializedName("user_id") val userId: String? = null,
    /** ios | android | web */
    val platform: String? = null,
    val title: String,
    val body: String,
    val data: Map<String, String>? = null
)

// --- агрегированная статистика безопасности ---

data class AdminSecurityStatsDto(
    @SerializedName("events_24h") val events24h: Int? = null,
    @SerializedName("successful_logins_24h") val successfulLogins24h: Int? = null,
    @SerializedName("failed_logins_24h") val failedLogins24h: Int? = null,
    @SerializedName("blocked_logins_24h") val blockedLogins24h: Int? = null,
    @SerializedName("unique_ips_24h") val uniqueIps24h: Int? = null,
    @SerializedName("active_sessions") val activeSessions: Int? = null,
    @SerializedName("total_devices") val totalDevices: Int? = null,
    @SerializedName("blocked_users") val blockedUsers: Int? = null,
    @SerializedName("top_ips") val topIps: List<IpCountDto>? = null,
    @SerializedName("top_devices") val topDevices: List<AdminTopDeviceDto>? = null,
    @SerializedName("events_by_day") val eventsByDay: List<AdminEventsByDayDto>? = null
)

data class AdminTopDeviceDto(
    val device: String? = null,
    val platform: String? = null,
    val count: Int? = null
)

data class AdminEventsByDayDto(
    val day: String? = null,
    val success: Int? = null,
    val failed: Int? = null
)

/** Ответ `/admin/security/stats`: окно + вложенная статистика. */
data class AdminSecurityStatsResponse(
    @SerializedName("window_hours") val windowHours: Int? = null,
    val since: String? = null,
    val stats: AdminSecurityStatsDto? = null
)

/** Провайдер push (форма ответа не описана в Swagger). */
typealias AdminJson = JsonObject
