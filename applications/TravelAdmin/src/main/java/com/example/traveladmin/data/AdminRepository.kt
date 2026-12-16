package com.example.traveladmin.data

import com.example.network.gotravel.auth.GotravelTokenStore
import com.example.network.gotravel.dto.AdminAssignPartnerRequest
import com.example.network.gotravel.dto.AdminBlockUserRequest
import com.example.network.gotravel.dto.AdminPushRequest
import com.example.network.gotravel.dto.AdminSecurityStatsResponse
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.LoginRequest
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.dto.OrderStatusRequest
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.SyncJobDto
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.UserDto
import com.example.network.gotravel.dto.VoucherDto
import com.example.network.gotravel.result.GotravelPage
import com.example.network.gotravel.result.GotravelResult
import com.example.network.gotravel.result.gotravelAction
import com.example.network.gotravel.result.gotravelCall
import com.example.network.gotravel.result.gotravelList
import com.example.network.gotravel.service.GotravelAdminApi
import com.example.network.gotravel.service.GotravelAuthApi
import com.google.gson.JsonObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Репозиторий админ-контура.
 *
 * Отделён от клиентского GotravelRepository: админка не должна случайно
 * вызвать пользовательские ручки, а клиент — админские. Общий у них только
 * сетевой слой (Retrofit, токен, baseUrl).
 */
@Singleton
class AdminRepository @Inject constructor(
    private val authApi: GotravelAuthApi,
    private val adminApi: GotravelAdminApi,
    private val tokenStore: GotravelTokenStore
) {

    val isAuthorized: Boolean get() = tokenStore.isAuthorized()

    /**
     * Вход с проверкой роли.
     *
     * Мало получить токен: сервер выдаёт его любому пользователю,
     * а админские ручки проверяют роль. Поэтому сразу зовём /auth/me
     * и при role != admin стираем токен.
     */
    suspend fun login(email: String, password: String): GotravelResult<UserDto> {
        val loginResult = gotravelCall {
            authApi.login(LoginRequest(email = email.trim(), password = password))
        }
        return when (loginResult) {
            is GotravelResult.Failure -> loginResult

            is GotravelResult.Success -> {
                loginResult.data.tokens?.let(tokenStore::saveTokens)

                when (val me = gotravelCall { authApi.me() }) {
                    is GotravelResult.Failure -> {
                        tokenStore.clear()
                        me
                    }

                    is GotravelResult.Success -> {
                        val role = me.data.role ?: me.data.user?.role
                        if (role == ROLE_ADMIN) {
                            GotravelResult.Success(
                                me.data.user ?: UserDto(email = email.trim(), role = role)
                            )
                        } else {
                            tokenStore.clear()
                            GotravelResult.Failure(
                                "Аккаунт не администратор (роль: ${role ?: "неизвестна"}). " +
                                    "Нужен пользователь с ролью admin."
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Восстановление сессии при запуске приложения.
     *
     * Токен мог истечь или его могли отозвать — поэтому не доверяем
     * одному лишь наличию токена, а сразу зовём /auth/me и проверяем роль.
     */
    suspend fun restoreSession(): GotravelResult<UserDto> {
        if (!tokenStore.isAuthorized()) {
            return GotravelResult.Failure("Нужно войти в аккаунт администратора")
        }
        return when (val me = gotravelCall { authApi.me() }) {
            is GotravelResult.Failure -> {
                tokenStore.clear()
                me
            }

            is GotravelResult.Success -> {
                val role = me.data.role ?: me.data.user?.role
                if (role == ROLE_ADMIN) {
                    GotravelResult.Success(me.data.user ?: UserDto(role = role))
                } else {
                    tokenStore.clear()
                    GotravelResult.Failure("Нужны права администратора")
                }
            }
        }
    }

    suspend fun logout() {
        gotravelAction { authApi.logout() }
        tokenStore.clear()
    }

    // --- дашборд ---

    suspend fun getStats(): GotravelResult<JsonObject> = gotravelCall { adminApi.getStats() }

    suspend fun getPushProvider(): GotravelResult<JsonObject> =
        gotravelCall { adminApi.getPushProvider() }

    suspend fun triggerSync(): GotravelResult<Unit> = gotravelAction { adminApi.triggerSync() }

    suspend fun getSyncJobs(): GotravelResult<List<SyncJobDto>> =
        gotravelCall { adminApi.getSyncJobs() }

    // --- пользователи ---

    suspend fun getUsers(page: Int): GotravelResult<GotravelPage<UserDto>> =
        gotravelList { adminApi.getUsers(page = page, pageSize = PAGE_SIZE) }

    suspend fun blockUser(userId: String, reason: String): GotravelResult<Unit> =
        gotravelAction {
            adminApi.blockUser(userId, AdminBlockUserRequest(reason = reason.ifBlank { null }))
        }

    suspend fun unblockUser(userId: String): GotravelResult<Unit> =
        gotravelAction { adminApi.unblockUser(userId) }

    suspend fun logoutAllUserSessions(userId: String): GotravelResult<Unit> =
        gotravelAction { adminApi.logoutAllUserSessions(userId) }

    suspend fun getUserSessions(userId: String): GotravelResult<List<SessionDto>> =
        gotravelCall { adminApi.getUserSessions(userId) }

    suspend fun getUserDevices(userId: String): GotravelResult<List<DeviceDto>> =
        gotravelCall { adminApi.getUserDevices(userId) }

    suspend fun getUserEvents(userId: String): GotravelResult<List<AuthEventDto>> =
        gotravelCall { adminApi.getUserEvents(userId) }

    // --- заказы ---

    suspend fun getOrders(page: Int): GotravelResult<GotravelPage<OrderDto>> =
        gotravelList { adminApi.getOrders(page = page, pageSize = PAGE_SIZE) }

    suspend fun updateOrderStatus(orderId: String, status: String): GotravelResult<Unit> =
        gotravelAction { adminApi.updateOrderStatus(orderId, OrderStatusRequest(status)) }

    suspend fun assignPartner(orderId: String, partnerId: String): GotravelResult<Unit> =
        gotravelAction {
            adminApi.assignPartner(orderId, AdminAssignPartnerRequest(partnerId.trim()))
        }

    // --- безопасность ---

    suspend fun getSecurityStats(hours: Int = 24): GotravelResult<AdminSecurityStatsResponse> =
        gotravelCall { adminApi.getSecurityStats(hours) }

    suspend fun getSecurityEvents(
        email: String? = null,
        event: String? = null,
        ip: String? = null,
        success: Boolean? = null,
        limit: Int = 100
    ): GotravelResult<List<AuthEventDto>> = gotravelCall {
        adminApi.getSecurityEvents(
            email = email?.takeIf { it.isNotBlank() },
            event = event?.takeIf { it.isNotBlank() },
            ip = ip?.takeIf { it.isNotBlank() },
            success = success,
            limit = limit
        )
    }

    suspend fun getAllSessions(): GotravelResult<List<SessionDto>> =
        gotravelCall { adminApi.getAllSessions() }

    // --- каталог ---

    suspend fun createDestination(dto: DestinationDto): GotravelResult<DestinationDto> =
        gotravelCall { adminApi.createDestination(dto) }

    suspend fun createTour(dto: TourDto): GotravelResult<TourDto> =
        gotravelCall { adminApi.createTour(dto) }

    suspend fun createVoucher(dto: VoucherDto): GotravelResult<VoucherDto> =
        gotravelCall { adminApi.createVoucher(dto) }

    suspend fun createTicket(dto: TicketDto): GotravelResult<TicketDto> =
        gotravelCall { adminApi.createTicket(dto) }

    // --- push ---

    suspend fun sendPush(
        userId: String?,
        platform: String?,
        title: String,
        body: String
    ): GotravelResult<Unit> = gotravelAction {
        adminApi.sendPush(
            AdminPushRequest(
                userId = userId?.takeIf { it.isNotBlank() },
                platform = platform?.takeIf { it.isNotBlank() },
                title = title,
                body = body
            )
        )
    }

    companion object {
        const val ROLE_ADMIN = "admin"
        const val PAGE_SIZE = 20
    }
}
