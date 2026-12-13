package com.example.gotravel

import kotlinx.serialization.Serializable

/**
 * ВНУТРЕННИЕ роуты фичи GoTravel.
 *
 * Снаружи (в главном NavHost приложения) есть только один роут —
 * [com.example.common.ScreenDestination.GotravelRoot]. Всё остальное
 * живёт в собственном NavHost этой фичи, поэтому главное меню приложения
 * не засоряется десятком маршрутов.
 */
@Serializable
sealed interface GotravelRoute {

    /** Стартовый экран-меню со ссылками на все разделы. */
    @Serializable
    data object Hub : GotravelRoute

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

    /** Билеты: самолёт / поезд / автобус. */
    @Serializable
    data object Tickets : GotravelRoute

    /** Корзина и оформление заказа. */
    @Serializable
    data object Cart : GotravelRoute

    /** Заказы пользователя. */
    @Serializable
    data object Orders : GotravelRoute

    /** Профиль + сессии/устройства (безопасность). */
    @Serializable
    data object Security : GotravelRoute
}
