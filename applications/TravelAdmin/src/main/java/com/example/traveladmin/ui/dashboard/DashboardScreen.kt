package com.example.traveladmin.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.network.gotravel.dto.SyncJobDto
import com.example.traveladmin.ui.adminDate
import com.example.traveladmin.ui.adminDateTime
import com.example.traveladmin.ui.components.AdminCard
import com.example.traveladmin.ui.components.ChipTone
import com.example.traveladmin.ui.components.EmptyBlock
import com.example.traveladmin.ui.components.ErrorBlock
import com.example.traveladmin.ui.components.LoadingBlock
import com.example.traveladmin.ui.components.SectionHeader
import com.example.traveladmin.ui.components.StatTile
import com.example.traveladmin.ui.components.StatusChip
import com.example.traveladmin.ui.orDash
import com.example.traveladmin.ui.prettyJson
import com.example.traveladmin.ui.scalarStats
import com.example.traveladmin.ui.syncStatusRu
import com.google.gson.JsonObject

/**
 * Обзорный экран админки: состояние сервера, цифры, синхронизация и push.
 */
@Composable
fun DashboardScreen(
    onToast: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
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
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            DashboardHero(
                isLoading = uiState.isLoading,
                hasError = uiState.statsError != null,
                onRefresh = viewModel::refresh
            )
        }
        item {
            StatsSection(state = uiState, onRetry = viewModel::refresh)
        }
        item {
            PushProviderSection(provider = uiState.provider)
        }
        item {
            SyncSection(
                state = uiState,
                onSync = viewModel::triggerSync
            )
        }
        item {
            PushFormSection(
                state = uiState,
                onUserChange = viewModel::onPushUserChange,
                onPlatformChange = viewModel::onPushPlatformChange,
                onTitleChange = viewModel::onPushTitleChange,
                onBodyChange = viewModel::onPushBodyChange,
                onSend = viewModel::sendPush
            )
        }
        item { Spacer(Modifier.height(4.dp)) }
    }
}

@Composable
private fun DashboardHero(
    isLoading: Boolean,
    hasError: Boolean,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF14532D), Color(0xFF0C4A6E))
                )
            )
            .padding(20.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Панель управления",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Сводка, синхронизация и уведомления",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = onRefresh) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Обновить",
                            tint = Color.White
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            StatusChip(
                text = when {
                    hasError -> "Нет связи с сервером"
                    isLoading -> "Проверяем соединение…"
                    else -> "Сервер доступен"
                },
                tone = when {
                    hasError -> ChipTone.Negative
                    isLoading -> ChipTone.Neutral
                    else -> ChipTone.Positive
                }
            )
        }
    }
}

@Composable
private fun StatsSection(
    state: DashboardUiState,
    onRetry: () -> Unit
) {
    AdminCard {
        SectionHeader(
            title = "Сводка сервиса",
            subtitle = "Данные /admin/stats"
        )

        when {
            state.isLoading && state.stats == null -> LoadingBlock()

            state.statsError != null -> ErrorBlock(
                message = state.statsError,
                onRetry = onRetry
            )

            state.stats == null -> EmptyBlock("Сервер не вернул статистику")

            else -> {
                val stats = state.stats
                val entries = stats.scalarStats()
                if (entries.isEmpty()) {
                    Text(
                        text = "Сервер вернул вложенные данные — смотрите JSON ниже.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                } else {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        entries.chunked(2).forEachIndexed { rowIndex, row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEachIndexed { index, (label, value) ->
                                    StatTile(
                                        label = label,
                                        value = value,
                                        modifier = Modifier.weight(1f),
                                        accent = accentAt(rowIndex * 2 + index)
                                    )
                                }
                                if (row.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                JsonPreview(json = stats)
            }
        }
    }
}

@Composable
private fun JsonPreview(json: JsonObject) {
    var expanded by remember { mutableStateOf(false) }

    TextButton(
        onClick = { expanded = !expanded },
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Text(if (expanded) "Скрыть JSON" else "Показать JSON")
    }

    if (expanded) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = json.prettyJson(),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            )
        }
    }
}

@Composable
private fun PushProviderSection(provider: JsonObject?) {
    AdminCard {
        SectionHeader(
            title = "Push-провайдер",
            subtitle = "Канал доставки уведомлений"
        )

        if (provider == null) {
            Text(
                text = "Статус провайдера недоступен",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            return@AdminCard
        }

        val pretty = provider.prettyJson()
        val configured = pretty.replace(" ", "").replace("\n", "").length > 4

        StatusChip(
            text = if (configured) "Настроен" else "Не настроен",
            tone = if (configured) ChipTone.Positive else ChipTone.Warning,
            modifier = Modifier.padding(top = 10.dp)
        )

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
        ) {
            Text(
                text = pretty,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                maxLines = 8,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(12.dp)
            )
        }
    }
}

@Composable
private fun SyncSection(
    state: DashboardUiState,
    onSync: () -> Unit
) {
    AdminCard {
        SectionHeader(
            title = "Синхронизация каталога",
            subtitle = if (state.jobs.isEmpty()) {
                "Запусков ещё не было"
            } else {
                "Последние запуски: ${state.jobs.size}"
            }
        )

        Button(
            onClick = onSync,
            enabled = !state.isSyncing,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.padding(top = 12.dp)
        ) {
            if (state.isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Sync,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Запустить синхронизацию")
            }
        }

        if (state.jobsError != null) {
            Text(
                text = state.jobsError,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        state.jobs.take(5).forEach { job ->
            SyncJobRow(job = job)
        }
    }
}

@Composable
private fun SyncJobRow(job: SyncJobDto) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = job.source.orDash(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${job.createdAt.adminDateTime()} · записей: ${job.records ?: 0}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
            if (!job.error.isNullOrBlank()) {
                Text(
                    text = job.error.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        StatusChip(
            text = job.status.syncStatusRu(),
            tone = when (job.status) {
                "completed" -> ChipTone.Positive
                "failed" -> ChipTone.Negative
                "running" -> ChipTone.Info
                else -> ChipTone.Neutral
            }
        )
    }
}

@Composable
private fun PushFormSection(
    state: DashboardUiState,
    onUserChange: (String) -> Unit,
    onPlatformChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onBodyChange: (String) -> Unit,
    onSend: () -> Unit
) {
    AdminCard {
        SectionHeader(
            title = "Push-рассылка",
            subtitle = "Всем устройствам или конкретному пользователю"
        )

        OutlinedTextField(
            value = state.pushUserId,
            onValueChange = onUserChange,
            label = { Text("User ID (необязательно)") },
            placeholder = { Text("Оставьте пустым для рассылки всем") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        )

        Text(
            text = "Платформа",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(PUSH_PLATFORMS) { (key, label) ->
                FilterChip(
                    selected = state.pushPlatform == key,
                    onClick = { onPlatformChange(key) },
                    label = { Text(label) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }

        OutlinedTextField(
            value = state.pushTitle,
            onValueChange = onTitleChange,
            label = { Text("Заголовок") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = state.pushBody,
            onValueChange = onBodyChange,
            label = { Text("Текст уведомления") },
            minLines = 3,
            maxLines = 5,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
        )

        Button(
            onClick = onSend,
            enabled = !state.isSendingPush,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            if (state.isSendingPush) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Отправить уведомление")
            }
        }

        Text(
            text = "Пустой User ID — рассылка на все устройства выбранной платформы.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun accentAt(index: Int): Color {
    val colors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        Color(0xFF38BDF8)
    )
    return colors[index % colors.size]
}

private val PUSH_PLATFORMS = listOf(
    "all" to "Все",
    "android" to "Android",
    "ios" to "iOS",
    "web" to "Web"
)
