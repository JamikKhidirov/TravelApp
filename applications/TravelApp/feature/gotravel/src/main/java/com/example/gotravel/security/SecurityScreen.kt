package com.example.gotravel.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.LoginRequiredState
import com.example.gotravel.common.asDateTime
import com.example.uikit.uicomponents.buttons.MainButton

/**
 * Профиль + безопасность: кто вошёл, сводка, активные сессии, устройства,
 * кнопка выхода.
 */
@Composable
fun SecurityScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: SecurityViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.loggedOut) {
        if (uiState.loggedOut) onLoggedOut()
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = { GotravelTopBar(title = "Профиль и безопасность", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->

        when {
            !uiState.isAuthorized -> LoginRequiredState(onLoginClick = onLoginClick)

            uiState.isLoading -> GotravelListSkeleton(rows = 3)

            uiState.error != null -> ErrorState(
                message = uiState.error!!,
                onRetry = viewModel::refresh
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { ProfileCard(uiState) }

                uiState.summary?.let { summary ->
                    item { SummaryCard(uiState, summary) }
                }

                item {
                    Text(
                        text = "Активные сессии (${uiState.sessions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (uiState.sessions.isEmpty()) {
                    item {
                        Text(
                            text = "Список сессий пуст",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(uiState.sessions, key = { it.id ?: it.hashCode().toString() }) { session ->
                        SessionCard(
                            deviceName = session.deviceName ?: session.device ?: "Устройство",
                            platform = session.platform,
                            ip = session.lastIp ?: session.ip,
                            lastSeen = session.lastSeenAt ?: session.loginAt,
                            isCurrent = session.isCurrent == true,
                            isRevoking = uiState.revokingId == session.id,
                            onRevoke = { session.id?.let(viewModel::revokeSession) }
                        )
                    }
                }

                item {
                    Text(
                        text = "Устройства (${uiState.devices.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (uiState.devices.isEmpty()) {
                    item {
                        Text(
                            text = "Данных об устройствах нет",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(uiState.devices, key = { it.id ?: it.hashCode().toString() }) { device ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = device.name ?: device.platform ?: "Устройство",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = listOfNotNull(
                                        device.platform,
                                        device.lastIp,
                                        device.trusted?.let { if (it) "доверенное" else "не доверенное" }
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Последний вход: ${device.lastSeenAt.asDateTime()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    MainButton(
                        textButton = if (uiState.isLoggingOut) "Выходим…" else "Выйти из аккаунта",
                        onClickButton = viewModel::logout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileCard(uiState: SecurityUiState) {
    val profile = uiState.profile
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = listOfNotNull(profile?.firstName, profile?.lastName)
                    .joinToString(" ")
                    .ifBlank { "Пользователь" },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = profile?.email ?: "—",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Роль: ${profile?.role ?: "—"}",
                    style = MaterialTheme.typography.labelMedium
                )
                profile?.phone?.let {
                    Text(text = "Тел.: $it", style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(
                text = "MFA: ${if (profile?.mfaEnabled == true) "включена" else "выключена"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun SummaryCard(
    uiState: SecurityUiState,
    summary: com.example.network.gotravel.dto.SecuritySummaryDto
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Сводка безопасности",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Сессий: ${summary.totalSessions ?: 0} " +
                    "(активных ${summary.activeSessions ?: 0}) · " +
                    "устройств: ${summary.totalDevices ?: 0}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                text = "Успешных входов за 24ч: ${summary.successfulLogins24h ?: 0} · " +
                    "неудачных: ${summary.failedLogins24h ?: 0}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Последний вход: ${summary.lastLoginAt.asDateTime()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!uiState.devices.isEmpty()) {
                Text(
                    text = "Всего устройств: ${uiState.devices.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SessionCard(
    deviceName: String,
    platform: String?,
    ip: String?,
    lastSeen: String?,
    isCurrent: Boolean,
    isRevoking: Boolean,
    onRevoke: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = deviceName + if (isCurrent) "  (текущая)" else "",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = listOfNotNull(platform, ip).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Активность: ${lastSeen.asDateTime()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isCurrent) {
                OutlinedButton(
                    onClick = onRevoke,
                    enabled = !isRevoking
                ) {
                    Text(if (isRevoking) "…" else "Завершить")
                }
            }
        }
    }
}
