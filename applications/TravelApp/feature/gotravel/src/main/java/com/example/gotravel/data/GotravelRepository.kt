package com.example.gotravel.data

import com.example.network.gotravel.auth.GotravelTokenStore
import com.example.network.gotravel.dto.AddToCartRequest
import com.example.network.gotravel.dto.AuthResultDto
import com.example.network.gotravel.dto.CartDto
import com.example.network.gotravel.dto.CheckoutRequest
import com.example.network.gotravel.dto.CreateReviewRequest
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.DevicesDto
import com.example.network.gotravel.dto.LoginRequest
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.dto.RegisterRequest
import com.example.network.gotravel.dto.ReviewDto
import com.example.network.gotravel.dto.SecuritySummaryDto
import com.example.network.gotravel.dto.SessionsDto
import com.example.network.gotravel.dto.SourceDto
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.UpdateCartItemRequest
import com.example.network.gotravel.dto.UpdateProfileRequest
import com.example.network.gotravel.dto.UserDto
import com.example.network.gotravel.result.GotravelPage
import com.example.network.gotravel.result.GotravelResult
import com.example.network.gotravel.result.gotravelAction
import com.example.network.gotravel.result.gotravelCall
import com.example.network.gotravel.result.gotravelList
import com.example.network.gotravel.service.GotravelAuthApi
import com.example.network.gotravel.service.GotravelBookingApi
import com.example.network.gotravel.service.GotravelReviewsApi
import com.example.network.gotravel.service.GotravelSecurityApi
import com.example.network.gotravel.service.GotravelSystemApi
import com.example.network.gotravel.service.GotravelTicketsApi
import com.example.network.gotravel.service.GotravelTravelApi
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ЕДИНАЯ точка входа в GoTravel API для экранов.
 *
 * Каждый домен идёт в свой интерфейс (чистое разделение):
 *  - [GotravelAuthApi]      — регистрация, логин, профиль
 *  - [GotravelTravelApi]    — направления, туры, ваучеры, пакеты города
 *  - [GotravelTicketsApi]   — билеты
 *  - [GotravelBookingApi]   — корзина, заказы, оплата
 *  - [GotravelSecurityApi]  — сессии, устройства, история входов
 *  - [GotravelReviewsApi]   — отзывы
 *  - [GotravelSystemApi]    — health, источники каталога
 *
 * ViewModel не знает про Retrofit/HTTP: он получает [GotravelResult].
 */
@Singleton
class GotravelRepository @Inject constructor(
    private val authApi: GotravelAuthApi,
    private val travelApi: GotravelTravelApi,
    private val ticketsApi: GotravelTicketsApi,
    private val bookingApi: GotravelBookingApi,
    private val securityApi: GotravelSecurityApi,
    private val reviewsApi: GotravelReviewsApi,
    private val systemApi: GotravelSystemApi,
    private val tokenStore: GotravelTokenStore
) {

    /** Есть ли сохранённый access_token (значит, «мы вошли»). */
    val isAuthorized: Boolean get() = tokenStore.isAuthorized()

    // -----------------------------------------------------------------------
    // АВТОРИЗАЦИЯ
    // -----------------------------------------------------------------------

    suspend fun login(email: String, password: String): GotravelResult<AuthResultDto> {
        val result = gotravelCall {
            authApi.login(LoginRequest(email = email.trim(), password = password))
        }
        return saveSession(result)
    }

    suspend fun register(
        email: String,
        password: String,
        firstName: String,
        lastName: String,
        phone: String?
    ): GotravelResult<AuthResultDto> {
        val result = gotravelCall {
            authApi.register(
                RegisterRequest(
                    email = email.trim(),
                    password = password,
                    firstName = firstName.trim(),
                    lastName = lastName.trim(),
                    phone = phone?.takeIf { it.isNotBlank() }
                )
            )
        }
        return saveSession(result)
    }

    suspend fun logout(): GotravelResult<Unit> {
        val result = gotravelAction { authApi.logout() }
        // Чистим токен в любом случае: локально пользователь обязан выйти,
        // даже если сервер недоступен.
        tokenStore.clear()
        return when (result) {
            is GotravelResult.Success -> GotravelResult.Success(Unit)
            is GotravelResult.Failure -> result
        }
    }

    suspend fun getProfile(): GotravelResult<UserDto> = gotravelCall { authApi.getProfile() }

    suspend fun updateProfile(
        firstName: String?,
        lastName: String?,
        phone: String?
    ): GotravelResult<UserDto> = gotravelCall {
        authApi.updateProfile(
            UpdateProfileRequest(
                firstName = firstName?.takeIf { it.isNotBlank() },
                lastName = lastName?.takeIf { it.isNotBlank() },
                phone = phone?.takeIf { it.isNotBlank() }
            )
        )
    }

    // -----------------------------------------------------------------------
    // КАТАЛОГ
    // -----------------------------------------------------------------------

    suspend fun getDestinations(
        page: Int,
        query: String? = null,
        country: String? = null
    ): GotravelResult<GotravelPage<DestinationDto>> =
        if (query.isNullOrBlank() && country.isNullOrBlank()) {
            gotravelList { travelApi.getDestinations(page = page, pageSize = PAGE_SIZE) }
        } else {
            gotravelList {
                travelApi.searchDestinations(
                    query = query?.takeIf { it.isNotBlank() },
                    country = country?.takeIf { it.isNotBlank() },
                    page = page,
                    pageSize = PAGE_SIZE
                )
            }
        }

    suspend fun getCountries(): GotravelResult<List<String>> =
        gotravelCall { travelApi.getCountries() }

    suspend fun getTours(
        page: Int,
        destinationId: String? = null,
        query: String? = null
    ): GotravelResult<GotravelPage<TourDto>> =
        if (query.isNullOrBlank()) {
            gotravelList {
                travelApi.getTours(
                    destinationId = destinationId?.takeIf { it.isNotBlank() },
                    page = page,
                    pageSize = PAGE_SIZE
                )
            }
        } else {
            gotravelList {
                travelApi.searchTours(
                    query = query.trim(),
                    destinationId = destinationId?.takeIf { it.isNotBlank() },
                    page = page,
                    pageSize = PAGE_SIZE
                )
            }
        }

    suspend fun getTour(id: String): GotravelResult<TourDto> =
        gotravelCall { travelApi.getTour(id) }

    suspend fun getTourReviews(tourId: String): GotravelResult<List<ReviewDto>> =
        gotravelCall { reviewsApi.getTourReviews(tourId) }

    suspend fun addReview(tourId: String, rating: Int, comment: String?): GotravelResult<ReviewDto> =
        gotravelCall {
            reviewsApi.createReview(
                CreateReviewRequest(
                    tourId = tourId,
                    rating = rating,
                    comment = comment?.takeIf { it.isNotBlank() }
                )
            )
        }

    // -----------------------------------------------------------------------
    // БИЛЕТЫ
    // -----------------------------------------------------------------------

    suspend fun getTickets(
        page: Int,
        type: String? = null,
        query: String? = null
    ): GotravelResult<GotravelPage<TicketDto>> =
        if (query.isNullOrBlank()) {
            gotravelList {
                ticketsApi.getTickets(
                    type = type?.takeIf { it.isNotBlank() },
                    page = page,
                    pageSize = PAGE_SIZE
                )
            }
        } else {
            gotravelList {
                ticketsApi.searchTickets(
                    query = query.trim(),
                    type = type?.takeIf { it.isNotBlank() },
                    page = page,
                    pageSize = PAGE_SIZE
                )
            }
        }

    // -----------------------------------------------------------------------
    // КОРЗИНА / ЗАКАЗЫ
    // -----------------------------------------------------------------------

    suspend fun getCart(): GotravelResult<CartDto> = gotravelCall { bookingApi.getCart() }

    suspend fun addToCart(tourId: String, price: Double, quantity: Int = 1): GotravelResult<Unit> =
        when (val result = gotravelCall {
            bookingApi.addToCart(
                AddToCartRequest(tourId = tourId, quantity = quantity, price = price)
            )
        }) {
            is GotravelResult.Success -> GotravelResult.Success(Unit)
            is GotravelResult.Failure -> result
        }

    suspend fun updateCartItemQuantity(itemId: String, quantity: Int): GotravelResult<Unit> =
        gotravelAction { bookingApi.updateCartItem(itemId, UpdateCartItemRequest(quantity)) }

    suspend fun removeCartItem(itemId: String): GotravelResult<Unit> =
        gotravelAction { bookingApi.removeCartItem(itemId) }

    suspend fun checkout(request: CheckoutRequest): GotravelResult<OrderDto> =
        gotravelCall { bookingApi.checkout(request) }

    suspend fun getOrders(page: Int): GotravelResult<GotravelPage<OrderDto>> =
        gotravelList { bookingApi.getOrders(page = page, pageSize = PAGE_SIZE) }

    suspend fun cancelOrder(orderId: String): GotravelResult<Unit> =
        gotravelAction { bookingApi.cancelOrder(orderId) }

    // -----------------------------------------------------------------------
    // БЕЗОПАСНОСТЬ
    // -----------------------------------------------------------------------

    suspend fun getSecuritySummary(): GotravelResult<SecuritySummaryDto> =
        gotravelCall { securityApi.getSecuritySummary() }

    suspend fun getSessions(): GotravelResult<SessionsDto> =
        gotravelCall { securityApi.getSessions() }

    suspend fun getDevices(): GotravelResult<DevicesDto> =
        gotravelCall { securityApi.getDevices() }

    suspend fun revokeSession(sessionId: String): GotravelResult<Unit> =
        gotravelAction { securityApi.revokeSession(sessionId) }

    // -----------------------------------------------------------------------
    // СИСТЕМА
    // -----------------------------------------------------------------------

    suspend fun getSources(): GotravelResult<List<SourceDto>> =
        gotravelCall { systemApi.getSources() }

    /** Проверка доступности сервера для экрана-меню. */
    suspend fun checkHealth(): GotravelResult<String> =
        gotravelCall { systemApi.health() }.let { result ->
            when (result) {
                is GotravelResult.Success -> GotravelResult.Success(
                    result.data.status ?: "ok"
                )
                is GotravelResult.Failure -> result
            }
        }

    // -----------------------------------------------------------------------

    /**
     * После успешного login/register кладём токены в хранилище,
     * чтобы интерсептор начал подставлять Authorization в следующие запросы.
     */
    private fun saveSession(result: GotravelResult<AuthResultDto>): GotravelResult<AuthResultDto> {
        if (result is GotravelResult.Success) {
            val tokens = result.data.tokens
            if (tokens != null) {
                tokenStore.saveTokens(tokens)
            }
        }
        return result
    }

    private companion object {
        /** Размер страницы. Сервер разрешает максимум 100. */
        const val PAGE_SIZE = 20
    }
}
