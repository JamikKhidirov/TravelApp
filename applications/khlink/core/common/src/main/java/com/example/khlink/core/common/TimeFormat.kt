package com.example.khlink.core.common

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/*
 * Форматирование дат без java.time (minSdk 24).
 * Сервер присылает RFC3339/ISO-8601 строки, пробуем несколько шаблонов.
 */

private val INPUT_PATTERNS = listOf(
    "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
    "yyyy-MM-dd'T'HH:mm:ssXXX",
    "yyyy-MM-dd'T'HH:mm:ss.SSSX",
    "yyyy-MM-dd'T'HH:mm:ssX",
    "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
    "yyyy-MM-dd'T'HH:mm:ssZ",
    "yyyy-MM-dd HH:mm:ss",
    "yyyy-MM-dd"
)

private val RU = Locale("ru", "RU")

private fun String?.parseDate(): Date? {
    val raw = this?.trim().orEmpty()
    if (raw.isBlank()) return null

    for (pattern in INPUT_PATTERNS) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = true
                timeZone = TimeZone.getDefault()
            }.parse(raw)
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}

fun String?.asClock(): String {
    val date = parseDate() ?: return ""
    return SimpleDateFormat("HH:mm", RU).format(date)
}

fun String?.asChatTime(): String {
    val date = parseDate() ?: return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { time = date }

    val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)

    return when {
        sameYear && dayDiff == 0 -> SimpleDateFormat("HH:mm", RU).format(date)
        sameYear && dayDiff == 1 -> "вчера"
        sameYear && dayDiff in 2..6 -> SimpleDateFormat("EE", RU).format(date)
        sameYear -> SimpleDateFormat("dd.MM", RU).format(date)
        else -> SimpleDateFormat("dd.MM.yy", RU).format(date)
    }
}

fun String?.asDayLabel(): String {
    val date = parseDate() ?: return "Сегодня"
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { time = date }
    val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - then.get(Calendar.DAY_OF_YEAR)

    return when {
        sameYear && dayDiff == 0 -> "Сегодня"
        sameYear && dayDiff == 1 -> "Вчера"
        sameYear -> SimpleDateFormat("d MMMM", RU).format(date)
        else -> SimpleDateFormat("d MMMM yyyy", RU).format(date)
    }
}

fun String?.asFullDateTime(): String {
    val date = parseDate() ?: return ""
    return SimpleDateFormat("d MMMM, HH:mm", RU).format(date)
}

fun String?.asLastSeen(): String {
    val date = parseDate() ?: return "не в сети"
    val now = System.currentTimeMillis()
    val diff = now - date.time
    val nowCal = Calendar.getInstance()
    val thenCal = Calendar.getInstance().apply { time = date }
    val sameYear = nowCal.get(Calendar.YEAR) == thenCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - thenCal.get(Calendar.DAY_OF_YEAR)
    val time = SimpleDateFormat("HH:mm", RU).format(date)
    return when {
        diff in 0 until 60_000 -> "был(а) только что"
        diff in 0 until 3_600_000 -> "был(а) ${diff / 60_000} мин назад"
        sameYear && dayDiff == 0 -> "был(а) сегодня в $time"
        sameYear && dayDiff == 1 -> "был(а) вчера в $time"
        sameYear -> "был(а) ${SimpleDateFormat("d MMMM", RU).format(date)} в $time"
        else -> "был(а) ${SimpleDateFormat("d MMMM yyyy", RU).format(date)} в $time"
    }
}

fun Int?.asDuration(): String {
    val total = this ?: return ""
    if (total <= 0) return ""
    val minutes = total / 60
    val seconds = total % 60
    return if (minutes >= 60) {
        val hours = minutes / 60
        val rest = minutes % 60
        "%d:%02d:%02d".format(hours, rest, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun String?.initials(): String {
    val source = this?.trim().orEmpty()
    if (source.isBlank()) return "K"
    return source
        .split(" ", "_", ".")
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "K" }
}
