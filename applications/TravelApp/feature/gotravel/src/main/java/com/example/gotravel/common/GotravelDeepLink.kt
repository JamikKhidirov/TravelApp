package com.example.gotravel.common

import android.net.Uri
import com.example.gotravel.GotravelRoute
import com.example.network.BuildConfig

/**
 * Ссылки GoTravel для «Поделиться» и переходы по deep link / App Links.
 *
 * Основной формат — ссылки на сервер GoTravel из [BuildConfig.GOTRAVEL_BASE_URL]:
 *  - gotravel://<ip-сервера>:<порт>/tour/<id>
 *  - gotravel://<ip-сервера>:<порт>/ticket/<id>
 *  - gotravel://<ip-сервера>:<порт>/voucher/<id>
 *  - gotravel://<ip-сервера>:<порт>/destination/<id>?city=...
 *  - gotravel://<ip-сервера>:<порт>/tours?city=...
 *  - gotravel://<ip-сервера>:<порт>/tickets?origin=...&destination=...
 *
 * Собственная схема открывает GoTravel сразу, без выбора браузера, а в
 * ссылке указан только адрес сервера. Дополнительно приложение перехватывает
 * HTTP-ссылки этого же сервера (intent-filter в манифесте собирается из
 * `gotravel.baseUrl`), схему `gotravel://tour/<id>` и `https://gotravel.app/...`
 * (App Links после публикации assetlinks.json).
 */
object GotravelDeepLink {

    const val WEB_HOST = "gotravel.app"
    const val SCHEME = "gotravel"

    /** Базовый адрес сервера без завершающего слэша. */
    private val serverBase: String
        get() = BuildConfig.GOTRAVEL_BASE_URL.trimEnd('/')

    /** Адрес сервера без схемы, например `192.168.31.15:8080`. */
    private val serverAuthority: String
        get() = serverBase.substringAfter("://").trimEnd('/')

    /**
     * Ссылка вида `gotravel://<ip-сервера>:<порт>/<path>`. Собственная схема
     * открывает приложение сразу (без выбора браузера), а в ссылке указан
     * только адрес сервера GoTravel.
     */
    private fun serverLink(path: String): String =
        if (path.isBlank()) "$SCHEME://$serverAuthority"
        else "$SCHEME://$serverAuthority/${path.trimStart('/')}"

    fun destinationUrl(id: String): String =
        serverLink("destination/${Uri.encode(id)}")

    fun webDestinationUrl(id: String): String = destinationUrl(id)

    fun tourUrl(id: String): String =
        serverLink("tour/${Uri.encode(id)}")

    fun webTourUrl(id: String): String = tourUrl(id)

    fun ticketUrl(id: String): String =
        serverLink("ticket/${Uri.encode(id)}")

    fun webTicketUrl(id: String): String = ticketUrl(id)

    fun voucherUrl(id: String): String =
        serverLink("voucher/${Uri.encode(id)}")

    fun webVoucherUrl(id: String): String = voucherUrl(id)

    fun toursUrl(city: String? = null): String =
        if (city.isNullOrBlank()) serverLink("tours")
        else serverLink("tours") + "?city=${Uri.encode(city)}"

    fun ticketsUrl(origin: String? = null, destination: String? = null): String {
        val params = buildList {
            origin?.takeIf { it.isNotBlank() }?.let { add("origin=${Uri.encode(it)}") }
            destination?.takeIf { it.isNotBlank() }?.let { add("destination=${Uri.encode(it)}") }
        }
        return if (params.isEmpty()) serverLink("tickets")
        else serverLink("tickets") + "?${params.joinToString("&")}"
    }

    fun destinationsUrl(): String = serverLink("destinations")

    fun homeUrl(): String = serverLink("")

    fun webUrl(path: String): String = serverLink(path)

    /** Хост сервера GoTravel из текущей конфигурации сборки. */
    private fun serverHost(): String =
        Uri.parse(BuildConfig.GOTRAVEL_BASE_URL).host?.lowercase().orEmpty()

    private val routeHeads = setOf(
        "home", "index", "destinations", "destination", "tour", "tours",
        "ticket", "tickets", "voucher", "cart", "orders", "order",
        "security", "profile", "more", "events", "passkeys", "developer",
        "admin", "diagnostics", "realtime"
    )

    /** Разбирает входящую ссылку в маршрут приложения; null — ссылка не наша. */
    fun parse(uri: Uri?): GotravelRoute? {
        if (uri == null) return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase().orEmpty()
        val path = uri.pathSegments.orEmpty().filter { it.isNotBlank() }

        val parts: List<String> = when (scheme) {
            SCHEME -> {
                // gotravel://tour/<id> — маршрут в host;
                // gotravel://<ip>:<port>/tour/<id> — адрес сервера в host.
                if (host in routeHeads) {
                    listOfNotNull(host.takeIf { it.isNotBlank() }) + path
                } else {
                    path
                }
            }
            "http", "https" -> {
                val allowedHosts = listOfNotNull(
                    serverHost().takeIf { it.isNotBlank() },
                    WEB_HOST,
                    "www.$WEB_HOST"
                )
                if (host !in allowedHosts) return null
                val list = path.toMutableList()
                // Допускаем префикс /app или /open на случай коротких ссылок.
                if (list.firstOrNull()?.lowercase() in listOf("app", "open") && list.size > 1) {
                    list.removeAt(0)
                }
                list
            }
            else -> return null
        }

        if (parts.isEmpty()) return GotravelRoute.Home

        val head = parts[0].lowercase()
        val second = parts.getOrNull(1)?.takeIf { it.isNotBlank() }
        val query = { key: String ->
            uri.getQueryParameter(key)?.takeIf { it.isNotBlank() }
        }

        return when (head) {
            "home", "index" -> GotravelRoute.Home
            "destinations" -> GotravelRoute.Destinations
            "destination" -> second?.let {
                GotravelRoute.DestinationDetail(destinationId = it, city = query("city"))
            }
            "tour" -> second?.let { GotravelRoute.TourDetail(it) }
            "tours" -> GotravelRoute.Tours(
                destinationId = query("destinationId") ?: query("destination_id"),
                city = query("city")
            )
            "ticket" -> second?.let { GotravelRoute.TicketDetail(it) }
            "tickets" -> GotravelRoute.Tickets(
                origin = query("origin"),
                destination = query("destination")
            )
            "voucher" -> second?.let { GotravelRoute.VoucherDetail(it) }
            "cart" -> GotravelRoute.Cart
            "orders" -> GotravelRoute.Orders
            "order" -> second?.let { GotravelRoute.OrderDetail(it) }
            "security", "profile" -> GotravelRoute.Security
            "more" -> GotravelRoute.More
            "events" -> GotravelRoute.Events
            "passkeys" -> GotravelRoute.Passkeys
            "developer" -> GotravelRoute.Developer
            "admin" -> GotravelRoute.Admin
            "diagnostics" -> GotravelRoute.Diagnostics
            "realtime" -> GotravelRoute.Realtime
            else -> null
        }
    }
}
