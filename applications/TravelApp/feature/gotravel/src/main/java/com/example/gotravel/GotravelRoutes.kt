package com.example.gotravel

import kotlinx.serialization.Serializable

/**
 * ВНУТРЕННИЕ роуты фичи GoTravel.
 *
 * Снаружи GoTravel открывается отдельной Activity, а внутри живёт
 * собственный NavHost со всеми экранами и нижней навигацией.
 */
@Serializable
sealed interface GotravelRoute {

    /** Главная лента: направления, туры и билеты с сервера. */
    @Serializable
    data object Home : GotravelRoute

    /** Регистрация / вход. */
    @Serializable
    data object Auth : GotravelRoute

    /** Направления (города). */
    @Serializable
    data object Destinations : GotravelRoute

    /**
     * Туры. Можно открыть все, либо туры конкретного направления
     * (тогда передаём [destinationId] и название города для заголовка).
     */
    @Serializable
    data class Tours(
        val destinationId: String? = null,
        val city: String? = null
    ) : GotravelRoute

    /** Детали тура + отзывы + добавление в корзину. */
    @Serializable
    data class TourDetail(val tourId: String) : GotravelRoute

    /**
     * Билеты: самолёт / поезд / автобус.
     * Можно передать готовый маршрут «Откуда → Куда» с главной.
     */
    @Serializable
    data class Tickets(
        val origin: String? = null,
        val destination: String? = null
    ) : GotravelRoute

    /** Подробная карточка билета (GET /tickets/{id}). */
    @Serializable
    data class TicketDetail(val ticketId: String) : GotravelRoute

    /** Подробная карточка готового предложения (GET /vouchers/{id}). */
    @Serializable
    data class VoucherDetail(val voucherId: String) : GotravelRoute

    /** Подробная карточка направления (GET /destinations/{id}). */
    @Serializable
    data class DestinationDetail(
        val destinationId: String,
        val city: String? = null
    ) : GotravelRoute

    /** Корзина и оформление заказа. */
    @Serializable
    data object Cart : GotravelRoute

    /** Заказы пользователя. */
    @Serializable
    data object Orders : GotravelRoute

    /** Детальная карточка заказа: платежи, оплата, отмена, смена статуса. */
    @Serializable
    data class OrderDetail(val orderId: String) : GotravelRoute

    /** Профиль + сессии/устройства (безопасность). */
    @Serializable
    data object Security : GotravelRoute

    /** Детальная карточка устройства (GET /auth/devices/{id}). */
    @Serializable
    data class DeviceDetail(val deviceId: String) : GotravelRoute

    /** Хаб дополнительных разделов приложения. */
    @Serializable
    data object More : GotravelRoute

    /** Лента событий каталога (GET /api/v1/events). */
    @Serializable
    data object Events : GotravelRoute

    /** Ключи доступа Passkeys (WebAuthn). */
    @Serializable
    data object Passkeys : GotravelRoute

    /** OAuth2 / OIDC-песочница: authorize, token (PKCE), userinfo, discovery, jwks, revoke. */
    @Serializable
    data object Developer : GotravelRoute

    /** Админ-панель (доступна только роли admin). */
    @Serializable
    data object Admin : GotravelRoute

    /** Диагностика: health, источники, журнал синхронизаций. */
    @Serializable
    data object Diagnostics : GotravelRoute

    /** Realtime-хаб (/ws): подключение, комнаты, геолокация, сообщения. */
    @Serializable
    data object Realtime : GotravelRoute
}
