package com.example.traveladmin.ui

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import java.util.Locale

/*
 * Форматирование значений для админского UI.
 *
 * minSdk = 24, поэтому java.time недоступен: ISO-строки режем вручную,
 * как и в клиентском приложении. Так даты выглядят одинаково во всём проекте.
 */

private val prettyGson = GsonBuilder()
    .setPrettyPrinting()
    .disableHtmlEscaping()
    .create()

fun String?.orDash(): String = if (this.isNullOrBlank()) "—" else this

fun String?.adminDateTime(): String {
    if (this.isNullOrBlank() || length < 16) return "—"
    val date = substring(0, 10).split("-")
    if (date.size != 3) return this
    return "${date[2]}.${date[1]}.${date[0]} ${substring(11, 16)}"
}

fun String?.adminDate(): String {
    if (this.isNullOrBlank() || length < 10) return "—"
    val date = substring(0, 10).split("-")
    if (date.size != 3) return this
    return "${date[2]}.${date[1]}.${date[0]}"
}

fun Double?.adminMoney(currency: String? = null): String {
    if (this == null) return "—"
    val whole = String.format(Locale.US, "%,.2f", this).replace(',', ' ')
    return if (currency.isNullOrBlank()) whole else "$whole $currency"
}

fun Int?.orZero(): String = (this ?: 0).toString()

fun Boolean?.yesNo(): String = when (this) {
    true -> "Да"
    false -> "Нет"
    null -> "—"
}

fun String.blankToNull(): String? = trim().takeIf { it.isNotBlank() }

/** Читаемый заголовок для JSON-ключей без схемы (сервер может добавить новые поля). */
fun humanKey(key: String): String = when (key.lowercase()) {
    "users" -> "Пользователи"
    "tours" -> "Туры"
    "orders" -> "Заказы"
    "destinations" -> "Направления"
    "vouchers" -> "Ваучеры"
    "tickets" -> "Билеты"
    "sessions" -> "Сессии"
    "devices" -> "Устройства"
    "events" -> "События"
    "reviews" -> "Отзывы"
    "partners" -> "Партнёры"
    "payments" -> "Платежи"
    "total" -> "Всего"
    "active" -> "Активные"
    "blocked" -> "Заблокированные"
    "pending" -> "В ожидании"
    "paid" -> "Оплаченные"
    "cancelled" -> "Отменённые"
    "completed" -> "Завершённые"
    "uptime" -> "Аптайм"
    "status" -> "Статус"
    "version" -> "Версия"
    "provider" -> "Провайдер"
    "enabled" -> "Включён"
    "configured" -> "Настроен"
    "healthy" -> "Здоров"
    else -> key.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

/** Верхнеуровневые примитивы ответа — из них собираем плитки статистики. */
fun JsonObject.scalarStats(): List<Pair<String, String>> =
    entrySet()
        .filter { (_, value) -> value.isJsonPrimitive }
        .map { (key, value) -> humanKey(key) to value.asString }
        .sortedBy { it.first }

fun JsonObject?.prettyJson(): String = this?.let { prettyGson.toJson(it) } ?: "—"

fun String?.orderStatusRu(): String = when (this) {
    "pending" -> "В ожидании"
    "paid" -> "Оплачен"
    "cancelled" -> "Отменён"
    "completed" -> "Завершён"
    else -> orDash()
}

fun String?.roleRu(): String = when (this) {
    "admin" -> "Администратор"
    "partner" -> "Партнёр"
    "guide" -> "Гид"
    "user" -> "Турист"
    else -> orDash()
}

fun String?.eventRu(): String = when (this) {
    "login_success" -> "Вход"
    "login_failed" -> "Неудачный вход"
    "register" -> "Регистрация"
    "logout" -> "Выход"
    "logout_all" -> "Выход со всех устройств"
    "blocked" -> "Блокировка"
    "token_refresh" -> "Обновление токена"
    else -> orDash()
}

fun String?.syncStatusRu(): String = when (this) {
    "pending" -> "В очереди"
    "running" -> "Выполняется"
    "completed" -> "Завершена"
    "failed" -> "Ошибка"
    else -> orDash()
}

/** Первые буквы имени для аватара-заглушки. */
fun initials(firstName: String?, lastName: String?, email: String?): String {
    val a = firstName?.trim()?.firstOrNull()
    val b = lastName?.trim()?.firstOrNull()
    if (a != null && b != null) return "$a$b".uppercase()
    if (a != null) return a.uppercase()
    return email?.trim()?.firstOrNull()?.uppercase() ?: "?"
}
