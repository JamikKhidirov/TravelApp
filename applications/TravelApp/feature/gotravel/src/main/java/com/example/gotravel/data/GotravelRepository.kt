package com.example.gotravel.data

import com.example.network.gotravel.auth.GotravelTokenStore
import com.example.network.gotravel.dto.AddToCartRequest
import com.example.network.gotravel.dto.AdminAssignPartnerRequest
import com.example.network.gotravel.dto.AdminBlockUserRequest
import com.example.network.gotravel.dto.AdminPushRequest
import com.example.network.gotravel.dto.AdminSecurityStatsResponse
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.AuthResultDto
import com.example.network.gotravel.dto.BlockDeviceRequest
import com.example.network.gotravel.dto.CartDto
import com.example.network.gotravel.dto.ChangePasswordRequest
import com.example.network.gotravel.dto.CheckoutRequest
import com.example.network.gotravel.dto.CityPackagesDto
import com.example.network.gotravel.dto.CreatePaymentRequest
import com.example.network.gotravel.dto.CreateReviewRequest
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.DeviceTokenDto
import com.example.network.gotravel.dto.DevicesDto
import com.example.network.gotravel.dto.EventDto
import com.example.network.gotravel.dto.LoginMfaRequest
import com.example.network.gotravel.dto.LoginRequest
import com.example.network.gotravel.dto.MeDto
import com.example.network.gotravel.dto.MfaCodeRequest
import com.example.network.gotravel.dto.MfaSetupDto
import com.example.network.gotravel.dto.MfaStatusDto
import com.example.network.gotravel.dto.OAuthAuthorizeRequest
import com.example.network.gotravel.dto.OAuthAuthorizeResponseDto
import com.example.network.gotravel.dto.OAuthJson
import com.example.network.gotravel.dto.OAuthRevokeRequest
import com.example.network.gotravel.dto.OAuthTokenRequest
import com.example.network.gotravel.dto.OAuthUserInfo
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.dto.OrderStatusRequest
import com.example.network.gotravel.dto.PasskeyDto
import com.example.network.gotravel.dto.PasskeyLoginBeginDto
import com.example.network.gotravel.dto.PasskeyLoginBeginRequest
import com.example.network.gotravel.dto.PasskeyLoginFinishRequest
import com.example.network.gotravel.dto.PasskeyRegisterFinishRequest
import com.example.network.gotravel.dto.PasskeyRegistrationBeginDto
import com.example.network.gotravel.dto.PaymentDto
import com.example.network.gotravel.dto.RefreshRequest
import com.example.network.gotravel.dto.RegisterDeviceTokenRequest
import com.example.network.gotravel.dto.RegisterRequest
import com.example.network.gotravel.dto.ReviewDto
import com.example.network.gotravel.dto.SecuritySummaryDto
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.SessionIpsDto
import com.example.network.gotravel.dto.SessionsDto
import com.example.network.gotravel.dto.SourceDto
import com.example.network.gotravel.dto.SyncJobDto
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.dto.TokenPairDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.TrustDeviceRequest
import com.example.network.gotravel.dto.UpdateCartItemRequest
import com.example.network.gotravel.dto.UpdateProfileRequest
import com.example.network.gotravel.dto.UserDto
import com.example.network.gotravel.dto.VoucherDto
import com.example.network.gotravel.realtime.GotravelRealtimeClient
import com.example.network.gotravel.result.GotravelPage as ResultPage
import com.example.network.gotravel.result.GotravelResult
import com.example.network.gotravel.result.gotravelAction
import com.example.network.gotravel.result.gotravelCall
import com.example.network.gotravel.result.gotravelList
import com.example.network.gotravel.result.gotravelListData
import com.example.network.gotravel.result.gotravelRawCall
import com.example.network.gotravel.result.gotravelUnit
import com.example.network.gotravel.service.GotravelAdminApi
import com.example.network.gotravel.service.GotravelAuthApi
import com.example.network.gotravel.service.GotravelBookingApi
import com.example.network.gotravel.service.GotravelEventsApi
import com.example.network.gotravel.service.GotravelOAuthApi
import com.example.network.gotravel.service.GotravelPasskeysApi
import com.example.network.gotravel.service.GotravelReviewsApi
import com.example.network.gotravel.service.GotravelSecurityApi
import com.example.network.gotravel.service.GotravelSyncApi
import com.example.network.gotravel.service.GotravelSystemApi
import com.example.network.gotravel.service.GotravelTicketsApi
import com.example.network.gotravel.service.GotravelTravelApi
import com.google.gson.JsonObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ЕДИНАЯ точка входа в GoTravel API для экранов.
 *
 * Каждый домен идёт в свой интерфейс (чистое разделение):
 *  - [GotravelAuthApi]      — регистрация, логин/MFA, профиль, сессии
 *  - [GotravelTravelApi]    — направления, туры, ваучеры, пакеты города
 *  - [GotravelTicketsApi]   — билеты
 *  - [GotravelBookingApi]   — корзина, заказы, оплата
 *  - [GotravelSecurityApi]  — сессии, устройства, история входов, push-токены
 *  - [GotravelReviewsApi]   — отзывы
 *  - [GotravelSystemApi]    — health, источники каталога
 *  - [GotravelEventsApi]    — лента событий каталога
 *  - [GotravelPasskeysApi]  — ключи доступа (WebAuthn)
 *  - [GotravelOAuthApi]     — OAuth2 / OIDC
 *  - [GotravelAdminApi]     — админский контур
 *  - [GotravelSyncApi]      — верхнеуровневая синхронизация каталога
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
    private val adminApi: GotravelAdminApi,
    private val eventsApi: GotravelEventsApi,
    private val passkeysApi: GotravelPasskeysApi,
    private val oauthApi: GotravelOAuthApi,
    private val syncApi: GotravelSyncApi,
    private val tokenStore: GotravelTokenStore,
    val realtime: GotravelRealtimeClient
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

    /** Завершение входа при включённой MFA: обмен mfa_token + 6-значного кода на токены. */
    suspend fun loginMfa(mfaToken: String, code: String): GotravelResult<AuthResultDto> {
        val result = gotravelCall {
            authApi.loginMfa(LoginMfaRequest(mfaToken = mfaToken, code = code.trim()))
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

    /** Выход со всех устройств. При keepCurrent=true текущая сессия остаётся. */
    suspend fun logoutAll(keepCurrent: Boolean = false): GotravelResult<Unit> {
        val result = gotravelAction {
            authApi.logoutAll(keepCurrent = true.takeIf { keepCurrent })
        }
        if (!keepCurrent) tokenStore.clear()
        return when (result) {
            is GotravelResult.Success -> GotravelResult.Success(Unit)
            is GotravelResult.Failure -> result
        }
    }

    /** Завершить все сессии, кроме текущей. */
    suspend fun logoutOthers(): GotravelResult<Unit> =
        gotravelAction { authApi.logoutOthers() }

    /** Кто я: роль, session_id, профиль. */
    suspend fun me(): GotravelResult<MeDto> = gotravelCall { authApi.me() }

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

    /** Смена пароля. Сервер отзывает остальные сессии, текущая остаётся. */
    suspend fun changePassword(oldPassword: String, newPassword: String): GotravelResult<Unit> =
        gotravelAction {
            authApi.changePassword(
                ChangePasswordRequest(
                    oldPassword = oldPassword,
                    newPassword = newPassword
                )
            )
        }

    /** Ротация refresh_token (старый становится невалидным). */
    suspend fun refreshTokens(refreshToken: String): GotravelResult<TokenPairDto> {
        val result = gotravelCall { authApi.refresh(RefreshRequest(refreshToken)) }
        if (result is GotravelResult.Success) tokenStore.saveTokens(result.data)
        return result
    }

    // --- MFA (TOTP) ---

    suspend fun mfaStatus(): GotravelResult<MfaStatusDto> =
        gotravelCall { authApi.mfaStatus() }

    suspend fun mfaSetup(): GotravelResult<MfaSetupDto> =
        gotravelCall { authApi.mfaSetup() }

    suspend fun mfaEnable(code: String): GotravelResult<Unit> =
        gotravelAction { authApi.mfaEnable(MfaCodeRequest(code.trim())) }

    suspend fun mfaDisable(code: String): GotravelResult<Unit> =
        gotravelAction { authApi.mfaDisable(MfaCodeRequest(code.trim())) }

    // -----------------------------------------------------------------------
    // КАТАЛОГ
    // -----------------------------------------------------------------------

    suspend fun getDestinations(
        page: Int,
        query: String? = null,
        country: String? = null,
        city: String? = null,
        minRating: Double? = null,
        maxPrice: Double? = null
    ): GotravelResult<ResultPage<DestinationDto>> {
        val hasSearch = !query.isNullOrBlank() || !city.isNullOrBlank() ||
            minRating != null || maxPrice != null
        return if (!hasSearch) {
            gotravelList {
                travelApi.getDestinations(
                    country = country?.takeIf { it.isNotBlank() },
                    city = city?.takeIf { it.isNotBlank() },
                    page = page,
                    pageSize = PAGE_SIZE
                )
            }
        } else {
            gotravelList {
                travelApi.searchDestinations(
                    query = query?.takeIf { it.isNotBlank() },
                    country = country?.takeIf { it.isNotBlank() },
                    city = city?.takeIf { it.isNotBlank() },
                    minRating = minRating,
                    maxPrice = maxPrice,
                    page = page,
                    pageSize = PAGE_SIZE
                )
            }
        }
    }

    suspend fun getCountries(): GotravelResult<List<String>> =
        gotravelListData { travelApi.getCountries() }

    /** Топ направлений по рейтингу — для витрин на главной и в деталях. */
    suspend fun getTopDestinations(limit: Int = 10): GotravelResult<List<DestinationDto>> =
        gotravelListData { travelApi.getTopDestinations(limit = limit) }

    /** Карточка одного направления: описание, рейтинг, цена «от». */
    suspend fun getDestination(id: String): GotravelResult<DestinationDto> =
        gotravelCall { travelApi.getDestination(id) }

    suspend fun getTours(
        page: Int,
        destinationId: String? = null,
        query: String? = null,
        available: Boolean? = null,
        minPrice: Double? = null,
        maxPrice: Double? = null,
        minDuration: Int? = null,
        maxDuration: Int? = null
    ): GotravelResult<ResultPage<TourDto>> {
        val hasSearch = !query.isNullOrBlank() || minPrice != null || maxPrice != null ||
            minDuration != null || maxDuration != null
        return if (!hasSearch) {
            gotravelList {
                travelApi.getTours(
                    destinationId = destinationId?.takeIf { it.isNotBlank() },
                    available = available,
                    page = page,
                    pageSize = PAGE_SIZE
                )
            }
        } else {
            gotravelList {
                travelApi.searchTours(
                    query = query?.trim()?.takeIf { it.isNotBlank() },
                    destinationId = destinationId?.takeIf { it.isNotBlank() },
                    available = available,
                    minPrice = minPrice,
                    maxPrice = maxPrice,
                    minDuration = minDuration,
                    maxDuration = maxDuration,
                    page = page,
                    pageSize = PAGE_SIZE
                )
            }
        }
    }

    /** Подборка рекомендуемых туров (ручка /tours/featured). */
    suspend fun getFeaturedTours(limit: Int = 10): GotravelResult<List<TourDto>> =
        gotravelListData { travelApi.getFeaturedTours(limit = limit) }

    suspend fun getTour(id: String): GotravelResult<TourDto> =
        gotravelCall { travelApi.getTour(id) }

    /** Готовые предложения (ваучеры). Можно фильтровать по направлению. */
    suspend fun getVouchers(
        destinationId: String? = null,
        page: Int = 1,
        pageSize: Int = PAGE_SIZE
    ): GotravelResult<ResultPage<VoucherDto>> =
        gotravelList {
            travelApi.getVouchers(
                destinationId = destinationId?.takeIf { it.isNotBlank() },
                page = page,
                pageSize = pageSize
            )
        }

    suspend fun getVoucher(id: String): GotravelResult<VoucherDto> =
        gotravelCall { travelApi.getVoucher(id) }

    /** Пакет города: направления + туры + ваучеры + билеты одним запросом. */
    suspend fun getCityPackages(city: String): GotravelResult<CityPackagesDto> =
        gotravelCall { travelApi.getCityPackages(city) }

    suspend fun getTourReviews(tourId: String): GotravelResult<List<ReviewDto>> =
        gotravelListData { reviewsApi.getTourReviews(tourId) }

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

    suspend fun deleteReview(reviewId: String): GotravelResult<Unit> =
        gotravelAction { reviewsApi.deleteReview(reviewId) }

    // -----------------------------------------------------------------------
    // БИЛЕТЫ
    // -----------------------------------------------------------------------

    suspend fun getTickets(
        page: Int,
        type: String? = null,
        query: String? = null,
        origin: String? = null,
        destination: String? = null,
        from: String? = null
    ): GotravelResult<ResultPage<TicketDto>> =
        if (query.isNullOrBlank()) {
            gotravelList {
                ticketsApi.getTickets(
                    type = type?.takeIf { it.isNotBlank() },
                    origin = origin?.trim()?.takeIf { it.isNotBlank() },
                    destination = destination?.trim()?.takeIf { it.isNotBlank() },
                    from = from?.trim()?.takeIf { it.isNotBlank() },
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

    suspend fun getTicket(id: String): GotravelResult<TicketDto> =
        gotravelCall { ticketsApi.getTicket(id) }

    // -----------------------------------------------------------------------
    // КОРЗИНА / ЗАКАЗЫ / ОПЛАТА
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

    suspend fun clearCart(): GotravelResult<Unit> =
        gotravelAction { bookingApi.clearCart() }

    suspend fun checkout(request: CheckoutRequest): GotravelResult<OrderDto> =
        gotravelCall { bookingApi.checkout(request) }

    suspend fun getOrders(page: Int): GotravelResult<ResultPage<OrderDto>> =
        gotravelList { bookingApi.getOrders(page = page, pageSize = PAGE_SIZE) }

    suspend fun getOrder(orderId: String): GotravelResult<OrderDto> =
        gotravelCall { bookingApi.getOrder(orderId) }

    suspend fun cancelOrder(orderId: String): GotravelResult<Unit> =
        gotravelAction { bookingApi.cancelOrder(orderId) }

    suspend fun updateOrderStatus(orderId: String, status: String): GotravelResult<Unit> =
        gotravelAction {
            bookingApi.updateOrderStatus(orderId, OrderStatusRequest(status))
        }

    suspend fun createPayment(
        orderId: String,
        amount: Double,
        currency: String = "USD",
        provider: String = "stripe"
    ): GotravelResult<PaymentDto> = gotravelCall {
        bookingApi.createPayment(
            CreatePaymentRequest(
                orderId = orderId,
                amount = amount,
                currency = currency,
                provider = provider
            )
        )
    }

    suspend fun getPayment(paymentId: String): GotravelResult<PaymentDto> =
        gotravelCall { bookingApi.getPayment(paymentId) }

    suspend fun getPaymentsByOrder(orderId: String): GotravelResult<List<PaymentDto>> =
        gotravelListData { bookingApi.getPaymentsByOrder(orderId) }

    suspend fun confirmPayment(paymentId: String): GotravelResult<Unit> =
        gotravelAction { bookingApi.confirmPayment(paymentId) }

    // -----------------------------------------------------------------------
    // БЕЗОПАСНОСТЬ
    // -----------------------------------------------------------------------

    suspend fun getSecuritySummary(): GotravelResult<SecuritySummaryDto> =
        gotravelCall { securityApi.getSecuritySummary() }

    suspend fun getSessions(): GotravelResult<SessionsDto> =
        gotravelCall { securityApi.getSessions() }

    suspend fun getDevices(): GotravelResult<DevicesDto> =
        gotravelCall { securityApi.getDevices() }

    suspend fun getDevice(deviceId: String): GotravelResult<DeviceDto> =
        gotravelCall { securityApi.getDevice(deviceId) }

    suspend fun getSessionIps(sessionId: String): GotravelResult<SessionIpsDto> =
        gotravelCall { securityApi.getSessionIps(sessionId) }

    suspend fun revokeSession(sessionId: String): GotravelResult<Unit> =
        gotravelAction { securityApi.revokeSession(sessionId) }

    suspend fun trustDevice(deviceId: String, trusted: Boolean): GotravelResult<Unit> =
        gotravelAction {
            securityApi.trustDevice(deviceId, TrustDeviceRequest(trusted = trusted))
        }

    suspend fun blockDevice(deviceId: String, blocked: Boolean): GotravelResult<Unit> =
        gotravelAction {
            securityApi.blockDevice(deviceId, BlockDeviceRequest(blocked = blocked))
        }

    suspend fun deleteDevice(deviceId: String): GotravelResult<Unit> =
        gotravelAction { securityApi.deleteDevice(deviceId) }

    suspend fun getLoginHistory(
        limit: Int = 50,
        offset: Int = 0
    ): GotravelResult<ResultPage<AuthEventDto>> =
        gotravelList { securityApi.getLoginHistory(limit = limit, offset = offset) }

    // --- push-токены ---

    suspend fun registerPushDevice(
        token: String,
        platform: String = "android",
        appVersion: String? = null
    ): GotravelResult<DeviceTokenDto> = gotravelCall {
        securityApi.registerPushDevice(
            RegisterDeviceTokenRequest(
                platform = platform,
                token = token,
                appVersion = appVersion
            )
        )
    }

    suspend fun getPushDevices(): GotravelResult<List<DeviceTokenDto>> =
        gotravelListData { securityApi.getPushDevices() }

    suspend fun unregisterPushDevice(token: String): GotravelResult<Unit> =
        gotravelAction { securityApi.unregisterPushDevice(token) }

    // -----------------------------------------------------------------------
    // СОБЫТИЯ КАТАЛОГА
    // -----------------------------------------------------------------------

    suspend fun getEvents(
        aggregate: String? = null,
        aggregateId: String? = null,
        limit: Int = 50
    ): GotravelResult<List<EventDto>> = gotravelListData {
        eventsApi.getEvents(
            aggregate = aggregate?.takeIf { it.isNotBlank() },
            aggregateId = aggregateId?.takeIf { it.isNotBlank() },
            limit = limit
        )
    }

    // -----------------------------------------------------------------------
    // PASSKEYS (WebAuthn)
    // -----------------------------------------------------------------------

    /** Список ключей. Пустой ответ (data = null) — это пустой список, не ошибка. */
    suspend fun getPasskeys(): GotravelResult<List<PasskeyDto>> =
        gotravelListData { passkeysApi.listPasskeys() }

    suspend fun deletePasskey(id: String): GotravelResult<Unit> =
        gotravelAction { passkeysApi.deletePasskey(id) }

    suspend fun passkeyRegisterBegin(): GotravelResult<PasskeyRegistrationBeginDto> =
        gotravelCall { passkeysApi.registerBegin() }

    suspend fun passkeyRegisterFinish(
        request: PasskeyRegisterFinishRequest
    ): GotravelResult<JsonObject> = gotravelCall { passkeysApi.registerFinish(request) }

    suspend fun passkeyLoginBegin(email: String): GotravelResult<PasskeyLoginBeginDto> =
        gotravelCall { passkeysApi.loginBegin(PasskeyLoginBeginRequest(email.trim())) }

    suspend fun passkeyLoginFinish(
        request: PasskeyLoginFinishRequest
    ): GotravelResult<AuthResultDto> {
        val result = gotravelCall { passkeysApi.loginFinish(request) }
        return saveSession(result)
    }

    // -----------------------------------------------------------------------
    // OAUTH2 / OIDC
    // -----------------------------------------------------------------------

    suspend fun oauthAuthorize(
        request: OAuthAuthorizeRequest
    ): GotravelResult<OAuthAuthorizeResponseDto> =
        gotravelCall { oauthApi.authorize(request) }

    /** POST /oauth/token — отвечает сырым TokenPair без конверта Response. */
    suspend fun oauthToken(request: OAuthTokenRequest): GotravelResult<TokenPairDto> =
        gotravelRawCall { oauthApi.token(request) }

    /** GET или POST /oauth/userinfo — сырой JSON с claims. */
    suspend fun oauthUserinfo(post: Boolean = false): GotravelResult<OAuthUserInfo> =
        gotravelRawCall { if (post) oauthApi.userinfoPost() else oauthApi.userinfo() }

    suspend fun oauthRevoke(request: OAuthRevokeRequest): GotravelResult<JsonObject> =
        gotravelCall { oauthApi.revoke(request) }

    suspend fun oauthJwks(): GotravelResult<OAuthJson> =
        gotravelRawCall { oauthApi.jwks() }

    suspend fun oauthDiscovery(): GotravelResult<OAuthJson> =
        gotravelRawCall { oauthApi.discovery() }

    // -----------------------------------------------------------------------
    // АДМИНСКИЙ КОНТУР
    // -----------------------------------------------------------------------

    suspend fun adminStats(): GotravelResult<JsonObject> =
        gotravelCall { adminApi.getStats() }

    suspend fun adminTriggerSync(): GotravelResult<Unit> =
        gotravelAction { adminApi.triggerSync() }

    suspend fun adminSyncJobs(): GotravelResult<List<SyncJobDto>> =
        gotravelListData { adminApi.getSyncJobs() }

    /** Верхнеуровневый POST /api/v1/sync — возвращает отчёт по источникам. */
    suspend fun syncTrigger(): GotravelResult<JsonObject> =
        gotravelCall { syncApi.triggerSync() }

    /** Верхнеуровневый GET /api/v1/sync/jobs. */
    suspend fun syncJobs(): GotravelResult<List<SyncJobDto>> =
        gotravelListData { syncApi.getSyncJobs() }

    suspend fun adminUsers(page: Int = 1, pageSize: Int = PAGE_SIZE): GotravelResult<ResultPage<UserDto>> =
        gotravelList { adminApi.getUsers(page = page, pageSize = pageSize) }

    suspend fun adminBlockUser(userId: String, reason: String? = null): GotravelResult<Unit> =
        gotravelAction {
            adminApi.blockUser(userId, AdminBlockUserRequest(reason?.takeIf { it.isNotBlank() }))
        }

    suspend fun adminUnblockUser(userId: String): GotravelResult<Unit> =
        gotravelAction { adminApi.unblockUser(userId) }

    suspend fun adminLogoutAllUserSessions(userId: String): GotravelResult<Unit> =
        gotravelAction { adminApi.logoutAllUserSessions(userId) }

    suspend fun adminUserSessions(userId: String): GotravelResult<List<SessionDto>> =
        gotravelListData { adminApi.getUserSessions(userId) }

    suspend fun adminUserDevices(userId: String): GotravelResult<List<DeviceDto>> =
        gotravelListData { adminApi.getUserDevices(userId) }

    suspend fun adminUserEvents(userId: String, limit: Int = 50, offset: Int = 0): GotravelResult<List<AuthEventDto>> =
        gotravelListData { adminApi.getUserEvents(userId, limit = limit, offset = offset) }

    suspend fun adminOrders(page: Int = 1, pageSize: Int = PAGE_SIZE): GotravelResult<ResultPage<OrderDto>> =
        gotravelList { adminApi.getOrders(page = page, pageSize = pageSize) }

    suspend fun adminUpdateOrderStatus(orderId: String, status: String): GotravelResult<Unit> =
        gotravelAction { adminApi.updateOrderStatus(orderId, OrderStatusRequest(status)) }

    suspend fun adminAssignPartner(orderId: String, partnerId: String): GotravelResult<Unit> =
        gotravelAction {
            adminApi.assignPartner(orderId, AdminAssignPartnerRequest(partnerId = partnerId.trim()))
        }

    suspend fun adminSecurityEvents(
        userId: String? = null,
        email: String? = null,
        event: String? = null,
        ip: String? = null,
        success: Boolean? = null,
        from: String? = null,
        to: String? = null,
        limit: Int = 50,
        offset: Int = 0
    ): GotravelResult<List<AuthEventDto>> = gotravelListData {
        adminApi.getSecurityEvents(
            userId = userId?.takeIf { it.isNotBlank() },
            email = email?.takeIf { it.isNotBlank() },
            event = event?.takeIf { it.isNotBlank() },
            ip = ip?.takeIf { it.isNotBlank() },
            success = success,
            from = from?.takeIf { it.isNotBlank() },
            to = to?.takeIf { it.isNotBlank() },
            limit = limit,
            offset = offset
        )
    }

    suspend fun adminSecurityStats(hours: Int = 24): GotravelResult<AdminSecurityStatsResponse> =
        gotravelCall { adminApi.getSecurityStats(hours = hours) }

    suspend fun adminSessions(limit: Int = 100, offset: Int = 0): GotravelResult<List<SessionDto>> =
        gotravelListData { adminApi.getAllSessions(limit = limit, offset = offset) }

    suspend fun adminCreateDestination(destination: DestinationDto): GotravelResult<DestinationDto> =
        gotravelCall { adminApi.createDestination(destination) }

    suspend fun adminCreateTour(tour: TourDto): GotravelResult<TourDto> =
        gotravelCall { adminApi.createTour(tour) }

    suspend fun adminCreateVoucher(voucher: VoucherDto): GotravelResult<VoucherDto> =
        gotravelCall { adminApi.createVoucher(voucher) }

    suspend fun adminCreateTicket(ticket: TicketDto): GotravelResult<TicketDto> =
        gotravelCall { adminApi.createTicket(ticket) }

    suspend fun adminPushProvider(): GotravelResult<JsonObject> =
        gotravelCall { adminApi.getPushProvider() }

    suspend fun adminSendPush(request: AdminPushRequest): GotravelResult<Int> =
        gotravelCall { adminApi.sendPush(request) }

    // -----------------------------------------------------------------------
    // СИСТЕМА
    // -----------------------------------------------------------------------

    suspend fun getSources(): GotravelResult<List<SourceDto>> =
        gotravelListData { systemApi.getSources() }

    /** Полная диагностика: статус, БД, окружение, uptime, версия. */
    suspend fun getHealth(): GotravelResult<com.example.network.gotravel.dto.HealthDto> =
        gotravelCall { systemApi.health() }

    /** Версия API (/api/v1/health). */
    suspend fun getHealthVersioned(): GotravelResult<com.example.network.gotravel.dto.HealthDto> =
        gotravelCall { systemApi.healthVersioned() }

    /** Проверка доступности сервера для экрана-меню. */
    suspend fun checkHealth(): GotravelResult<String> =
        getHealth().let { result ->
            when (result) {
                is GotravelResult.Success -> GotravelResult.Success(
                    result.data.status ?: "ok"
                )
                is GotravelResult.Failure -> result
            }
        }

    // -----------------------------------------------------------------------

    /**
     * После успешного login/register/MFA кладём токены в хранилище,
     * чтобы интерсептор начал подставлять Authorization в следующие запросы.
     * Ответ mfa_required токенов не содержит — сессию не сохраняем.
     */
    private fun saveSession(result: GotravelResult<AuthResultDto>): GotravelResult<AuthResultDto> {
        if (result is GotravelResult.Success) {
            val data = result.data
            val tokens = data.tokens ?: data.token
                ?.takeIf { it.isNotBlank() }
                ?.let { TokenPairDto(accessToken = it) }
            val access = tokens?.accessToken ?: tokens?.token
            if (tokens != null && !access.isNullOrBlank()) {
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
