package com.example.gotravel.common

import java.util.Locale

/*
 * Форматирование значений для UI.
 *
 * Даты сервер отдаёт ISO-8601 строками ("2027-08-14T12:31:18.212328Z").
 * java.time доступен только с API 26, а minSdk = 24, поэтому не тянем
 * десугаринг и просто красиво нарезаем строку.
 */

/** 1955.0 + "USD" -> "1 955 USD" */
fun Double?.asMoney(currency: String? = null): String {
    if (this == null) return "—"
    val whole = String.format(Locale.US, "%,.2f", this).replace(',', ' ')
    return if (currency.isNullOrBlank()) whole else "$whole $currency"
}

fun Int?.asMoney(currency: String? = null): String = this?.toDouble().asMoney(currency)

/** "2027-08-14T12:31:18.212328Z" -> "14.08.2027 12:31" */
fun String?.asDateTime(): String {
    if (this.isNullOrBlank() || length < 16) return "—"
    val date = substring(0, 10).split("-")
    if (date.size != 3) return this
    val time = substring(11, 16)
    return "${date[2]}.${date[1]}.${date[0]} $time"
}

/** "2027-08-14T12:31:18Z" -> "14.08.2027" */
fun String?.asDate(): String {
    if (this.isNullOrBlank() || length < 10) return "—"
    val date = substring(0, 10).split("-")
    if (date.size != 3) return this
    return "${date[2]}.${date[1]}.${date[0]}"
}

/** pending | paid | cancelled | completed -> по-русски */
fun String?.orderStatusRu(): String = when (this) {
    "pending" -> "Ожидает оплаты"
    "paid" -> "Оплачен"
    "cancelled" -> "Отменён"
    "completed" -> "Завершён"
    else -> this ?: "—"
}

/** flight | train | bus -> по-русски + иконка-эмодзи для простоты. */
fun String?.ticketTypeRu(): String = when (this) {
    "flight" -> "✈️ Самолёт"
    "train" -> "🚆 Поезд"
    "bus" -> "🚌 Автобус"
    else -> this ?: "—"
}

fun Int?.asStars(): String {
    val value = this ?: return "—"
    return "★".repeat(value.coerceIn(0, 5))
}
