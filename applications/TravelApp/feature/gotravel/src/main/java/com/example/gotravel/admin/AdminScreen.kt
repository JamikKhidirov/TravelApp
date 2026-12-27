package com.example.gotravel.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tour
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.DetailInfoRow
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ExtraCard
import com.example.gotravel.common.ExtraCodeBlock
import com.example.gotravel.common.ExtraErrorBox
import com.example.gotravel.common.ExtraPill
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelFilterChip
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelOutlineButton
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTextField
import com.example.gotravel.common.GotravelTonalButton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.LoginRequiredState
import com.example.gotravel.common.asDateTime
import com.example.gotravel.common.asMoney
import com.example.gotravel.common.prettyJson
import com.example.gotravel.common.shortId
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.SyncJobDto
import com.example.network.gotravel.dto.UserDto
import com.example.network.gotravel.dto.OrderDto

/**
 * Админ-панель GoTravel: обзор, пользователи, заказы, безопасность,
 * создание сущностей каталога и push-рассылки.
 */
@Composable
fun AdminScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    viewModel: AdminViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.syncAuth() }

    val listState = rememberLazyListState()
    listState.GotravelHideBarsOnScroll()
    val collapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GotravelTopBar(
                title = "Админ-панель",
                subtitle = uiState.role?.let { "Роль: $it · /api/v1/admin" } ?: "/api/v1/admin",
                collapsed = collapsed,
                onBack = onBack,
                actions = {
                    IconButton(onClick = viewModel::refreshSection) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Обновить раздел",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                !uiState.isAuthorized -> LoginRequiredState(onLoginClick = onLoginClick)

                uiState.isCheckingAccess -> GotravelListSkeleton(rows = 5)

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    uiState.accessError?.let { warning ->
                        item(key = "access") {
                            ExtraCard(
                                title = if (uiState.role.equals("admin", ignoreCase = true)) {
                                    "Проверьте вход"
                                } else {
                                    "Ограниченный доступ"
                                },
                                subtitle = "Доступ к /admin/* открыт только роли admin. Ниже показаны реальные ответы сервера.",
                                icon = Icons.Outlined.AdminPanelSettings,
                                tint = GotravelAccents.Amber,
                                soft = GotravelAccents.AmberSoft
                            ) {
                                ExtraErrorBox(message = warning)
                                GotravelTonalButton(
                                    text = "Проверить роль ещё раз",
                                    onClick = viewModel::checkAccess,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                )
                            }
                        }
                    }

                    item(key = "sections") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminSection.entries.forEach { section ->
                                GotravelFilterChip(
                                    text = section.title,
                                    selected = uiState.section == section,
                                    onClick = { viewModel.selectSection(section) }
                                )
                            }
                        }
                    }

                    when (uiState.section) {
                        AdminSection.OVERVIEW -> adminOverviewSection(uiState, viewModel)
                        AdminSection.USERS -> adminUsersSection(uiState, viewModel)
                        AdminSection.ORDERS -> adminOrdersSection(uiState, viewModel)
                        AdminSection.SECURITY -> adminSecuritySection(uiState, viewModel)
                        AdminSection.CATALOG -> adminCatalogSection(uiState, viewModel)
                        AdminSection.PUSH -> adminPushSection(uiState, viewModel)
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// ОБЗОР
// ---------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.adminOverviewSection(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    item(key = "stats") {
        ExtraCard(
            title = "Статистика системы",
            subtitle = "GET /api/v1/admin/stats",
            icon = Icons.Outlined.BarChart,
            tint = GotravelAccents.Blue,
            soft = GotravelAccents.BlueSoft
        ) {
            when {
                state.isStatsLoading && state.stats == null -> InlineLoader("Загружаем статистику…")
                state.statsError != null && state.stats == null ->
                    ExtraErrorBox(message = state.statsError)

                state.stats != null -> ExtraCodeBlock(
                    text = prettyJson(state.stats),
                    maxLines = 45
                )

                else -> Text(
                    text = "Нет данных",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (state.statsError != null && state.stats != null) {
                ExtraErrorBox(
                    message = state.statsError,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }

    item(key = "sync_actions") {
        ExtraCard(
            title = "Запуск синхронизации",
            subtitle = "POST /admin/sync и POST /api/v1/sync",
            icon = Icons.Outlined.Sync,
            tint = GotravelAccents.Violet,
            soft = GotravelAccents.VioletSoft
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GotravelPrimaryButton(
                    text = "admin/sync",
                    onClick = viewModel::triggerAdminSync,
                    loading = state.isTriggeringSync,
                    enabled = !state.isTriggeringSync,
                    modifier = Modifier.weight(1f)
                )
                GotravelTonalButton(
                    text = "/sync",
                    onClick = viewModel::triggerTopSync,
                    loading = state.isTriggeringSync,
                    enabled = !state.isTriggeringSync,
                    modifier = Modifier.weight(1f)
                )
            }
            state.syncError?.let {
                ExtraErrorBox(message = it, modifier = Modifier.padding(top = 10.dp))
            }
            state.syncReport?.let { report ->
                ExtraPill(
                    text = "Отчёт POST /sync",
                    container = GotravelAccents.GreenSoft,
                    content = GotravelAccents.Green,
                    modifier = Modifier.padding(top = 10.dp)
                )
                ExtraCodeBlock(
                    text = prettyJson(report),
                    maxLines = 30,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }

    item(key = "jobs_admin_title") {
        SectionLabel("GET /admin/sync-jobs · задач: ${state.syncJobs.size}")
    }
    if (state.syncJobsError != null && state.syncJobs.isEmpty()) {
        item(key = "jobs_admin_error") { ExtraErrorBox(message = state.syncJobsError) }
    } else if (state.syncJobs.isEmpty() && !state.isAdminSyncLoading) {
        item(key = "jobs_admin_empty") { HintLine("Задач нет или доступ запрещён") }
    } else {
        items(state.syncJobs.take(15), key = { "admin-job-" + (it.id ?: it.hashCode()) }) { job ->
            AdminSyncJobRow(job)
        }
    }

    item(key = "jobs_top_title") {
        SectionLabel("GET /api/v1/sync/jobs · задач: ${state.topSyncJobs.size}")
    }
    if (state.topSyncJobsError != null && state.topSyncJobs.isEmpty()) {
        item(key = "jobs_top_error") { ExtraErrorBox(message = state.topSyncJobsError) }
    } else if (state.topSyncJobs.isEmpty() && !state.isAdminSyncLoading) {
        item(key = "jobs_top_empty") { HintLine("Верхнеуровневый журнал пуст") }
    } else {
        items(state.topSyncJobs.take(15), key = { "top-job-" + (it.id ?: it.hashCode()) }) { job ->
            AdminSyncJobRow(job)
        }
    }
}

@Composable
private fun AdminSyncJobRow(job: SyncJobDto) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = job.source ?: "Источник",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "job ${job.id.shortId()} · записей ${job.records ?: 0} · ${job.createdAt.asDateTime()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
                val jobError = job.error
                if (!jobError.isNullOrBlank()) {
                    Text(
                        text = jobError,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            ExtraPill(
                text = job.status ?: "—",
                container = MaterialTheme.colorScheme.surfaceVariant,
                content = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------------------
// ПОЛЬЗОВАТЕЛИ
// ---------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.adminUsersSection(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    if (state.usersLoading && state.users.isEmpty()) {
        item(key = "users_loading") { GotravelListSkeleton(rows = 4) }
        return
    }
    if (state.usersError != null && state.users.isEmpty()) {
        item(key = "users_error") {
            Column {
                ExtraErrorBox(message = state.usersError)
                GotravelTonalButton(
                    text = "Повторить",
                    onClick = viewModel::loadUsers,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                )
            }
        }
        return
    }
    if (state.users.isEmpty()) {
        item(key = "users_empty") { HintLine("Пользователей нет") }
        return
    }
    items(state.users, key = { "user-" + (it.id ?: it.hashCode()) }) { user ->
        AdminUserCard(user = user, state = state, viewModel = viewModel)
    }
}

@Composable
private fun AdminUserCard(
    user: UserDto,
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    val id = user.id.orEmpty()
    val blocked = user.blocked == true
    val expanded = state.selectedUserId == id
    val busy = state.userActionId?.endsWith(id) == true

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = listOfNotNull(user.firstName, user.lastName)
                            .joinToString(" ").trim().ifBlank { "Пользователь" },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user.email ?: id.shortId(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    ExtraPill(
                        text = user.role ?: "user",
                        container = if (user.role.equals("admin", true)) {
                            GotravelAccents.BlueSoft
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        content = if (user.role.equals("admin", true)) {
                            GotravelAccents.Blue
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (blocked) {
                        ExtraPill(
                            text = "заблокирован",
                            container = GotravelAccents.DangerSoft,
                            content = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = "id ${id.shortId()} · вход: ${user.lastLoginAt.asDateTime()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GotravelOutlineButton(
                    text = if (blocked) "Разблокировать" else "Заблокировать",
                    onClick = {
                        if (blocked) viewModel.unblockUser(user) else viewModel.blockUser(user)
                    },
                    loading = state.userActionId == "block:$id",
                    enabled = !busy,
                    contentColor = if (blocked) GotravelAccents.Green else MaterialTheme.colorScheme.error,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.weight(1f)
                )
                GotravelOutlineButton(
                    text = "Детали",
                    onClick = { viewModel.toggleUserDetails(user) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                )
            }
            GotravelOutlineButton(
                text = "Завершить все сессии пользователя",
                onClick = { viewModel.logoutAllUserSessions(user) },
                loading = state.userActionId == "logout:$id",
                enabled = !busy,
                contentColor = GotravelAccents.Amber,
                borderColor = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            )

            if (expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.userDetailsLoading) {
                        InlineLoader("Загружаем сессии, устройства и события…")
                    }
                    state.userDetailsError?.let { ExtraErrorBox(message = it) }
                    Text(
                        text = "Сессии (${state.userSessions.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (state.userSessions.isEmpty() && !state.userDetailsLoading) {
                        HintLine("Сессий нет")
                    } else {
                        state.userSessions.take(6).forEach { session ->
                            SessionMiniRow(session)
                        }
                    }
                    Text(
                        text = "Устройства (${state.userDevices.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (state.userDevices.isEmpty() && !state.userDetailsLoading) {
                        HintLine("Устройств нет")
                    } else {
                        state.userDevices.take(6).forEach { device ->
                            val deviceName = device.name ?: device.id.shortId()
                            val devicePlatform = device.platform ?: "—"
                            val deviceIp = device.lastIp ?: "—"
                            val deviceTrusted = if (device.trusted == true) "да" else "нет"
                            Text(
                                text = "• $deviceName · $devicePlatform · $deviceIp · доверенное: $deviceTrusted",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "События входа (${state.userEvents.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (state.userEvents.isEmpty() && !state.userDetailsLoading) {
                        HintLine("Событий нет")
                    } else {
                        state.userEvents.take(8).forEach { event -> EventMiniRow(event) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionMiniRow(session: SessionDto) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "${session.deviceName ?: session.device ?: "Сессия"} · ${session.platform ?: "—"} · ${session.ip ?: "—"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "id ${session.id.shortId()} · активна: ${if (session.isActive == true) "да" else "нет"} · " +
                "вход ${session.loginAt.asDateTime()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EventMiniRow(event: AuthEventDto) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ExtraPill(
            text = if (event.success == false) "fail" else "ok",
            container = if (event.success == false) GotravelAccents.DangerSoft else GotravelAccents.GreenSoft,
            content = if (event.success == false) MaterialTheme.colorScheme.error else GotravelAccents.Green
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp)
        ) {
            Text(
                text = "${event.event ?: "event"} · ${event.email ?: event.userId.shortId()}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${event.ip ?: "—"} · ${event.createdAt.asDateTime()}" +
                    (event.reason?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ---------------------------------------------------------------------------
// ЗАКАЗЫ
// ---------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.adminOrdersSection(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    if (state.ordersLoading && state.orders.isEmpty()) {
        item(key = "orders_loading") { GotravelListSkeleton(rows = 4) }
        return
    }
    if (state.ordersError != null && state.orders.isEmpty()) {
        item(key = "orders_error") {
            Column {
                ExtraErrorBox(message = state.ordersError)
                GotravelTonalButton(
                    text = "Повторить",
                    onClick = viewModel::loadOrders,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                )
            }
        }
        return
    }
    if (state.orders.isEmpty()) {
        item(key = "orders_empty") { HintLine("Заказов нет") }
        return
    }
    items(state.orders, key = { "admin-order-" + (it.id ?: it.hashCode()) }) { order ->
        AdminOrderCard(order = order, state = state, viewModel = viewModel)
    }
}

@Composable
private fun AdminOrderCard(
    order: OrderDto,
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    val id = order.id.orEmpty()
    val busy = state.orderActionId?.contains(id) == true
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Заказ ${id.shortId()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = order.totalPrice.asMoney(order.currency),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                ExtraPill(
                    text = order.status ?: "—",
                    container = MaterialTheme.colorScheme.surfaceVariant,
                    content = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Клиент: ${order.passengerName ?: "—"} · ${order.passengerEmail ?: "—"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                text = "Партнёр: ${order.partnerId?.takeIf { it.isNotBlank() } ?: "не назначен"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )

            Text(
                text = "PUT /admin/orders/{id}/status",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("pending", "paid", "completed", "cancelled").forEach { status ->
                    GotravelFilterChip(
                        text = status,
                        selected = order.status == status,
                        onClick = { viewModel.adminUpdateOrderStatus(order, status) }
                    )
                }
            }
            if (busy) {
                InlineLoader("Выполняем…", modifier = Modifier.padding(top = 8.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GotravelOutlineButton(
                    text = if (state.partnerTargetOrderId == id) "Скрыть партнёра" else "Назначить партнёра",
                    onClick = { viewModel.startAssignPartner(order) },
                    enabled = !busy,
                    modifier = Modifier.weight(1f)
                )
            }
            if (state.partnerTargetOrderId == id) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GotravelTextField(
                        value = state.partnerIdInput,
                        onValueChange = viewModel::onPartnerIdChange,
                        label = "partner_id",
                        modifier = Modifier.weight(1f)
                    )
                    GotravelTonalButton(
                        text = "ОК",
                        onClick = { viewModel.assignPartner(order) },
                        loading = state.orderActionId == "partner:$id",
                        enabled = !busy,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// БЕЗОПАСНОСТЬ
// ---------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.adminSecuritySection(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    item(key = "sec_stats") {
        ExtraCard(
            title = "Сводка безопасности",
            subtitle = "GET /api/v1/admin/security/stats?hours=24",
            icon = Icons.Outlined.Security,
            tint = GotravelAccents.Green,
            soft = GotravelAccents.GreenSoft
        ) {
            when {
                state.isSecurityLoading && state.securityStats == null ->
                    InlineLoader("Считаем статистику…")

                state.securityStatsError != null && state.securityStats == null ->
                    ExtraErrorBox(message = state.securityStatsError)

                state.securityStats != null -> {
                    val stats = state.securityStats.stats
                    DetailInfoRow("Окно", "${state.securityStats.windowHours ?: 24} ч")
                    DetailInfoRow("Событий за 24ч", (stats?.events24h ?: 0).toString())
                    DetailInfoRow("Успешных входов", (stats?.successfulLogins24h ?: 0).toString())
                    DetailInfoRow("Неудачных входов", (stats?.failedLogins24h ?: 0).toString())
                    DetailInfoRow("Заблокированных входов", (stats?.blockedLogins24h ?: 0).toString())
                    DetailInfoRow("Уникальных IP", (stats?.uniqueIps24h ?: 0).toString())
                    DetailInfoRow("Активных сессий", (stats?.activeSessions ?: 0).toString())
                    DetailInfoRow("Устройств всего", (stats?.totalDevices ?: 0).toString())
                    DetailInfoRow("Заблокированных пользователей", (stats?.blockedUsers ?: 0).toString())
                    val topIps = stats?.topIps.orEmpty()
                    if (topIps.isNotEmpty()) {
                        Text(
                            text = "Топ IP: " + topIps.take(5).joinToString(", ") {
                                "${it.ip.orEmpty()} (${it.count ?: 0})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    val topDevices = stats?.topDevices.orEmpty()
                    if (topDevices.isNotEmpty()) {
                        Text(
                            text = "Топ устройств: " + topDevices.take(4).joinToString(", ") {
                                "${it.device ?: "—"} (${it.count ?: 0})"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }

    item(key = "sec_filters") {
        ExtraCard(
            title = "Журнал событий безопасности",
            subtitle = "GET /api/v1/admin/security/events",
            icon = Icons.Outlined.BarChart,
            tint = GotravelAccents.Violet,
            soft = GotravelAccents.VioletSoft
        ) {
            GotravelTextField(
                value = state.eventFilterEmail,
                onValueChange = viewModel::onEventFilterEmailChange,
                label = "email",
                modifier = Modifier.fillMaxWidth()
            )
            GotravelTextField(
                value = state.eventFilterEvent,
                onValueChange = viewModel::onEventFilterEventChange,
                label = "event (login_success, login_failed…)",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelTextField(
                value = state.eventFilterIp,
                onValueChange = viewModel::onEventFilterIpChange,
                label = "ip",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GotravelFilterChip(
                    text = "Все",
                    selected = state.eventFilterSuccess == null,
                    onClick = { viewModel.onEventFilterSuccessChange(null) }
                )
                GotravelFilterChip(
                    text = "Успешные",
                    selected = state.eventFilterSuccess == true,
                    onClick = { viewModel.onEventFilterSuccessChange(true) }
                )
                GotravelFilterChip(
                    text = "Неудачные",
                    selected = state.eventFilterSuccess == false,
                    onClick = { viewModel.onEventFilterSuccessChange(false) }
                )
            }
            GotravelPrimaryButton(
                text = "Применить фильтры",
                onClick = viewModel::applySecurityFilters,
                loading = state.isSecurityLoading,
                enabled = !state.isSecurityLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }

    if (state.securityEventsError != null && state.securityEvents.isEmpty()) {
        item(key = "sec_events_error") { ExtraErrorBox(message = state.securityEventsError) }
    } else if (state.securityEvents.isEmpty()) {
        item(key = "sec_events_empty") {
            HintLine(if (state.isSecurityLoading) "Загружаем события…" else "Событий не найдено")
        }
    } else {
        items(state.securityEvents, key = { "sec-event-" + (it.id ?: it.hashCode()) }) { event ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    EventMiniRow(event)
                    val agent = event.userAgent
                    if (!agent.isNullOrBlank()) {
                        Text(
                            text = agent,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }

    item(key = "sec_sessions_title") {
        SectionLabel("GET /admin/sessions · всего: ${state.adminSessions.size}")
    }
    if (state.adminSessionsError != null && state.adminSessions.isEmpty()) {
        item(key = "sec_sessions_error") { ExtraErrorBox(message = state.adminSessionsError) }
    } else if (state.adminSessions.isEmpty()) {
        item(key = "sec_sessions_empty") { HintLine("Активных сессий нет") }
    } else {
        items(state.adminSessions.take(40), key = { "sec-session-" + (it.id ?: it.hashCode()) }) { session ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    SessionMiniRow(session)
                    Text(
                        text = "user ${session.deviceId?.let { "dev " + it.shortId() } ?: "—"} · " +
                            "запросов: ${session.requestCount ?: 0} · метод: ${session.lastMethod ?: "—"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// КАТАЛОГ
// ---------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.adminCatalogSection(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    item(key = "catalog_feedback") {
        Column {
            if (state.createError != null) {
                ExtraErrorBox(message = state.createError)
            }
            if (state.createResult != null) {
                ExtraPill(
                    text = state.createResult,
                    container = GotravelAccents.GreenSoft,
                    content = GotravelAccents.Green,
                    modifier = Modifier.padding(top = if (state.createError != null) 6.dp else 0.dp)
                )
            }
        }
    }

    item(key = "create_destination") {
        ExtraCard(
            title = "Новое направление",
            subtitle = "POST /api/v1/admin/destinations",
            icon = Icons.Outlined.Place,
            tint = GotravelAccents.Blue,
            soft = GotravelAccents.BlueSoft
        ) {
            GotravelTextField(
                value = state.destName,
                onValueChange = viewModel::onDestNameChange,
                label = "name *",
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GotravelTextField(
                    value = state.destCountry,
                    onValueChange = viewModel::onDestCountryChange,
                    label = "country",
                    modifier = Modifier.weight(1f)
                )
                GotravelTextField(
                    value = state.destCity,
                    onValueChange = viewModel::onDestCityChange,
                    label = "city",
                    modifier = Modifier.weight(1f)
                )
            }
            GotravelTextField(
                value = state.destDescription,
                onValueChange = viewModel::onDestDescriptionChange,
                label = "description",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelTextField(
                value = state.destImageUrl,
                onValueChange = viewModel::onDestImageUrlChange,
                label = "image_url",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GotravelTextField(
                    value = state.destRating,
                    onValueChange = viewModel::onDestRatingChange,
                    label = "rating",
                    modifier = Modifier.weight(1f)
                )
                GotravelTextField(
                    value = state.destPrice,
                    onValueChange = viewModel::onDestPriceChange,
                    label = "price_from",
                    modifier = Modifier.weight(1f)
                )
            }
            GotravelPrimaryButton(
                text = "Создать направление",
                onClick = viewModel::createDestination,
                loading = state.isCreating,
                enabled = !state.isCreating,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }

    item(key = "create_tour") {
        ExtraCard(
            title = "Новый тур",
            subtitle = "POST /api/v1/admin/tours",
            icon = Icons.Outlined.Tour,
            tint = GotravelAccents.Violet,
            soft = GotravelAccents.VioletSoft
        ) {
            GotravelTextField(
                value = state.tourTitle,
                onValueChange = viewModel::onTourTitleChange,
                label = "title *",
                modifier = Modifier.fillMaxWidth()
            )
            GotravelTextField(
                value = state.tourDestinationId,
                onValueChange = viewModel::onTourDestinationIdChange,
                label = "destination_id *",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelTextField(
                value = state.tourDescription,
                onValueChange = viewModel::onTourDescriptionChange,
                label = "description",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GotravelTextField(
                    value = state.tourPrice,
                    onValueChange = viewModel::onTourPriceChange,
                    label = "price",
                    modifier = Modifier.weight(1f)
                )
                GotravelTextField(
                    value = state.tourDurationDays,
                    onValueChange = viewModel::onTourDurationChange,
                    label = "duration_days",
                    modifier = Modifier.weight(1f)
                )
            }
            GotravelTextField(
                value = state.tourImageUrl,
                onValueChange = viewModel::onTourImageUrlChange,
                label = "image_url",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelPrimaryButton(
                text = "Создать тур",
                onClick = viewModel::createTour,
                loading = state.isCreating,
                enabled = !state.isCreating,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }

    item(key = "create_voucher") {
        ExtraCard(
            title = "Новый ваучер",
            subtitle = "POST /api/v1/admin/vouchers",
            icon = Icons.Outlined.Hotel,
            tint = GotravelAccents.Green,
            soft = GotravelAccents.GreenSoft
        ) {
            GotravelTextField(
                value = state.voucherTitle,
                onValueChange = viewModel::onVoucherTitleChange,
                label = "title *",
                modifier = Modifier.fillMaxWidth()
            )
            GotravelTextField(
                value = state.voucherDestinationId,
                onValueChange = viewModel::onVoucherDestinationIdChange,
                label = "destination_id *",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelTextField(
                value = state.voucherDescription,
                onValueChange = viewModel::onVoucherDescriptionChange,
                label = "description",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GotravelTextField(
                    value = state.voucherPrice,
                    onValueChange = viewModel::onVoucherPriceChange,
                    label = "price",
                    modifier = Modifier.weight(1f)
                )
                GotravelTextField(
                    value = state.voucherNights,
                    onValueChange = viewModel::onVoucherNightsChange,
                    label = "duration_nights",
                    modifier = Modifier.weight(1f)
                )
            }
            GotravelTextField(
                value = state.voucherImageUrl,
                onValueChange = viewModel::onVoucherImageUrlChange,
                label = "image_url",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelPrimaryButton(
                text = "Создать ваучер",
                onClick = viewModel::createVoucher,
                loading = state.isCreating,
                enabled = !state.isCreating,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }

    item(key = "create_ticket") {
        ExtraCard(
            title = "Новый билет",
            subtitle = "POST /api/v1/admin/tickets",
            icon = Icons.Outlined.FlightTakeoff,
            tint = GotravelAccents.Pink,
            soft = GotravelAccents.PinkSoft
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("flight", "train", "bus").forEach { type ->
                    GotravelFilterChip(
                        text = type,
                        selected = state.ticketType == type,
                        onClick = { viewModel.onTicketTypeChange(type) }
                    )
                }
            }
            GotravelTextField(
                value = state.ticketOrigin,
                onValueChange = viewModel::onTicketOriginChange,
                label = "origin_city *",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
            GotravelTextField(
                value = state.ticketDestination,
                onValueChange = viewModel::onTicketDestinationChange,
                label = "destination_city *",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GotravelTextField(
                    value = state.ticketProvider,
                    onValueChange = viewModel::onTicketProviderChange,
                    label = "provider",
                    modifier = Modifier.weight(1f)
                )
                GotravelTextField(
                    value = state.ticketPrice,
                    onValueChange = viewModel::onTicketPriceChange,
                    label = "price",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GotravelTextField(
                    value = state.ticketCarrier,
                    onValueChange = viewModel::onTicketCarrierChange,
                    label = "carrier",
                    modifier = Modifier.weight(1f)
                )
                GotravelTextField(
                    value = state.ticketNumber,
                    onValueChange = viewModel::onTicketNumberChange,
                    label = "number",
                    modifier = Modifier.weight(1f)
                )
            }
            GotravelTextField(
                value = state.ticketDepartureAt,
                onValueChange = viewModel::onTicketDepartureAtChange,
                label = "departure_at (ISO-8601)",
                placeholder = "2027-06-01T09:00:00Z",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelTextField(
                value = state.ticketArrivalAt,
                onValueChange = viewModel::onTicketArrivalAtChange,
                label = "arrival_at (ISO-8601)",
                placeholder = "2027-06-01T12:30:00Z",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelPrimaryButton(
                text = "Создать билет",
                onClick = viewModel::createTicket,
                loading = state.isCreating,
                enabled = !state.isCreating,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// PUSH
// ---------------------------------------------------------------------------

private fun androidx.compose.foundation.lazy.LazyListScope.adminPushSection(
    state: AdminUiState,
    viewModel: AdminViewModel
) {
    item(key = "push_provider") {
        ExtraCard(
            title = "Push-провайдер",
            subtitle = "GET /api/v1/admin/push/provider",
            icon = Icons.Outlined.CloudSync,
            tint = GotravelAccents.Teal,
            soft = GotravelAccents.TealSoft
        ) {
            when {
                state.isPushProviderLoading && state.pushProvider == null ->
                    InlineLoader("Проверяем провайдера…")

                state.pushProviderError != null && state.pushProvider == null ->
                    ExtraErrorBox(message = state.pushProviderError)

                state.pushProvider != null -> ExtraCodeBlock(
                    text = prettyJson(state.pushProvider),
                    maxLines = 30
                )
            }
            GotravelTonalButton(
                text = "Обновить сведения о провайдере",
                onClick = viewModel::loadPushProvider,
                loading = state.isPushProviderLoading,
                enabled = !state.isPushProviderLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }

    item(key = "push_send") {
        ExtraCard(
            title = "Отправить push-рассылку",
            subtitle = "POST /api/v1/admin/push · пустые получатели = всем устройствам",
            icon = Icons.Outlined.Campaign,
            tint = GotravelAccents.Pink,
            soft = GotravelAccents.PinkSoft
        ) {
            GotravelTextField(
                value = state.pushUserId,
                onValueChange = viewModel::onPushUserIdChange,
                label = "user_id (необязательно)",
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Платформа",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp)
            )
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(null to "Все", "android" to "Android", "ios" to "iOS", "web" to "Web").forEach { (value, label) ->
                    GotravelFilterChip(
                        text = label,
                        selected = state.pushPlatform == value.orEmpty(),
                        onClick = { viewModel.onPushPlatformChange(value.orEmpty()) }
                    )
                }
            }
            GotravelTextField(
                value = state.pushTitle,
                onValueChange = viewModel::onPushTitleChange,
                label = "title *",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
            GotravelTextField(
                value = state.pushBody,
                onValueChange = viewModel::onPushBodyChange,
                label = "body *",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelTextField(
                value = state.pushData,
                onValueChange = viewModel::onPushDataChange,
                label = "data (key=value, по строке)",
                placeholder = "screen=promo\npromo_id=42",
                singleLine = false,
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            state.sendPushError?.let {
                ExtraErrorBox(message = it, modifier = Modifier.padding(top = 10.dp))
            }
            state.sendPushResult?.let {
                ExtraPill(
                    text = it,
                    container = GotravelAccents.GreenSoft,
                    content = GotravelAccents.Green,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            GotravelPrimaryButton(
                text = "Отправить рассылку",
                onClick = viewModel::sendPush,
                loading = state.isSendingPush,
                enabled = !state.isSendingPush,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Мелкие элементы
// ---------------------------------------------------------------------------

@Composable
private fun InlineLoader(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
private fun HintLine(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp)
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 4.dp, top = 6.dp)
    )
}
