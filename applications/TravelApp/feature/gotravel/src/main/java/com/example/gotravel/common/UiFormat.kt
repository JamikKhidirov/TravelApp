package com.example.gotravel.common

import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor

/*
 * Форматирование значений для UI.
 *
 * Даты приходят строками ISO-8601 ("2027-08-14T12:31:18.212328Z").
 * java.time доступен только с API 26, а minSdk = 24, поэтому разбираем
 * строку вручную — этого достаточно для отображения.
 */

/** 1955.0 + "USD" -> "1 955 USD", 977.5 -> "977.50 USD" */
fun Double?.asMoney(currency: String? = null): String {
    if (this == null) return "-"
    val isWhole = abs(this - floor(this)) < 0.005
    val pattern = if (isWhole) "%,.0f" else "%,.2f"
    val whole = String.format(Locale.US, pattern, this).replace(',', ' ')
    return if (currency.isNullOrBlank()) whole else "$whole $currency"
}

fun Int?.asMoney(currency: String? = null): String = this?.toDouble().asMoney(currency)

/** "2027-08-14T12:31:18.212328Z" -> "14.08.2027 12:31" */
fun String?.asDateTime(): String {
    if (this.isNullOrBlank() || length < 16) return "-"
    val date = substring(0, 10).split("-")
    if (date.size != 3) return this
    val time = substring(11, 16)
    return "${date[2]}.${date[1]}.${date[0]} $time"
}

/** "2027-08-14T12:31:18.212328Z" -> "12:31" */
fun String?.asTime(): String {
    if (this.isNullOrBlank() || length < 16) return "-"
    return substring(11, 16)
}

/** "2027-08-14T12:31:18Z" -> "14.08.2027" */
fun String?.asDate(): String {
    if (this.isNullOrBlank() || length < 10) return "-"
    val date = substring(0, 10).split("-")
    if (date.size != 3) return this
    return "${date[2]}.${date[1]}.${date[0]}"
}

/** "2027-08-14T12:31:18.212328Z" -> "14 авг" (короткая дата для карточек). */
fun String?.asShortDate(): String {
    if (this.isNullOrBlank() || length < 10) return "-"
    val parts = substring(0, 10).split("-")
    if (parts.size != 3) return this
    val month = parts[1].toIntOrNull()?.let { index ->
        MONTHS_SHORT.getOrNull(index - 1)
    } ?: parts[1]
    val day = parts[2].toIntOrNull()?.toString() ?: parts[2]
    return "$day $month"
}

private val MONTHS_SHORT = listOf(
    "янв", "фев", "мар", "апр", "мая", "июн",
    "июл", "авг", "сен", "окт", "ноя", "дек"
)

/** pending | paid | cancelled | completed -> по-русски */
fun String?.orderStatusRu(): String = when (this) {
    "pending" -> "Ожидает оплаты"
    "paid" -> "Оплачен"
    "cancelled" -> "Отменён"
    "completed" -> "Завершён"
    else -> this ?: "-"
}

/** flight | train | bus -> по-русски */
fun String?.ticketTypeRu(): String = when (this) {
    "flight" -> "Самолёт"
    "train" -> "Поезд"
    "bus" -> "Автобус"
    else -> this?.replaceFirstChar { it.uppercase() } ?: "Билет"
}

/** Класс обслуживания из API -> человекочитаемо. */
fun String?.travelClassRu(): String? = when (this?.lowercase()) {
    null, "" -> null
    "economy" -> "Эконом"
    "business" -> "Бизнес"
    "first" -> "Первый класс"
    "second" -> "Второй класс"
    "comfort", "comfort+" -> "Комфорт"
    "standard" -> "Стандарт"
    else -> replaceFirstChar { it.uppercase() }
}

fun Int?.asStars(): String {
    val value = this ?: return "-"
    return "★".repeat(value.coerceIn(0, 5)) + "☆".repeat((5 - value.coerceIn(0, 5)))
}

/** Склонение существительных: 1 день / 2 дня / 5 дней. */
fun pluralRu(count: Int, one: String, few: String, many: String): String {
    val mod100 = abs(count) % 100
    val mod10 = mod100 % 10
    return when {
        mod100 in 11..14 -> many
        mod10 == 1 -> one
        mod10 in 2..4 -> few
        else -> many
    }
}

fun daysRu(days: Int?): String {
    if (days == null || days <= 0) return "Длительность не указана"
    return "$days ${pluralRu(days, "день", "дня", "дней")}"
}

fun nightsRu(nights: Int?): String {
    if (nights == null || nights <= 0) return "0 ночей"
    return "$nights ${pluralRu(nights, "ночь", "ночи", "ночей")}"
}
