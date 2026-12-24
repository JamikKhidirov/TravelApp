package com.example.network.gotravel.service

import com.example.network.gotravel.GotravelApi
import com.example.network.gotravel.dto.AdminAssignPartnerRequest
import com.example.network.gotravel.dto.AdminBlockUserRequest
import com.example.network.gotravel.dto.AdminPushRequest
import com.example.network.gotravel.dto.AdminSecurityStatsResponse
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.GotravelResponse
import com.example.network.gotravel.dto.MessageDto
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.dto.OrderStatusRequest
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.SyncJobDto
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.UserDto
import com.example.network.gotravel.dto.VoucherDto
import com.google.gson.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * АДМИНСКИЙ КОНТУР.
 *
 * Требует аккаунт с ролью admin: обычный пользователь получит 403
 * «Admin role required». Это отдельный интерфейс, чтобы клиентское
 * приложение для туристов вообще не знало про админские ручки.
 *
 * Используется отдельным приложением AdminApp (для спецслужб/операторов).
 */
@GotravelApi
interface GotravelAdminApi {

    // --- дашборд ---

    /** GET /api/v1/admin/stats — сводные цифры сервиса (форма не описана). */
    @GET("api/v1/admin/stats")
    suspend fun getStats(): GotravelResponse<JsonObject>

    /** POST /api/v1/admin/sync — запустить синхронизацию каталога. */
    @POST("api/v1/admin/sync")
    suspend fun triggerSync(): GotravelResponse<MessageDto>

    /** GET /api/v1/admin/sync-jobs — журнал синхронизаций. */
    @GET("api/v1/admin/sync-jobs")
    suspend fun getSyncJobs(): GotravelResponse<List<SyncJobDto>>

    // --- пользователи ---

    @GET("api/v1/admin/users")
    suspend fun getUsers(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<UserDto>>

    @POST("api/v1/admin/users/{id}/block")
    suspend fun blockUser(
        @Path("id") userId: String,
        @Body request: AdminBlockUserRequest
    ): GotravelResponse<MessageDto>

    @POST("api/v1/admin/users/{id}/unblock")
    suspend fun unblockUser(@Path("id") userId: String): GotravelResponse<MessageDto>

    @POST("api/v1/admin/users/{id}/logout-all")
    suspend fun logoutAllUserSessions(@Path("id") userId: String): GotravelResponse<MessageDto>

    @GET("api/v1/admin/users/{id}/sessions")
    suspend fun getUserSessions(@Path("id") userId: String): GotravelResponse<List<SessionDto>>

    @GET("api/v1/admin/users/{id}/devices")
    suspend fun getUserDevices(@Path("id") userId: String): GotravelResponse<List<DeviceDto>>

    @GET("api/v1/admin/users/{id}/events")
    suspend fun getUserEvents(
        @Path("id") userId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): GotravelResponse<List<AuthEventDto>>

    // --- заказы ---

    @GET("api/v1/admin/orders")
    suspend fun getOrders(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20
    ): GotravelResponse<List<OrderDto>>

    @POST("api/v1/admin/orders/{id}/status")
    suspend fun updateOrderStatus(
        @Path("id") orderId: String,
        @Body request: OrderStatusRequest
    ): GotravelResponse<MessageDto>

    @POST("api/v1/admin/orders/{id}/partner")
    suspend fun assignPartner(
        @Path("id") orderId: String,
        @Body request: AdminAssignPartnerRequest
    ): GotravelResponse<MessageDto>

    // --- безопасность ---

    /** Глобальный аудит входов с фильтрами. */
    @GET("api/v1/admin/security/events")
    suspend fun getSecurityEvents(
        @Query("user_id") userId: String? = null,
        @Query("email") email: String? = null,
        @Query("event") event: String? = null,
        @Query("ip") ip: String? = null,
        @Query("success") success: Boolean? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): GotravelResponse<List<AuthEventDto>>

    @GET("api/v1/admin/security/stats")
    suspend fun getSecurityStats(
        @Query("hours") hours: Int = 24
    ): GotravelResponse<AdminSecurityStatsResponse>

    @GET("api/v1/admin/sessions")
    suspend fun getAllSessions(
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0
    ): GotravelResponse<List<SessionDto>>

    // --- каталог: создание записей ---

    @POST("api/v1/admin/destinations")
    suspend fun createDestination(@Body destination: DestinationDto): GotravelResponse<DestinationDto>

    @POST("api/v1/admin/tours")
    suspend fun createTour(@Body tour: TourDto): GotravelResponse<TourDto>

    @POST("api/v1/admin/vouchers")
    suspend fun createVoucher(@Body voucher: VoucherDto): GotravelResponse<VoucherDto>

    @POST("api/v1/admin/tickets")
    suspend fun createTicket(@Body ticket: TicketDto): GotravelResponse<TicketDto>

    // --- push ---

    /** GET /api/v1/admin/push/provider — какой провайдер настроен (FCM/APNs/...). */
    @GET("api/v1/admin/push/provider")
    suspend fun getPushProvider(): GotravelResponse<JsonObject>

    /** Возвращает количество отправленных push-уведомлений. */
    @POST("api/v1/admin/push")
    suspend fun sendPush(@Body request: AdminPushRequest): GotravelResponse<Int>
}
