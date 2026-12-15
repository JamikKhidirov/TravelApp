package com.example.khlink.core.network

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonNull
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive

/*
 * Безопасная работа с ответами сервера.
 *
 * Swagger khLink не описывает форму data (она generic), а разные ручки
 * могут отдавать массив напрямую, объект с items/chats или строку с JSON.
 * Эти хелперы приводят всё к одному виду и не падают на неожиданной форме.
 */

/** Если data пришла строкой с JSON — распаковываем. */
fun JsonElement?.normalized(): JsonElement? {
    val element = this ?: return null
    if (element is JsonNull) return null
    if (element is JsonPrimitive && element.isString) {
        val raw = element.asString.trim()
        if (raw.startsWith("{") || raw.startsWith("[")) {
            return runCatching { JsonParser.parseString(raw) }.getOrNull()
        }
    }
    return element
}

fun JsonElement?.asObjectOrNull(): JsonObject? {
    val element = normalized() ?: return null
    return if (element is JsonObject) element else null
}

fun JsonElement?.asArrayOrNull(): JsonArray? {
    val element = normalized() ?: return null
    return if (element is JsonArray) element else null
}

/**
 * Достаёт список из data. Поддерживает:
 *   data: [...]
 *   data: { "items": [...] }
 *   data: { "chats": [...] }
 *   data: { "users": [...] }
 */
fun JsonElement?.extractList(vararg keys: String): List<JsonElement> {
    val element = normalized() ?: return emptyList()
    if (element is JsonArray) return element.toList()

    val obj = element as? JsonObject ?: return emptyList()
    val candidates = keys.toList() + listOf("items", "data", "results", "list")
    for (key in candidates) {
        val value = obj.get(key)
        if (value != null && value is JsonArray) return value.toList()
        if (value != null && value is JsonObject) {
            // Например data: { "chats": { "items": [...] } }
            val nested = value.get("items")
            if (nested != null && nested is JsonArray) return nested.toList()
        }
    }
    return emptyList()
}

/** Достаёт вложенный объект по одному из ключей или возвращает сам объект. */
fun JsonElement?.extractObject(vararg keys: String): JsonObject? {
    val element = normalized() ?: return null
    if (element !is JsonObject) return null
    for (key in keys) {
        val value = element.get(key)
        if (value is JsonObject) return value
    }
    return element
}

fun JsonObject.stringAny(vararg keys: String): String? {
    for (key in keys) {
        val value = get(key) ?: continue
        if (value is JsonNull) continue
        if (value is JsonPrimitive) {
            val text = runCatching { value.asString }.getOrNull()
            if (!text.isNullOrBlank()) return text
        }
    }
    return null
}

fun JsonObject.boolAny(vararg keys: String): Boolean? {
    for (key in keys) {
        val value = get(key)
        if (value is JsonPrimitive) {
            if (value.isBoolean) return value.asBoolean
            val text = runCatching { value.asString }.getOrNull()
            if (text == "true" || text == "1") return true
            if (text == "false" || text == "0") return false
        }
    }
    return null
}

fun JsonObject.intAny(vararg keys: String): Int? {
    for (key in keys) {
        val value = get(key)
        if (value is JsonPrimitive) {
            runCatching { return value.asInt }.getOrNull()?.let { return it }
            runCatching { return value.asString.toInt() }.getOrNull()?.let { return it }
        }
    }
    return null
}

fun JsonObject.longAny(vararg keys: String): Long? {
    for (key in keys) {
        val value = get(key)
        if (value is JsonPrimitive) {
            runCatching { return value.asLong }.getOrNull()?.let { return it }
        }
    }
    return null
}

fun JsonObject.doubleAny(vararg keys: String): Double? {
    for (key in keys) {
        val value = get(key)
        if (value is JsonPrimitive) {
            runCatching { return value.asDouble }.getOrNull()?.let { return it }
        }
    }
    return null
}

fun JsonObject.objectAny(vararg keys: String): JsonObject? {
    for (key in keys) {
        val value = get(key)
        if (value is JsonObject) return value
    }
    return null
}

fun JsonObject.arrayAny(vararg keys: String): JsonArray? {
    for (key in keys) {
        val value = get(key)
        if (value is JsonArray) return value
    }
    return null
}

/** Для ответов вида data: 5 или data: { "count": 5 }. */
fun JsonElement?.intValue(vararg keys: String): Int? {
    val element = normalized() ?: return null
    if (element is JsonPrimitive) {
        runCatching { return element.asInt }.getOrNull()?.let { return it }
        runCatching { return element.asString.toInt() }.getOrNull()?.let { return it }
        return null
    }
    if (element is JsonObject) {
        val allKeys = keys.toMutableList().apply {
            addAll(listOf("count", "unread", "value", "total"))
        }.toTypedArray()
        return element.intAny(*allKeys)
    }
    return null
}
