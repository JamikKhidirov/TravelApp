package com.example.gotravel.common

import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonNull

private val prettyGson = GsonBuilder().setPrettyPrinting().create()

/** Красивый отформатированный JSON для экранов диагностики и OAuth. */
fun prettyJson(element: JsonElement?): String = runCatching {
    prettyGson.toJson(element ?: JsonNull.INSTANCE)
}.getOrDefault(element?.toString() ?: "null")

fun prettyJson(map: Map<String, *>?): String = runCatching {
    prettyGson.toJson(map)
}.getOrDefault(map?.toString() ?: "null")

fun prettyJsonString(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return runCatching {
        val parsed = com.google.gson.JsonParser.parseString(raw)
        prettyGson.toJson(parsed)
    }.getOrDefault(raw)
}

/** Короткий идентификатор UUID: первые 8 символов. */
fun String?.shortId(): String {
    if (this.isNullOrBlank()) return "—"
    return take(8)
}

/** "5 д 3 ч 12 мин" из uptime в секундах (или готовая строка сервера вроде "12m2s"). */
fun formatUptime(uptime: JsonElement?): String {
    if (uptime == null || uptime.isJsonNull) return "—"
    val primitive = uptime.asJsonPrimitive
    if (primitive.isString) return primitive.asString.ifBlank { "—" }
    val seconds = runCatching { primitive.asDouble }.getOrNull() ?: return "—"
    if (seconds < 0) return "—"
    val total = seconds.toLong()
    val days = total / 86_400
    val hours = (total % 86_400) / 3_600
    val minutes = (total % 3_600) / 60
    val secs = total % 60
    return buildString {
        if (days > 0) append("$days д ")
        if (hours > 0 || days > 0) append("$hours ч ")
        if (minutes > 0 || hours > 0 || days > 0) append("$minutes мин ")
        append("$secs с")
    }.trim()
}
