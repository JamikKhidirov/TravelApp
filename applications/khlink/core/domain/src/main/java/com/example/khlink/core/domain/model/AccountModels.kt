package com.example.khlink.core.domain.model

/** Активная/историческая сессия пользователя (GET /auth/sessions). */
data class AuthSessionInfo(
    val id: String,
    val deviceInfo: String? = null,
    val ipAddress: String? = null,
    val userAgent: String? = null,
    val createdAt: String? = null,
    val expiresAt: String? = null,
    val revoked: Boolean = false,
    val current: Boolean = false
)

/** Ответ POST /auth/2fa/enable. */
data class TwoFactorSetup(
    val secret: String? = null,
    val otpauthUrl: String? = null
)

/** Push-устройство пользователя (GET /user/devices). */
data class DeviceInfo(
    val platform: String = "",
    val deviceModel: String? = null,
    val osVersion: String? = null,
    val appVersion: String? = null,
    val updatedAt: String? = null
)

/** Конфигурация WebRTC для звонков (GET /calls/ice-servers). */
data class CallIceConfig(
    val iceServers: List<Map<String, Any?>> = emptyList(),
    val recordingEnabled: Boolean = false
)
