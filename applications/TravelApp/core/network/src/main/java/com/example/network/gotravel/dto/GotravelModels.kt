package com.example.network.gotravel.dto

import com.google.gson.annotations.SerializedName

/*
 * Модели данных GoTravel API.
 * Формы проверены реальными ответами dev-сервера (http://localhost:8080).
 * Все даты приходят строками ISO-8601, поэтому не парсим их в DTO,
 * а форматируем на слое UI.
 */

// ---------------------------------------------------------------------------
// Каталог
// ---------------------------------------------------------------------------

data class DestinationDto(
    val id: String? = null,
    val name: String? = null,
    val country: String? = null,
    val city: String? = null,
    val description: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    val rating: Double? = null,
    @SerializedName("price_from") val priceFrom: Double? = null,
    val currency: String? = null,
    val source: String? = null,
    @SerializedName("external_id") val externalId: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class TourDto(
    val id: String? = null,
    @SerializedName("destination_id") val destinationId: String? = null,
    val title: String? = null,
    val description: String? = null,
    val price: Double? = null,
    val currency: String? = null,
    @SerializedName("duration_days") val durationDays: Int? = null,
    @SerializedName("start_date") val startDate: String? = null,
    @SerializedName("end_date") val endDate: String? = null,
    val available: Boolean? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    val source: String? = null,
    @SerializedName("external_id") val externalId: String? = null,
    @SerializedName("owner_id") val ownerId: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class VoucherDto(
    val id: String? = null,
    val title: String? = null,
    val description: String? = null,
    @SerializedName("destination_id") val destinationId: String? = null,
    val price: Double? = null,
    val currency: String? = null,
    @SerializedName("duration_nights") val durationNights: Int? = null,
    @SerializedName("includes_flight") val includesFlight: Boolean? = null,
    @SerializedName("includes_hotel") val includesHotel: Boolean? = null,
    @SerializedName("includes_meal") val includesMeal: Boolean? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("is_active") val isActive: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class TicketDto(
    val id: String? = null,
    /** flight | train | bus */
    val type: String? = null,
    val provider: String? = null,
    @SerializedName("origin_city") val originCity: String? = null,
    @SerializedName("origin_country") val originCountry: String? = null,
    @SerializedName("destination_city") val destinationCity: String? = null,
    @SerializedName("destination_country") val destinationCountry: String? = null,
    @SerializedName("departure_at") val departureAt: String? = null,
    @SerializedName("arrival_at") val arrivalAt: String? = null,
    val price: Double? = null,
    val currency: String? = null,
    val carrier: String? = null,
    val number: String? = null,
    /** Поле называется `class` в JSON, в Kotlin это ключевое слово. */
    @SerializedName("class") val travelClass: String? = null,
    @SerializedName("available_seats") val availableSeats: Int? = null,
    val source: String? = null,
    @SerializedName("external_id") val externalId: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

/** Ответ `/api/v1/cities/{city}/packages`: всё, что сервер знает про город. */
data class CityPackagesDto(
    val city: String? = null,
    val destinations: List<DestinationDto>? = null,
    val tours: List<TourDto>? = null,
    val vouchers: List<VoucherDto>? = null,
    val tickets: List<TicketDto>? = null
)

// ---------------------------------------------------------------------------
// Пользователь и авторизация
// ---------------------------------------------------------------------------

data class UserDto(
    val id: String? = null,
    val email: String? = null,
    @SerializedName("first_name") val firstName: String? = null,
    @SerializedName("last_name") val lastName: String? = null,
    val phone: String? = null,
    /** user | guide | partner | admin */
    val role: String? = null,
    @SerializedName("mfa_enabled") val mfaEnabled: Boolean? = null,
    val blocked: Boolean? = null,
    @SerializedName("last_login_at") val lastLoginAt: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class TokenPairDto(
    @SerializedName("access_token") val accessToken: String? = null,
    /** Устаревший алиас access_token, сервер присылает оба. */
    val token: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("id_token") val idToken: String? = null,
    @SerializedName("token_type") val tokenType: String? = null,
    @SerializedName("expires_in") val expiresIn: Int? = null,
    @SerializedName("session_id") val sessionId: String? = null,
    @SerializedName("device_id") val deviceId: String? = null,
    val scope: String? = null
)

/**
 * Ответ login/register: `{"user": {...}, "tokens": {...}}`.
 * При включённой MFA login возвращает `{"mfa_required": true, "mfa_token": "...", "user_id": "..."}`
 * без пары токенов — вход завершается через `/api/v1/auth/login/mfa`.
 */
data class AuthResultDto(
    val user: UserDto? = null,
    /** Устаревший алиас tokens.access_token. */
    val token: String? = null,
    val tokens: TokenPairDto? = null,
    @SerializedName("mfa_required") val mfaRequired: Boolean? = null,
    @SerializedName("mfa_token") val mfaToken: String? = null,
    @SerializedName("user_id") val userId: String? = null
)

/** Ответ `/auth/me`. */
data class MeDto(
    val role: String? = null,
    @SerializedName("session_id") val sessionId: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    val user: UserDto? = null
)

data class MfaStatusDto(
    val configured: Boolean? = null,
    val enabled: Boolean? = null,
    val issuer: String? = null,
    val type: String? = null
)

/** Ответ `/auth/mfa/setup`. */
data class MfaSetupDto(
    val secret: String? = null,
    @SerializedName("otpauth_url") val otpauthUrl: String? = null,
    val issuer: String? = null,
    val digits: Int? = null,
    val period: Int? = null,
    val algorithm: String? = null,
    val instructions: String? = null
)

/** Push-токен устройства из `/api/v1/devices`. */
data class DeviceTokenDto(
    val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    val platform: String? = null,
    val token: String? = null,
    @SerializedName("app_version") val appVersion: String? = null,
    @SerializedName("is_active") val isActive: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

// ---------------------------------------------------------------------------
// Корзина / заказы / оплата
// ---------------------------------------------------------------------------

data class CartInfoDto(
    val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class CartItemDto(
    val id: String? = null,
    @SerializedName("cart_id") val cartId: String? = null,
    @SerializedName("tour_id") val tourId: String? = null,
    val quantity: Int? = null,
    @SerializedName("price_at_add") val priceAtAdd: Double? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

/** `/cart` возвращает `{"cart": {...}, "items": [...]}`, при пустой корзине items = null. */
data class CartDto(
    val cart: CartInfoDto? = null,
    val items: List<CartItemDto>? = null
)

data class OrderDto(
    val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("tour_id") val tourId: String? = null,
    @SerializedName("destination_id") val destinationId: String? = null,
    /** pending | paid | cancelled | completed */
    val status: String? = null,
    @SerializedName("total_price") val totalPrice: Double? = null,
    val currency: String? = null,
    @SerializedName("passenger_name") val passengerName: String? = null,
    @SerializedName("passenger_email") val passengerEmail: String? = null,
    @SerializedName("passenger_phone") val passengerPhone: String? = null,
    @SerializedName("travel_date") val travelDate: String? = null,
    val nights: Int? = null,
    val adults: Int? = null,
    val children: Int? = null,
    @SerializedName("partner_id") val partnerId: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class PaymentDto(
    val id: String? = null,
    @SerializedName("order_id") val orderId: String? = null,
    val amount: Double? = null,
    val currency: String? = null,
    /** pending | success | failed */
    val status: String? = null,
    val provider: String? = null,
    @SerializedName("transaction_id") val transactionId: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

// ---------------------------------------------------------------------------
// Отзывы
// ---------------------------------------------------------------------------

data class ReviewDto(
    val id: String? = null,
    @SerializedName("tour_id") val tourId: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    val rating: Int? = null,
    val comment: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

// ---------------------------------------------------------------------------
// Сессии / устройства / безопасность
// ---------------------------------------------------------------------------

data class SessionDto(
    val id: String? = null,
    val device: String? = null,
    @SerializedName("device_id") val deviceId: String? = null,
    @SerializedName("device_name") val deviceName: String? = null,
    /** ios | android | web */
    val platform: String? = null,
    val ip: String? = null,
    val ips: List<String>? = null,
    @SerializedName("last_ip") val lastIp: String? = null,
    @SerializedName("user_agent") val userAgent: String? = null,
    @SerializedName("login_at") val loginAt: String? = null,
    @SerializedName("last_seen_at") val lastSeenAt: String? = null,
    @SerializedName("expires_at") val expiresAt: String? = null,
    @SerializedName("revoked_at") val revokedAt: String? = null,
    @SerializedName("is_current") val isCurrent: Boolean? = null,
    @SerializedName("is_active") val isActive: Boolean? = null,
    @SerializedName("last_method") val lastMethod: String? = null,
    @SerializedName("request_count") val requestCount: Int? = null
)

data class SessionSummaryDto(
    @SerializedName("total_sessions") val totalSessions: Int? = null,
    @SerializedName("active_sessions") val activeSessions: Int? = null,
    val platforms: Map<String, Int>? = null,
    @SerializedName("unique_ips") val uniqueIps: List<String>? = null,
    @SerializedName("last_login_at") val lastLoginAt: String? = null,
    @SerializedName("last_activity_at") val lastActivityAt: String? = null,
    @SerializedName("current_session_id") val currentSessionId: String? = null
)

data class SessionsDto(
    val sessions: List<SessionDto>? = null,
    val summary: SessionSummaryDto? = null
)

data class DeviceDto(
    val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    val fingerprint: String? = null,
    val name: String? = null,
    val platform: String? = null,
    @SerializedName("user_agent") val userAgent: String? = null,
    @SerializedName("first_ip") val firstIp: String? = null,
    @SerializedName("last_ip") val lastIp: String? = null,
    @SerializedName("login_count") val loginCount: Int? = null,
    @SerializedName("first_seen_at") val firstSeenAt: String? = null,
    @SerializedName("last_seen_at") val lastSeenAt: String? = null,
    val trusted: Boolean? = null,
    val blocked: Boolean? = null,
    @SerializedName("active_sessions") val activeSessions: Int? = null,
    val current: Boolean? = null,
    val ips: List<String>? = null,
    @SerializedName("session_ids") val sessionIds: List<String>? = null
)

data class DevicesDto(
    val devices: List<DeviceDto>? = null,
    val total: Int? = null
)

data class AuthEventDto(
    val id: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    val email: String? = null,
    /** login_success | login_failed | register | logout ... */
    val event: String? = null,
    val success: Boolean? = null,
    val reason: String? = null,
    @SerializedName("session_id") val sessionId: String? = null,
    @SerializedName("device_id") val deviceId: String? = null,
    val ip: String? = null,
    @SerializedName("user_agent") val userAgent: String? = null,
    val platform: String? = null,
    @SerializedName("device_name") val deviceName: String? = null,
    @SerializedName("request_id") val requestId: String? = null,
    @SerializedName("created_at") val createdAt: String? = null
)

data class IpCountDto(
    val ip: String? = null,
    val count: Int? = null
)

data class SecuritySummaryDto(
    @SerializedName("total_devices") val totalDevices: Int? = null,
    @SerializedName("trusted_devices") val trustedDevices: Int? = null,
    @SerializedName("blocked_devices") val blockedDevices: Int? = null,
    @SerializedName("total_sessions") val totalSessions: Int? = null,
    @SerializedName("active_sessions") val activeSessions: Int? = null,
    @SerializedName("unique_ips") val uniqueIps: List<String>? = null,
    @SerializedName("last_login_at") val lastLoginAt: String? = null,
    @SerializedName("last_failed_login_at") val lastFailedLoginAt: String? = null,
    @SerializedName("successful_logins_24h") val successfulLogins24h: Int? = null,
    @SerializedName("failed_logins_24h") val failedLogins24h: Int? = null,
    @SerializedName("mfa_enabled") val mfaEnabled: Boolean? = null,
    val passkeys: Int? = null,
    @SerializedName("account_blocked") val accountBlocked: Boolean? = null,
    @SerializedName("recent_events") val recentEvents: List<AuthEventDto>? = null,
    @SerializedName("recent_ips") val recentIps: List<IpCountDto>? = null
)

/** `/auth/sessions/{id}/ips` */
data class SessionIpsDto(
    @SerializedName("session_id") val sessionId: String? = null,
    val ips: List<SessionIpDto>? = null
)

data class SessionIpDto(
    @SerializedName("session_id") val sessionId: String? = null,
    val ip: String? = null,
    @SerializedName("first_seen_at") val firstSeenAt: String? = null,
    @SerializedName("last_seen_at") val lastSeenAt: String? = null,
    @SerializedName("request_count") val requestCount: Int? = null
)

// ---------------------------------------------------------------------------
// Источники каталога / синхронизация
// ---------------------------------------------------------------------------

data class SourceDto(
    val name: String? = null,
    /** public-api | msp */
    val kind: String? = null,
    val description: String? = null,
    val url: String? = null,
    @SerializedName("requires_api_key") val requiresApiKey: Boolean? = null,
    val destinations: Boolean? = null,
    val tours: Boolean? = null,
    val tickets: Boolean? = null
)
