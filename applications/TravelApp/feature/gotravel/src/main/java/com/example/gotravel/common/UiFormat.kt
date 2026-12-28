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

/** Курс пересчёта цен каталога (API хранит суммы в долларах) в рубли. */
const val USD_TO_RUB = 92.5

/** Переводит сумму в рублях (введённую пользователем) обратно в доллары для API. */
fun rubToUsd(rub: Double): Double = rub / USD_TO_RUB

/** 1955.0 USD -> "180 838 ₽"; суммы в RUB не пересчитываются. */
fun Double?.asRub(currency: String? = null): String {
    if (this == null) return "-"
    val rub = if (currency.equals("RUB", ignoreCase = true)) this else this * USD_TO_RUB
    val rounded = kotlin.math.round(rub).toLong()
    val grouped = String.format(Locale.US, "%,d", rounded).replace(',', '\u00A0')
    return "$grouped\u00A0₽"
}

fun Int?.asRub(currency: String? = null): String = this?.toDouble().asRub(currency)

/** Совместимость со старым именем: все цены в интерфейсе показываются в рублях. */
fun Double?.asMoney(currency: String? = null): String = asRub(currency)

fun Int?.asMoney(currency: String? = null): String = asRub(currency)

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

/**
 * Разница между отправлением и прибытием в формате «2 ч 15 мин».
 * Строки ISO-8601 разбираем вручную (minSdk 24), время считаем в UTC,
 * чтобы не зависеть от часового пояса устройства.
 */
fun travelDuration(departureAt: String?, arrivalAt: String?): String? {
    val dep = parseIsoUtcMillis(departureAt) ?: return null
    val arr = parseIsoUtcMillis(arrivalAt) ?: return null
    val diffMinutes = ((arr - dep) / 60_000L).takeIf { it > 0 } ?: return null
    val hours = diffMinutes / 60
    val minutes = (diffMinutes % 60).toInt()
    val days = hours / 24
    val restHours = (hours % 24).toInt()
    return buildString {
        if (days > 0) append("$days ${pluralRu(days.toInt(), "день", "дня", "дней")} ")
        if (restHours > 0) append("$restHours ч ")
        if (minutes > 0 || (days == 0L && restHours == 0)) append("$minutes мин")
    }.trim()
}

private fun parseIsoUtcMillis(value: String?): Long? {
    if (value.isNullOrBlank() || value.length < 16) return null
    val date = value.substring(0, 10).split("-")
    val time = value.substring(11, 16).split(":")
    if (date.size != 3 || time.size != 2) return null
    val year = date[0].toIntOrNull() ?: return null
    val month = date[1].toIntOrNull() ?: return null
    val day = date[2].toIntOrNull() ?: return null
    val hour = time[0].toIntOrNull() ?: return null
    val minute = time[1].toIntOrNull() ?: return null
    val calendar = java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC"))
    calendar.clear()
    calendar.set(year, month - 1, day, hour, minute, 0)
    return calendar.timeInMillis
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
