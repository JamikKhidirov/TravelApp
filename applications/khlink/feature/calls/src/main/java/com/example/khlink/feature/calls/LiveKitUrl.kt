package com.example.khlink.feature.calls

/**
 * Приводит URL LiveKit-сервера к схеме WebSocket, которую ожидает LiveKit SDK.
 *
 * Бэкенд может вернуть `http://host:7880` или `https://host:8443` — заменяем
 * схему на `ws://` / `wss://`, сохраняя хост, порт и путь. Уже корректные
 * `ws://` / `wss://` возвращаются без изменений (лишние пробелы и `/` в конце
 * обрезаются).
 */
fun normalizeLiveKitUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim().trimEnd('/')
    return when {
        trimmed.startsWith("https://", ignoreCase = true) ->
            "wss://" + trimmed.substring("https://".length)

        trimmed.startsWith("http://", ignoreCase = true) ->
            "ws://" + trimmed.substring("http://".length)

        else -> trimmed
    }
}
