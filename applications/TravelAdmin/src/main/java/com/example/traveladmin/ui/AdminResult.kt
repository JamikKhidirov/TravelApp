package com.example.traveladmin.ui

import com.example.network.gotravel.result.GotravelResult

/*
 * Короткие помощники для GotravelResult.
 *
 * Без них в StateFlow-обновлениях пришлось бы каждый раз писать
 * громоздкий when, а `as? GotravelResult.Success` теряет тип данных.
 */

fun <T> GotravelResult<T>.dataOrNull(): T? = when (this) {
    is GotravelResult.Success -> data
    is GotravelResult.Failure -> null
}

fun <T> GotravelResult<T>.failureMessage(): String? = when (this) {
    is GotravelResult.Failure -> message
    is GotravelResult.Success -> null
}
