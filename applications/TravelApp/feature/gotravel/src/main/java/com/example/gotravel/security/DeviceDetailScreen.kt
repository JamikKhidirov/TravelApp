package com.example.gotravel.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.ExtraCard
import com.example.gotravel.common.ExtraErrorBox
import com.example.gotravel.common.ExtraPill
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelOutlineButton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.asDateTime
import com.example.gotravel.common.shortId
import com.example.network.gotravel.dto.DeviceDto

/**
 * Детальная карточка устройства: доверие, блокировка, удаление.
 */
@Composable
fun DeviceDetailScreen(
    deviceId: String,
    onBack: () -> Unit,
    viewModel: DeviceDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(deviceId) { viewModel.start(deviceId) }
    LaunchedEffect(uiState.deleted) {
        if (uiState.deleted) onBack()
    }
    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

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
                title = "Устройство",
                subtitle = "GET /api/v1/auth/devices/{id}",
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
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val device = uiState.device
            when {
                uiState.isLoading && device == null -> GotravelListSkeleton(rows = 4)

                uiState.error != null && device == null -> ErrorState(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::retry
                )

                device == null -> EmptyState(
                    title = "Устройство не найдено",
                    subtitle = "Возможно, оно уже удалено из аккаунта"
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "summary") {
                        DeviceSummaryCard(device)
                    }

                    item(key = "actions") {
                        ExtraCard(
                            title = "Управление доступом",
                            subtitle = "POST /trust · /block · DELETE /auth/devices/{id}",
                            icon = Icons.Outlined.Devices,
                            tint = GotravelAccents.Blue,
                            soft = GotravelAccents.BlueSoft
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GotravelOutlineButton(
                                    text = if (device.trusted == true) "Снять доверие" else "Доверять",
                                    onClick = viewModel::toggleTrust,
                                    loading = uiState.busyAction == "trust",
                                    enabled = uiState.busyAction == null,
                                    modifier = Modifier.weight(1f)
                                )
                                GotravelOutlineButton(
                                    text = if (device.blocked == true) "Разблокировать" else "Заблокировать",
                                    onClick = viewModel::toggleBlock,
                                    loading = uiState.busyAction == "block",
                                    enabled = uiState.busyAction == null,
                                    contentColor = if (device.blocked == true) {
                                        GotravelAccents.Green
                                    } else {
                                        GotravelAccents.Amber
                                    },
                                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            GotravelOutlineButton(
                                text = if (uiState.busyAction == "delete") "Удаляем…" else "Удалить устройство",
                                onClick = viewModel::delete,
                                loading = uiState.busyAction == "delete",
                                enabled = uiState.busyAction == null,
                                contentColor = MaterialTheme.colorScheme.error,
                                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            )
                        }
                    }

                    if (uiState.error != null) {
                        item(key = "error") {
                            ExtraErrorBox(message = uiState.error.orEmpty())
                        }
                    }

                    item(key = "raw") {
                        ExtraCard(
                            title = "Все поля устройства",
                            subtitle = "Ответ сервера без обработки",
                            icon = Icons.Outlined.Devices,
                            tint = GotravelAccents.Teal,
                            soft = GotravelAccents.TealSoft
                        ) {
                            DeviceField("id", device.id)
                            DeviceField("user_id", device.userId)
                            DeviceField("fingerprint", device.fingerprint)
                            DeviceField("name", device.name)
                            DeviceField("platform", device.platform)
                            DeviceField("user_agent", device.userAgent)
                            DeviceField("first_ip", device.firstIp)
                            DeviceField("last_ip", device.lastIp)
                            DeviceField("login_count", device.loginCount?.toString())
                            DeviceField("first_seen_at", device.firstSeenAt.asDateTime())
                            DeviceField("last_seen_at", device.lastSeenAt.asDateTime())
                            DeviceField("trusted", device.trusted?.toString())
                            DeviceField("blocked", device.blocked?.toString())
                            DeviceField("active_sessions", device.activeSessions?.toString())
                            DeviceField("current", device.current?.toString())
                            DeviceField("ips", device.ips?.joinToString(", ").orEmpty().takeIf { it.isNotBlank() })
                            DeviceField("session_ids", device.sessionIds?.joinToString(", ").orEmpty().takeIf { it.isNotBlank() })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceSummaryCard(device: DeviceDto) {
    val blocked = device.blocked == true
    val trusted = device.trusted == true
    ExtraCard(
        title = device.name?.takeIf { it.isNotBlank() } ?: "Устройство ${device.id.shortId()}",
        subtitle = listOfNotNull(
            device.platform?.takeIf { it.isNotBlank() },
            device.lastIp?.takeIf { it.isNotBlank() }?.let { "IP $it" }
        ).joinToString(" · ").ifBlank { "Нет дополнительных данных" },
        icon = Icons.Outlined.Devices,
        tint = when {
            blocked -> MaterialTheme.colorScheme.error
            trusted -> GotravelAccents.Green
            else -> GotravelAccents.Blue
        },
        soft = when {
            blocked -> GotravelAccents.DangerSoft
            trusted -> GotravelAccents.GreenSoft
            else -> GotravelAccents.BlueSoft
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (trusted) {
                ExtraPill("Доверенное", GotravelAccents.GreenSoft, GotravelAccents.Green)
            }
            if (blocked) {
                ExtraPill("Заблокировано", GotravelAccents.DangerSoft, MaterialTheme.colorScheme.error)
            }
            if (device.current == true) {
                ExtraPill("Текущее", GotravelAccents.BlueSoft, GotravelAccents.Blue)
            }
            if (!trusted && !blocked && device.current != true) {
                ExtraPill("Обычное", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            text = "Входов: ${device.loginCount ?: 0} · активных сессий: ${device.activeSessions ?: 0}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp)
        )
        Text(
            text = "Последняя активность: ${device.lastSeenAt.asDateTime()}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun DeviceField(label: String, value: String?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            text = value?.takeIf { it.isNotBlank() } ?: "—",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.62f)
        )
    }
}
