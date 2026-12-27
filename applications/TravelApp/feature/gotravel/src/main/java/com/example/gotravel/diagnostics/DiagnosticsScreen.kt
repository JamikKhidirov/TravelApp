package com.example.gotravel.diagnostics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.DetailFactRow
import com.example.gotravel.common.DetailFactTile
import com.example.gotravel.common.DetailSectionTitle
import com.example.gotravel.common.ExtraCard
import com.example.gotravel.common.ExtraCodeBlock
import com.example.gotravel.common.ExtraErrorBox
import com.example.gotravel.common.ExtraPill
import com.example.gotravel.common.ExtraStatusDot
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.asDateTime
import com.example.gotravel.common.formatUptime
import com.example.gotravel.common.prettyJson
import com.example.gotravel.common.shortId
import com.example.network.gotravel.dto.HealthDto
import com.example.network.gotravel.dto.SourceDto
import com.example.network.gotravel.dto.SyncJobDto

/**
 * Диагностика сервера: health, версия API, источники каталога,
 * журнал синхронизаций и запуск синхронизации (для роли admin).
 */
@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    viewModel: DiagnosticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    listState.GotravelHideBarsOnScroll()
    val collapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GotravelTopBar(
                title = "Диагностика",
                subtitle = "Health, источники и синхронизация",
                collapsed = collapsed,
                onBack = onBack,
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Обновить",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (uiState.isLoading && uiState.health == null) {
            GotravelListSkeleton(rows = 5)
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "health") {
                    HealthCard(
                        health = uiState.health,
                        healthError = uiState.healthError,
                        versioned = uiState.versionedHealth,
                        versionedError = uiState.versionedError
                    )
                }

                item(key = "sync_trigger") {
                    ExtraCard(
                        title = "Синхронизация каталога",
                        subtitle = "POST /api/v1/sync · запускает обход источников (роль admin)",
                        icon = Icons.Outlined.Sync,
                        tint = GotravelAccents.Violet,
                        soft = GotravelAccents.VioletSoft
                    ) {
                        GotravelPrimaryButton(
                            text = "Запустить синхронизацию",
                            onClick = viewModel::triggerSync,
                            loading = uiState.isSyncing,
                            enabled = !uiState.isSyncing,
                            modifier = Modifier.fillMaxWidth()
                        )
                        uiState.syncError?.let {
                            ExtraErrorBox(message = it, modifier = Modifier.padding(top = 10.dp))
                        }
                        uiState.syncReport?.let { report ->
                            ExtraPill(
                                text = "Отчёт получен",
                                container = GotravelAccents.GreenSoft,
                                content = GotravelAccents.Green,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                            ExtraCodeBlock(
                                text = prettyJson(report),
                                maxLines = 40,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }

                item(key = "jobs_title") {
                    DetailSectionTitle(
                        title = "Журнал синхронизаций",
                        subtitle = "GET /api/v1/sync/jobs · задач: ${uiState.syncJobs.size}"
                    )
                }

                if (uiState.syncJobsError != null && uiState.syncJobs.isEmpty()) {
                    item(key = "jobs_error") {
                        ExtraErrorBox(message = uiState.syncJobsError.orEmpty())
                    }
                } else if (uiState.syncJobs.isEmpty()) {
                    item(key = "jobs_empty") {
                        Text(
                            text = "Задач синхронизации пока нет",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                } else {
                    items(
                        items = uiState.syncJobs,
                        key = { it.id ?: "${it.source}-${it.createdAt}-${it.hashCode()}" }
                    ) { job -> SyncJobCard(job) }
                }

                item(key = "sources_title") {
                    DetailSectionTitle(
                        title = "Источники данных",
                        subtitle = "GET /api/v1/sources · доступно: ${uiState.sources.size}"
                    )
                }

                if (uiState.sourcesError != null && uiState.sources.isEmpty()) {
                    item(key = "sources_error") {
                        ExtraErrorBox(message = uiState.sourcesError.orEmpty())
                    }
                } else {
                    items(
                        items = uiState.sources,
                        key = { it.name ?: it.hashCode().toString() }
                    ) { source -> SourceCard(source) }
                }
            }
        }
    }
}

@Composable
private fun HealthCard(
    health: HealthDto?,
    healthError: String?,
    versioned: HealthDto?,
    versionedError: String?
) {
    ExtraCard(
        title = "Состояние сервера",
        subtitle = "GET /health и GET /api/v1/health",
        icon = Icons.Outlined.MonitorHeart,
        tint = if (health != null) GotravelAccents.Green else MaterialTheme.colorScheme.error,
        soft = if (health != null) GotravelAccents.GreenSoft else GotravelAccents.DangerSoft
    ) {
        if (health != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExtraStatusDot(GotravelAccents.Green)
                Text(
                    text = "Статус: ${health.status ?: "—"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            DetailFactRow(modifier = Modifier.padding(top = 12.dp)) {
                DetailFactTile(
                    icon = Icons.Outlined.Storage,
                    label = "База данных",
                    value = health.db ?: "—",
                    tint = GotravelAccents.Blue,
                    soft = GotravelAccents.BlueSoft,
                    modifier = Modifier.weight(1f)
                )
                DetailFactTile(
                    icon = Icons.Outlined.Dns,
                    label = "Окружение",
                    value = health.env ?: "—",
                    tint = GotravelAccents.Violet,
                    soft = GotravelAccents.VioletSoft,
                    modifier = Modifier.weight(1f)
                )
            }
            DetailFactRow(modifier = Modifier.padding(top = 8.dp)) {
                DetailFactTile(
                    icon = Icons.Outlined.CloudDone,
                    label = "Uptime",
                    value = formatUptime(health.uptime),
                    tint = GotravelAccents.Green,
                    soft = GotravelAccents.GreenSoft,
                    modifier = Modifier.weight(1.3f)
                )
                DetailFactTile(
                    icon = Icons.Outlined.Sync,
                    label = "Версия",
                    value = health.version ?: "—",
                    tint = GotravelAccents.Amber,
                    soft = GotravelAccents.AmberSoft,
                    modifier = Modifier.weight(0.7f)
                )
            }
        } else {
            ExtraErrorBox(message = healthError ?: "Сервер не ответил на /health")
        }

        val versionedOk = versioned != null
        Row(
            modifier = Modifier.padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExtraStatusDot(
                if (versionedOk) GotravelAccents.Green else MaterialTheme.colorScheme.error
            )
            Text(
                text = if (versionedOk) {
                    "GET /api/v1/health → ${versioned?.status ?: "ok"}"
                } else {
                    "GET /api/v1/health → ${versionedError ?: "нет ответа"}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun SyncJobCard(job: SyncJobDto) {
    val status = job.status?.lowercase()
    val accent = when (status) {
        "completed", "done", "success" -> GotravelAccents.Green to GotravelAccents.GreenSoft
        "failed", "error" -> GotravelAccents.Pink to GotravelAccents.PinkSoft
        "running" -> GotravelAccents.Blue to GotravelAccents.BlueSoft
        else -> GotravelAccents.Amber to GotravelAccents.AmberSoft
    }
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
                        text = job.source ?: "Источник",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "job ${job.id.shortId()} · записей: ${job.records ?: 0}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                ExtraPill(
                    text = job.status ?: "—",
                    container = accent.second,
                    content = accent.first
                )
            }
            val jobError = job.error
            if (!jobError.isNullOrBlank()) {
                ExtraErrorBox(
                    message = jobError,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            if (!job.createdAt.isNullOrBlank()) {
                Text(
                    text = "создано: ${job.createdAt.asDateTime()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SourceCard(source: SourceDto) {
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
                        text = source.name ?: "Источник",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    val sourceDescription = source.description
                    if (!sourceDescription.isNullOrBlank()) {
                        Text(
                            text = sourceDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                ExtraPill(
                    text = source.kind ?: "source",
                    container = GotravelAccents.BlueSoft,
                    content = GotravelAccents.Blue
                )
            }
            Row(
                modifier = Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (source.destinations == true) {
                    ExtraPill("Направления", GotravelAccents.VioletSoft, GotravelAccents.Violet)
                }
                if (source.tours == true) {
                    ExtraPill("Туры", GotravelAccents.GreenSoft, GotravelAccents.Green)
                }
                if (source.tickets == true) {
                    ExtraPill("Билеты", GotravelAccents.PinkSoft, GotravelAccents.Pink)
                }
                if (source.requiresApiKey == true) {
                    ExtraPill("Нужен API-ключ", GotravelAccents.AmberSoft, GotravelAccents.Amber)
                }
            }
        }
    }
}
