package com.example.common

import kotlinx.serialization.Serializable


@Serializable
sealed interface ScreenDestination {


    @Serializable
    data object HomeRoot: ScreenDestination

    @Serializable
    data object HomeScreen: ScreenDestination


    @Serializable
    data object SearchScreen: ScreenDestination

    /**
     * ЕДИНЫЙ роут фичи GoTravel.
     *
     * Снаружи (в главном NavHost) виден только он — один переход.
     * Внутри него работает собственный NavHost со всеми экранами:
     * регистрация, направления, туры, билеты, корзина, заказы, безопасность.
     */
    @Serializable
    data object GotravelRoot : ScreenDestination
}