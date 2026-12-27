package com.example.gotravel.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.AdminPushRequest
import com.example.network.gotravel.dto.AdminSecurityStatsResponse
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.SyncJobDto
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.UserDto
import com.example.network.gotravel.dto.VoucherDto
import com.example.network.gotravel.result.GotravelResult
import com.google.gson.JsonObject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AdminSection(val title: String) {
    OVERVIEW("Обзор"),
    USERS("Пользователи"),
    ORDERS("Заказы"),
    SECURITY("Безопасность"),
    CATALOG("Каталог"),
    PUSH("Push")
}

data class AdminUiState(
    val isCheckingAccess: Boolean = true,
    val isAuthorized: Boolean = false,
    val role: String? = null,
    val accessError: String? = null,
    val section: AdminSection = AdminSection.OVERVIEW,

    // --- обзор / синхронизация ---
    val isStatsLoading: Boolean = false,
    val stats: JsonObject? = null,
    val statsError: String? = null,
    val isTriggeringSync: Boolean = false,
    val syncReport: JsonObject? = null,
    val syncError: String? = null,
    val syncJobs: List<SyncJobDto> = emptyList(),
    val syncJobsError: String? = null,
    val topSyncJobs: List<SyncJobDto> = emptyList(),
    val topSyncJobsError: String? = null,
    val isAdminSyncLoading: Boolean = false,

    // --- пользователи ---
    val users: List<UserDto> = emptyList(),
    val usersLoading: Boolean = false,
    val usersError: String? = null,
    val userActionId: String? = null,
    val selectedUserId: String? = null,
    val userSessions: List<SessionDto> = emptyList(),
    val userDevices: List<DeviceDto> = emptyList(),
    val userEvents: List<AuthEventDto> = emptyList(),
    val userDetailsLoading: Boolean = false,
    val userDetailsError: String? = null,

    // --- заказы ---
    val orders: List<OrderDto> = emptyList(),
    val ordersLoading: Boolean = false,
    val ordersError: String? = null,
    val orderActionId: String? = null,
    val partnerTargetOrderId: String? = null,
    val partnerIdInput: String = "",

    // --- безопасность ---
    val isSecurityLoading: Boolean = false,
    val securityStats: AdminSecurityStatsResponse? = null,
    val securityStatsError: String? = null,
    val securityEvents: List<AuthEventDto> = emptyList(),
    val securityEventsError: String? = null,
    val adminSessions: List<SessionDto> = emptyList(),
    val adminSessionsError: String? = null,
    val eventFilterEmail: String = "",
    val eventFilterEvent: String = "",
    val eventFilterSuccess: Boolean? = null,
    val eventFilterIp: String = "",

    // --- каталог ---
    val isCreating: Boolean = false,
    val createError: String? = null,
    val createResult: String? = null,
    val destName: String = "",
    val destCountry: String = "",
    val destCity: String = "",
    val destDescription: String = "",
    val destImageUrl: String = "",
    val destRating: String = "",
    val destPrice: String = "",
    val tourTitle: String = "",
    val tourDestinationId: String = "",
    val tourDescription: String = "",
    val tourPrice: String = "",
    val tourDurationDays: String = "",
    val tourImageUrl: String = "",
    val voucherTitle: String = "",
    val voucherDestinationId: String = "",
    val voucherDescription: String = "",
    val voucherPrice: String = "",
    val voucherNights: String = "",
    val voucherImageUrl: String = "",
    val ticketType: String = "flight",
    val ticketOrigin: String = "",
    val ticketDestination: String = "",
    val ticketProvider: String = "",
    val ticketPrice: String = "",
    val ticketCarrier: String = "",
    val ticketNumber: String = "",
    val ticketDepartureAt: String = "",
    val ticketArrivalAt: String = "",

    // --- push ---
    val isPushProviderLoading: Boolean = false,
    val pushProvider: JsonObject? = null,
    val pushProviderError: String? = null,
    val pushUserId: String = "",
    val pushPlatform: String = "",
    val pushTitle: String = "",
    val pushBody: String = "",
    val pushData: String = "",
    val isSendingPush: Boolean = false,
    val sendPushResult: String? = null,
    val sendPushError: String? = null,

    val message: String? = null
)

/**
 * Админ-панель GoTravel. Доступна только роли admin: приложение проверяет
 * роль через GET /auth/me, а сервер всё равно отвечает 403 на каждый вызов
 * для обычных пользователей — этот ответ показывается в интерфейсе.
 */
@HiltViewModel
class AdminViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState = _uiState.asStateFlow()

    private var loadedSections = mutableSetOf<AdminSection>()

    init {
        checkAccess()
    }

    fun syncAuth() {
        checkAccess()
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    fun checkAccess() {
        val authorized = repository.isAuthorized
        _uiState.update {
            it.copy(
                isAuthorized = authorized,
                isCheckingAccess = authorized,
                accessError = if (authorized) null else "Нужен вход с ролью admin"
            )
        }
        if (!authorized) {
            loadedSections.clear()
            return
        }
        viewModelScope.launch {
            when (val result = repository.me()) {
                is GotravelResult.Success -> {
                    val role = result.data.role
                    val isAdmin = role.equals("admin", ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            isCheckingAccess = false,
                            role = role,
                            accessError = if (isAdmin) {
                                null
                            } else {
                                "Текущая роль: ${role ?: "—"}. Админ-разделы вернут 403 «Недостаточно прав»."
                            }
                        )
                    }
                    loadSection(_uiState.value.section, force = true)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(
                        isCheckingAccess = false,
                        accessError = result.message
                    )
                }
            }
        }
    }

    fun selectSection(section: AdminSection) {
        if (_uiState.value.section == section) return
        _uiState.update { it.copy(section = section) }
        loadSection(section, force = false)
    }

    fun refreshSection() = loadSection(_uiState.value.section, force = true)

    private fun loadSection(section: AdminSection, force: Boolean) {
        if (!force && section in loadedSections) return
        loadedSections.add(section)
        when (section) {
            AdminSection.OVERVIEW -> loadOverview()
            AdminSection.USERS -> loadUsers()
            AdminSection.ORDERS -> loadOrders()
            AdminSection.SECURITY -> loadSecurity()
            AdminSection.CATALOG -> Unit
            AdminSection.PUSH -> loadPushProvider()
        }
    }

    // -----------------------------------------------------------------------
    // ОБЗОР
    // -----------------------------------------------------------------------

    private fun loadOverview() {
        _uiState.update { it.copy(isStatsLoading = true, isAdminSyncLoading = true, statsError = null, syncJobsError = null, topSyncJobsError = null) }
        viewModelScope.launch {
            coroutineScope {
                val statsDeferred = async { repository.adminStats() }
                val adminJobsDeferred = async { repository.adminSyncJobs() }
                val topJobsDeferred = async { repository.syncJobs() }

                val stats = statsDeferred.await()
                val adminJobs = adminJobsDeferred.await()
                val topJobs = topJobsDeferred.await()

                _uiState.update { state ->
                    state.copy(
                        isStatsLoading = false,
                        isAdminSyncLoading = false,
                        stats = (stats as? GotravelResult.Success)?.data ?: state.stats,
                        statsError = (stats as? GotravelResult.Failure)?.message,
                        syncJobs = (adminJobs as? GotravelResult.Success)?.data ?: state.syncJobs,
                        syncJobsError = (adminJobs as? GotravelResult.Failure)?.message,
                        topSyncJobs = (topJobs as? GotravelResult.Success)?.data ?: state.topSyncJobs,
                        topSyncJobsError = (topJobs as? GotravelResult.Failure)?.message
                    )
                }
            }
        }
    }

    fun triggerAdminSync() {
        if (_uiState.value.isTriggeringSync) return
        _uiState.update { it.copy(isTriggeringSync = true, syncError = null, syncReport = null) }
        viewModelScope.launch {
            when (val result = repository.adminTriggerSync()) {
                is GotravelResult.Success -> {
                    _uiState.update { it.copy(isTriggeringSync = false, message = "POST /admin/sync выполнен") }
                    loadOverview()
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isTriggeringSync = false, syncError = result.message)
                }
            }
        }
    }

    fun triggerTopSync() {
        if (_uiState.value.isTriggeringSync) return
        _uiState.update { it.copy(isTriggeringSync = true, syncError = null, syncReport = null) }
        viewModelScope.launch {
            when (val result = repository.syncTrigger()) {
                is GotravelResult.Success -> {
                    _uiState.update { it.copy(isTriggeringSync = false, syncReport = result.data) }
                    loadOverview()
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isTriggeringSync = false, syncError = result.message)
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // ПОЛЬЗОВАТЕЛИ
    // -----------------------------------------------------------------------

    fun loadUsers() {
        _uiState.update { it.copy(usersLoading = true, usersError = null) }
        viewModelScope.launch {
            when (val result = repository.adminUsers(page = 1, pageSize = 50)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(usersLoading = false, users = result.data.items)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(usersLoading = false, usersError = result.message)
                }
            }
        }
    }

    private fun updateUser(userId: String, transform: (UserDto) -> UserDto) {
        _uiState.update { state ->
            state.copy(
                users = state.users.map { if (it.id == userId) transform(it) else it }
            )
        }
    }

    fun blockUser(user: UserDto, reason: String? = null) {
        val id = user.id ?: return
        if (_uiState.value.userActionId != null) return
        _uiState.update { it.copy(userActionId = "block:$id") }
        viewModelScope.launch {
            when (val result = repository.adminBlockUser(id, reason)) {
                is GotravelResult.Success -> {
                    updateUser(id) { it.copy(blocked = true) }
                    _uiState.update { it.copy(userActionId = null, message = "Пользователь заблокирован") }
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(userActionId = null, message = result.message)
                }
            }
        }
    }

    fun unblockUser(user: UserDto) {
        val id = user.id ?: return
        if (_uiState.value.userActionId != null) return
        _uiState.update { it.copy(userActionId = "block:$id") }
        viewModelScope.launch {
            when (val result = repository.adminUnblockUser(id)) {
                is GotravelResult.Success -> {
                    updateUser(id) { it.copy(blocked = false) }
                    _uiState.update { it.copy(userActionId = null, message = "Пользователь разблокирован") }
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(userActionId = null, message = result.message)
                }
            }
        }
    }

    fun logoutAllUserSessions(user: UserDto) {
        val id = user.id ?: return
        if (_uiState.value.userActionId != null) return
        _uiState.update { it.copy(userActionId = "logout:$id") }
        viewModelScope.launch {
            when (val result = repository.adminLogoutAllUserSessions(id)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(userActionId = null, message = "Все сессии пользователя завершены")
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(userActionId = null, message = result.message)
                }
            }
        }
    }

    fun toggleUserDetails(user: UserDto) {
        val id = user.id ?: return
        if (_uiState.value.selectedUserId == id) {
            _uiState.update { it.copy(selectedUserId = null) }
            return
        }
        _uiState.update {
            it.copy(
                selectedUserId = id,
                userSessions = emptyList(),
                userDevices = emptyList(),
                userEvents = emptyList(),
                userDetailsLoading = true,
                userDetailsError = null
            )
        }
        viewModelScope.launch {
            val sessions = repository.adminUserSessions(id)
            val devices = repository.adminUserDevices(id)
            val events = repository.adminUserEvents(id, limit = 20)
            _uiState.update { state ->
                state.copy(
                    userDetailsLoading = false,
                    userSessions = (sessions as? GotravelResult.Success)?.data ?: emptyList(),
                    userDevices = (devices as? GotravelResult.Success)?.data ?: emptyList(),
                    userEvents = (events as? GotravelResult.Success)?.data ?: emptyList(),
                    userDetailsError = listOf(sessions, devices, events)
                        .filterIsInstance<GotravelResult.Failure>()
                        .firstOrNull()?.message
                )
            }
        }
    }

    // -----------------------------------------------------------------------
    // ЗАКАЗЫ
    // -----------------------------------------------------------------------

    fun loadOrders() {
        _uiState.update { it.copy(ordersLoading = true, ordersError = null) }
        viewModelScope.launch {
            when (val result = repository.adminOrders(page = 1, pageSize = 50)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(ordersLoading = false, orders = result.data.items)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(ordersLoading = false, ordersError = result.message)
                }
            }
        }
    }

    fun adminUpdateOrderStatus(order: OrderDto, status: String) {
        val id = order.id ?: return
        if (_uiState.value.orderActionId != null) return
        _uiState.update { it.copy(orderActionId = "status:$status:$id") }
        viewModelScope.launch {
            when (val result = repository.adminUpdateOrderStatus(id, status)) {
                is GotravelResult.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            orderActionId = null,
                            message = "Статус заказа изменён: $status",
                            orders = state.orders.map {
                                if (it.id == id) it.copy(status = status) else it
                            }
                        )
                    }
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(orderActionId = null, message = result.message)
                }
            }
        }
    }

    fun startAssignPartner(order: OrderDto) = _uiState.update {
        it.copy(
            partnerTargetOrderId = if (it.partnerTargetOrderId == order.id) null else order.id,
            partnerIdInput = order.partnerId.orEmpty()
        )
    }

    fun onPartnerIdChange(value: String) = _uiState.update {
        it.copy(partnerIdInput = value.trim())
    }

    fun assignPartner(order: OrderDto) {
        val orderId = order.id ?: return
        val partner = _uiState.value.partnerIdInput.trim()
        if (partner.isBlank()) {
            _uiState.update { it.copy(message = "Укажите partner_id") }
            return
        }
        if (_uiState.value.orderActionId != null) return
        _uiState.update { it.copy(orderActionId = "partner:$orderId") }
        viewModelScope.launch {
            when (val result = repository.adminAssignPartner(orderId, partner)) {
                is GotravelResult.Success -> _uiState.update { state ->
                    state.copy(
                        orderActionId = null,
                        partnerTargetOrderId = null,
                        message = "Партнёр назначен",
                        orders = state.orders.map {
                            if (it.id == orderId) it.copy(partnerId = partner) else it
                        }
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(orderActionId = null, message = result.message)
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // БЕЗОПАСНОСТЬ
    // -----------------------------------------------------------------------

    fun loadSecurity() {
        _uiState.update {
            it.copy(
                isSecurityLoading = true,
                securityStatsError = null,
                securityEventsError = null,
                adminSessionsError = null
            )
        }
        viewModelScope.launch {
            coroutineScope {
                val statsDeferred = async { repository.adminSecurityStats(hours = 24) }
                val eventsDeferred = async {
                    val state = _uiState.value
                    repository.adminSecurityEvents(
                        email = state.eventFilterEmail.takeIf { v -> v.isNotBlank() },
                        event = state.eventFilterEvent.takeIf { v -> v.isNotBlank() },
                        ip = state.eventFilterIp.takeIf { v -> v.isNotBlank() },
                        success = state.eventFilterSuccess,
                        limit = 50
                    )
                }
                val sessionsDeferred = async { repository.adminSessions(limit = 100) }

                val stats = statsDeferred.await()
                val events = eventsDeferred.await()
                val sessions = sessionsDeferred.await()

                _uiState.update { state ->
                    state.copy(
                        isSecurityLoading = false,
                        securityStats = (stats as? GotravelResult.Success)?.data ?: state.securityStats,
                        securityStatsError = (stats as? GotravelResult.Failure)?.message,
                        securityEvents = (events as? GotravelResult.Success)?.data ?: state.securityEvents,
                        securityEventsError = (events as? GotravelResult.Failure)?.message,
                        adminSessions = (sessions as? GotravelResult.Success)?.data ?: state.adminSessions,
                        adminSessionsError = (sessions as? GotravelResult.Failure)?.message
                    )
                }
            }
        }
    }

    fun onEventFilterEmailChange(value: String) = _uiState.update { it.copy(eventFilterEmail = value.trim()) }
    fun onEventFilterEventChange(value: String) = _uiState.update { it.copy(eventFilterEvent = value.trim()) }
    fun onEventFilterIpChange(value: String) = _uiState.update { it.copy(eventFilterIp = value.trim()) }
    fun onEventFilterSuccessChange(value: Boolean?) = _uiState.update { it.copy(eventFilterSuccess = value) }

    fun applySecurityFilters() {
        if (_uiState.value.isSecurityLoading) return
        _uiState.update { it.copy(isSecurityLoading = true, securityEventsError = null) }
        viewModelScope.launch {
            val state = _uiState.value
            when (
                val result = repository.adminSecurityEvents(
                    email = state.eventFilterEmail.takeIf { it.isNotBlank() },
                    event = state.eventFilterEvent.takeIf { it.isNotBlank() },
                    ip = state.eventFilterIp.takeIf { it.isNotBlank() },
                    success = state.eventFilterSuccess,
                    limit = 50
                )
            ) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(isSecurityLoading = false, securityEvents = result.data)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isSecurityLoading = false, securityEventsError = result.message)
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // КАТАЛОГ: создание сущностей
    // -----------------------------------------------------------------------

    fun onDestNameChange(v: String) = _uiState.update { it.copy(destName = v) }
    fun onDestCountryChange(v: String) = _uiState.update { it.copy(destCountry = v) }
    fun onDestCityChange(v: String) = _uiState.update { it.copy(destCity = v) }
    fun onDestDescriptionChange(v: String) = _uiState.update { it.copy(destDescription = v) }
    fun onDestImageUrlChange(v: String) = _uiState.update { it.copy(destImageUrl = v) }
    fun onDestRatingChange(v: String) = _uiState.update { it.copy(destRating = v) }
    fun onDestPriceChange(v: String) = _uiState.update { it.copy(destPrice = v) }

    fun onTourTitleChange(v: String) = _uiState.update { it.copy(tourTitle = v) }
    fun onTourDestinationIdChange(v: String) = _uiState.update { it.copy(tourDestinationId = v.trim()) }
    fun onTourDescriptionChange(v: String) = _uiState.update { it.copy(tourDescription = v) }
    fun onTourPriceChange(v: String) = _uiState.update { it.copy(tourPrice = v) }
    fun onTourDurationChange(v: String) = _uiState.update { it.copy(tourDurationDays = v) }
    fun onTourImageUrlChange(v: String) = _uiState.update { it.copy(tourImageUrl = v) }

    fun onVoucherTitleChange(v: String) = _uiState.update { it.copy(voucherTitle = v) }
    fun onVoucherDestinationIdChange(v: String) = _uiState.update { it.copy(voucherDestinationId = v.trim()) }
    fun onVoucherDescriptionChange(v: String) = _uiState.update { it.copy(voucherDescription = v) }
    fun onVoucherPriceChange(v: String) = _uiState.update { it.copy(voucherPrice = v) }
    fun onVoucherNightsChange(v: String) = _uiState.update { it.copy(voucherNights = v) }
    fun onVoucherImageUrlChange(v: String) = _uiState.update { it.copy(voucherImageUrl = v) }

    fun onTicketTypeChange(v: String) = _uiState.update { it.copy(ticketType = v) }
    fun onTicketOriginChange(v: String) = _uiState.update { it.copy(ticketOrigin = v) }
    fun onTicketDestinationChange(v: String) = _uiState.update { it.copy(ticketDestination = v) }
    fun onTicketProviderChange(v: String) = _uiState.update { it.copy(ticketProvider = v) }
    fun onTicketPriceChange(v: String) = _uiState.update { it.copy(ticketPrice = v) }
    fun onTicketCarrierChange(v: String) = _uiState.update { it.copy(ticketCarrier = v) }
    fun onTicketNumberChange(v: String) = _uiState.update { it.copy(ticketNumber = v) }
    fun onTicketDepartureAtChange(v: String) = _uiState.update { it.copy(ticketDepartureAt = v) }
    fun onTicketArrivalAtChange(v: String) = _uiState.update { it.copy(ticketArrivalAt = v) }

    private fun create(block: suspend () -> GotravelResult<String>) {
        if (_uiState.value.isCreating) return
        _uiState.update { it.copy(isCreating = true, createError = null, createResult = null) }
        viewModelScope.launch {
            when (val result = block()) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(isCreating = false, createResult = result.data)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isCreating = false, createError = result.message)
                }
            }
        }
    }

    fun createDestination() {
        val s = _uiState.value
        if (s.destName.isBlank()) {
            _uiState.update { it.copy(createError = "Укажите название направления") }
            return
        }
        create {
            when (
                val r = repository.adminCreateDestination(
                    DestinationDto(
                        name = s.destName.trim(),
                        country = s.destCountry.trim().takeIf { it.isNotBlank() },
                        city = s.destCity.trim().takeIf { it.isNotBlank() },
                        description = s.destDescription.trim().takeIf { it.isNotBlank() },
                        imageUrl = s.destImageUrl.trim().takeIf { it.isNotBlank() },
                        rating = s.destRating.toDoubleOrNull(),
                        priceFrom = s.destPrice.toDoubleOrNull(),
                        currency = "USD"
                    )
                )
            ) {
                is GotravelResult.Success -> GotravelResult.Success("Направление создано: id ${r.data.id.orEmpty()}")
                is GotravelResult.Failure -> r
            }
        }
    }

    fun createTour() {
        val s = _uiState.value
        if (s.tourTitle.isBlank() || s.tourDestinationId.isBlank()) {
            _uiState.update { it.copy(createError = "Нужны название тура и destination_id") }
            return
        }
        create {
            when (
                val r = repository.adminCreateTour(
                    TourDto(
                        destinationId = s.tourDestinationId.trim(),
                        title = s.tourTitle.trim(),
                        description = s.tourDescription.trim().takeIf { it.isNotBlank() },
                        price = s.tourPrice.toDoubleOrNull() ?: 0.0,
                        currency = "USD",
                        durationDays = s.tourDurationDays.toIntOrNull() ?: 1,
                        available = true,
                        imageUrl = s.tourImageUrl.trim().takeIf { it.isNotBlank() }
                    )
                )
            ) {
                is GotravelResult.Success -> GotravelResult.Success("Тур создан: id ${r.data.id.orEmpty()}")
                is GotravelResult.Failure -> r
            }
        }
    }

    fun createVoucher() {
        val s = _uiState.value
        if (s.voucherTitle.isBlank() || s.voucherDestinationId.isBlank()) {
            _uiState.update { it.copy(createError = "Нужны название ваучера и destination_id") }
            return
        }
        create {
            when (
                val r = repository.adminCreateVoucher(
                    VoucherDto(
                        title = s.voucherTitle.trim(),
                        description = s.voucherDescription.trim().takeIf { it.isNotBlank() },
                        destinationId = s.voucherDestinationId.trim(),
                        price = s.voucherPrice.toDoubleOrNull() ?: 0.0,
                        currency = "USD",
                        durationNights = s.voucherNights.toIntOrNull() ?: 1,
                        includesFlight = true,
                        includesHotel = true,
                        includesMeal = false,
                        imageUrl = s.voucherImageUrl.trim().takeIf { it.isNotBlank() },
                        isActive = true
                    )
                )
            ) {
                is GotravelResult.Success -> GotravelResult.Success("Ваучер создан: id ${r.data.id.orEmpty()}")
                is GotravelResult.Failure -> r
            }
        }
    }

    fun createTicket() {
        val s = _uiState.value
        if (s.ticketOrigin.isBlank() || s.ticketDestination.isBlank()) {
            _uiState.update { it.copy(createError = "Нужны города отправления и прибытия") }
            return
        }
        create {
            when (
                val r = repository.adminCreateTicket(
                    TicketDto(
                        type = s.ticketType,
                        provider = s.ticketProvider.trim().takeIf { it.isNotBlank() },
                        originCity = s.ticketOrigin.trim(),
                        destinationCity = s.ticketDestination.trim(),
                        departureAt = s.ticketDepartureAt.trim().takeIf { it.isNotBlank() },
                        arrivalAt = s.ticketArrivalAt.trim().takeIf { it.isNotBlank() },
                        price = s.ticketPrice.toDoubleOrNull() ?: 0.0,
                        currency = "USD",
                        carrier = s.ticketCarrier.trim().takeIf { it.isNotBlank() },
                        number = s.ticketNumber.trim().takeIf { it.isNotBlank() },
                        availableSeats = 10
                    )
                )
            ) {
                is GotravelResult.Success -> GotravelResult.Success("Билет создан: id ${r.data.id.orEmpty()}")
                is GotravelResult.Failure -> r
            }
        }
    }

    // -----------------------------------------------------------------------
    // PUSH
    // -----------------------------------------------------------------------

    fun loadPushProvider() {
        _uiState.update { it.copy(isPushProviderLoading = true, pushProviderError = null) }
        viewModelScope.launch {
            when (val result = repository.adminPushProvider()) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(isPushProviderLoading = false, pushProvider = result.data)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isPushProviderLoading = false, pushProviderError = result.message)
                }
            }
        }
    }

    fun onPushUserIdChange(v: String) = _uiState.update { it.copy(pushUserId = v.trim()) }
    fun onPushPlatformChange(v: String) = _uiState.update { it.copy(pushPlatform = v) }
    fun onPushTitleChange(v: String) = _uiState.update { it.copy(pushTitle = v) }
    fun onPushBodyChange(v: String) = _uiState.update { it.copy(pushBody = v) }
    fun onPushDataChange(v: String) = _uiState.update { it.copy(pushData = v) }

    fun sendPush() {
        val s = _uiState.value
        if (s.isSendingPush) return
        if (s.pushTitle.isBlank() || s.pushBody.isBlank()) {
            _uiState.update { it.copy(sendPushError = "Укажите заголовок и текст уведомления") }
            return
        }
        val dataMap = s.pushData.lineSequence()
            .mapNotNull { line ->
                val idx = line.indexOf('=')
                if (idx <= 0) null else line.substring(0, idx).trim() to line.substring(idx + 1).trim()
            }
            .toMap()
        _uiState.update { it.copy(isSendingPush = true, sendPushError = null, sendPushResult = null) }
        viewModelScope.launch {
            when (
                val result = repository.adminSendPush(
                    AdminPushRequest(
                        userId = s.pushUserId.takeIf { it.isNotBlank() },
                        platform = s.pushPlatform.takeIf { it.isNotBlank() },
                        title = s.pushTitle.trim(),
                        body = s.pushBody.trim(),
                        data = dataMap.takeIf { it.isNotEmpty() }
                    )
                )
            ) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isSendingPush = false,
                        sendPushResult = "Рассылка отправлена · получателей: ${result.data}"
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isSendingPush = false, sendPushError = result.message)
                }
            }
        }
    }

    fun clearCreateFeedback() = _uiState.update {
        it.copy(createError = null, createResult = null)
    }
}
