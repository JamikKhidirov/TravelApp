package com.example.traveladmin.ui.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.network.gotravel.dto.AdminSecurityStatsResponse
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.SessionDto
import com.example.traveladmin.ui.adminDateTime
import com.example.traveladmin.ui.components.AdminCard
import com.example.traveladmin.ui.components.ChipTone
import com.example.traveladmin.ui.components.EmptyBlock
import com.example.traveladmin.ui.components.ErrorBlock
import com.example.traveladmin.ui.components.LoadingBlock
import com.example.traveladmin.ui.components.SectionHeader
import com.example.traveladmin.ui.components.StatTile
import com.example.traveladmin.ui.components.StatusChip
import com.example.traveladmin.ui.eventRu
import com.example.traveladmin.ui.orDash

/**
 * Оперативная безопасность: входы, подозрительные IP и активные сессии.
 */
@Composable
fun SecurityScreen(
    onToast: (String) -> Unit,
    viewModel: SecurityViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            onToast(it)
            viewModel.consumeMessage()
        }
    }
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            onToast(it)
            viewModel.consumeError()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(
                    title = "Безопасность",
                    subtitle = uiState.stats?.windowHours?.let { "Окно наблюдения: $it ч" }
                        ?: "Аудит входов и сессий",
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = viewModel::refresh) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Обновить"
                    )
                }
            }
        }

        item {
            SecurityStatsCard(
                state = uiState,
                onRetry = viewModel::refresh
            )
        }

        item {
            SecurityFilters(
                state = uiState,
                onEmailChange = viewModel::onEmailChange,
                onEventChange = viewModel::onEventChange,
                onSuccessFilter = viewModel::setSuccessFilter,
                onSearch = viewModel::searchEvents
            )
        }

        item {
            SectionHeader(
                title = "Журнал входов",
                subtitle = "Записей: ${uiState.events.size}",
                trailing = {
                    if (uiState.isLoading) {
                        StatusChip(text = "Обновление…", tone = ChipTone.Neutral)
                    }
                }
            )
        }

        when {
            uiState.eventsError != null && uiState.events.isEmpty() -> item {
                ErrorBlock(message = uiState.eventsError.orEmpty(), onRetry = viewModel::searchEvents)
            }

            uiState.isLoading && uiState.events.isEmpty() -> item {
                LoadingBlock()
            }

            uiState.events.isEmpty() -> item {
                EmptyBlock("Событий входа нет")
            }

            else -> items(
                items = uiState.events,
                key = { it.id ?: it.toString() }
            ) { event ->
                EventCard(event)
            }
        }

        item {
            SectionHeader(
                title = "Активные сессии",
                subtitle = "Всего: ${uiState.sessions.size}"
            )
        }

        when {
            uiState.sessionsError != null && uiState.sessions.isEmpty() -> item {
                ErrorBlock(message = uiState.sessionsError.orEmpty(), onRetry = viewModel::refresh)
            }

            uiState.sessions.isEmpty() -> item {
                EmptyBlock("Активных сессий нет")
            }

            else -> items(
                items = uiState.sessions,
                key = { it.id ?: it.toString() }
            ) { session ->
                SessionCard(session)
            }
        }
    }
}

@Composable
private fun SecurityStatsCard(
    state: SecurityUiState,
    onRetry: () -> Unit
) {
    AdminCard {
        SectionHeader(
            title = "Сводка за окно",
            subtitle = "Данные /admin/security/stats"
        )

        when {
            state.isLoading && state.stats == null -> LoadingBlock()

            state.statsError != null && state.stats == null -> ErrorBlock(
                message = state.statsError,
                onRetry = onRetry
            )

            state.stats == null -> EmptyBlock("Статистика недоступна")

            else -> StatsContent(state.stats)
        }
    }
}

@Composable
private fun StatsContent(stats: AdminSecurityStatsResponse) {
    val dto = stats.stats
    if (dto == null) {
        EmptyBlock("Сервер не вернул показатели")
        return
    }

    val tiles = listOfNotNull(
        dto.events24h?.let { "События за 24 ч" to it.toString() },
        dto.successfulLogins24h?.let { "Успешные входы" to it.toString() },
        dto.failedLogins24h?.let { "Неудачные входы" to it.toString() },
        dto.blockedLogins24h?.let { "Блокировки" to it.toString() },
        dto.uniqueIps24h?.let { "Уникальные IP" to it.toString() },
        dto.activeSessions?.let { "Активные сессии" to it.toString() },
        dto.totalDevices?.let { "Устройства" to it.toString() },
        dto.blockedUsers?.let { "Заблокированные" to it.toString() }
    )

    Column(
        modifier = Modifier.padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        tiles.chunked(2).forEachIndexed { rowIndex, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { index, (label, value) ->
                    StatTile(
                        label = label,
                        value = value,
                        modifier = Modifier.weight(1f),
                        accent = securityAccent(rowIndex * 2 + index)
                    )
                }
                if (row.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    val topIps = dto.topIps.orEmpty()
    if (topIps.isNotEmpty()) {
        Text(
            text = "Топ IP",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp)
        )
        topIps.take(5).forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Text(
                    text = item.ip.orDash(),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = (item.count ?: 0).toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    val eventsByDay = dto.eventsByDay.orEmpty()
    if (eventsByDay.isNotEmpty()) {
        Text(
            text = "По дням",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp)
        )
        eventsByDay.forEach { day ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
            ) {
                Text(
                    text = day.day.orDash(),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "успех: ${day.success ?: 0} · ошибки: ${day.failed ?: 0}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SecurityFilters(
    state: SecurityUiState,
    onEmailChange: (String) -> Unit,
    onEventChange: (String) -> Unit,
    onSuccessFilter: (Boolean?) -> Unit,
    onSearch: () -> Unit
) {
    AdminCard {
        SectionHeader(
            title = "Фильтры аудита",
            subtitle = "Поиск по email, событию и результату"
        )

        OutlinedTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = { Text("Email") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )

        OutlinedTextField(
            value = state.event,
            onValueChange = onEventChange,
            label = { Text("Событие") },
            placeholder = { Text("login_failed, login_success…") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
        )

        Row(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SUCCESS_OPTIONS.forEach { (value, label) ->
                FilterChip(
                    selected = state.successFilter == value,
                    onClick = { onSuccessFilter(value) },
                    label = { Text(label) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }

        Button(
            onClick = onSearch,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null
            )
            Spacer(Modifier.height(0.dp))
            Text("Применить", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun EventCard(event: AuthEventDto) {
    AdminCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.event.eventRu(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = event.email.orDash(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${event.createdAt.adminDateTime()} · IP: ${event.ip.orDash()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                val platform = event.platform
                val device = event.deviceName
                if (platform != null || device != null) {
                    Text(
                        text = listOfNotNull(platform, device).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!event.reason.isNullOrBlank()) {
                    Text(
                        text = event.reason.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            StatusChip(
                text = if (event.success == true) "Успех" else "Ошибка",
                tone = if (event.success == true) ChipTone.Positive else ChipTone.Negative
            )
        }
    }
}

@Composable
private fun SessionCard(session: SessionDto) {
    AdminCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.deviceName ?: session.device ?: session.platform.orDash(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${session.platform.orDash()} · IP: ${session.ip ?: session.lastIp.orDash()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Text(
                    text = "Вход: ${session.loginAt.adminDateTime()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Активность: ${session.lastSeenAt.adminDateTime()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            when {
                session.revokedAt != null -> StatusChip("Отозвана", ChipTone.Negative)
                session.isCurrent == true -> StatusChip("Текущая", ChipTone.Info)
                session.isActive == false -> StatusChip("Неактивна", ChipTone.Neutral)
                else -> StatusChip("Активна", ChipTone.Positive)
            }
        }
    }
}

@Composable
private fun securityAccent(index: Int): Color {
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        Color(0xFF38BDF8)
    )
    return colors[index % colors.size]
}

private val SUCCESS_OPTIONS = listOf<Pair<Boolean?, String>>(
    null to "Все",
    true to "Успешные",
    false to "Ошибки"
)
