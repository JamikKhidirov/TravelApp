package com.example.traveladmin.ui.users

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.UserDto
import com.example.traveladmin.ui.adminDate
import com.example.traveladmin.ui.adminDateTime
import com.example.traveladmin.ui.components.AdminCard
import com.example.traveladmin.ui.components.AvatarBadge
import com.example.traveladmin.ui.components.ChipTone
import com.example.traveladmin.ui.components.EmptyBlock
import com.example.traveladmin.ui.components.ErrorBlock
import com.example.traveladmin.ui.components.InfoRow
import com.example.traveladmin.ui.components.LoadMoreRow
import com.example.traveladmin.ui.components.LoadingBlock
import com.example.traveladmin.ui.components.SectionHeader
import com.example.traveladmin.ui.components.StatusChip
import com.example.traveladmin.ui.eventRu
import com.example.traveladmin.ui.initials
import com.example.traveladmin.ui.orDash
import com.example.traveladmin.ui.roleRu
import com.example.traveladmin.ui.yesNo

/**
 * Пользователи сервиса: блокировки, завершение сессий, аудит устройства.
 */
@Composable
fun UsersScreen(
    onToast: (String) -> Unit,
    viewModel: UsersViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var blockTarget by remember { mutableStateOf<UserDto?>(null) }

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

    val list = uiState.list
    val visibleUsers = if (uiState.onlyBlocked) {
        list.items.filter { it.blocked == true }
    } else {
        list.items
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = "Пользователи",
                subtitle = "Всего: ${list.total ?: list.items.size}",
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = viewModel::refresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Обновить"
                )
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !uiState.onlyBlocked,
                onClick = { viewModel.setBlockedFilter(false) },
                label = { Text("Все") },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
            FilterChip(
                selected = uiState.onlyBlocked,
                onClick = { viewModel.setBlockedFilter(true) },
                label = { Text("Заблокированные") },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            when {
                list.isLoading && list.items.isEmpty() -> LoadingBlock()

                list.error != null && list.items.isEmpty() -> ErrorBlock(
                    message = list.error,
                    onRetry = viewModel::refresh
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (visibleUsers.isEmpty()) {
                        item {
                            EmptyBlock(
                                text = if (uiState.onlyBlocked) {
                                    "Заблокированных пользователей нет"
                                } else {
                                    "Пользователей пока нет"
                                }
                            )
                        }
                    }

                    items(
                        items = visibleUsers,
                        key = { it.id ?: it.email ?: it.toString() }
                    ) { user ->
                        UserCard(
                            user = user,
                            isBusy = uiState.actionUserId == user.id,
                            onBlock = { blockTarget = user },
                            onUnblock = { user.id?.let(viewModel::unblock) },
                            onLogoutAll = { user.id?.let(viewModel::logoutAll) },
                            onDetails = { user.id?.let(viewModel::openDetails) }
                        )
                    }

                    item {
                        LoadMoreRow(
                            isLoading = list.isLoading,
                            isEndReached = list.isEndReached,
                            onLoadMore = viewModel::loadMore
                        )
                    }
                }
            }
        }
    }

    blockTarget?.let { user ->
        BlockUserDialog(
            user = user,
            onConfirm = { reason ->
                user.id?.let { viewModel.block(it, reason) }
                blockTarget = null
            },
            onDismiss = { blockTarget = null }
        )
    }

    if (uiState.detailsUserId != null) {
        val detailsUser = list.items.firstOrNull { it.id == uiState.detailsUserId }
        if (detailsUser != null) {
            UserDetailsDialog(
                user = detailsUser,
                details = uiState.details,
                onDismiss = viewModel::closeDetails
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserCard(
    user: UserDto,
    isBusy: Boolean,
    onBlock: () -> Unit,
    onUnblock: () -> Unit,
    onLogoutAll: () -> Unit,
    onDetails: () -> Unit
) {
    AdminCard {
        Row(verticalAlignment = Alignment.Top) {
            AvatarBadge(initials(user.firstName, user.lastName, user.email))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Text(
                    text = listOfNotNull(user.firstName, user.lastName)
                        .joinToString(" ")
                        .ifBlank { user.email.orDash() },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = user.email.orDash(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    modifier = Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusChip(
                        text = user.role.roleRu(),
                        tone = when (user.role) {
                            "admin" -> ChipTone.Info
                            "partner" -> ChipTone.Warning
                            else -> ChipTone.Neutral
                        }
                    )
                    if (user.blocked == true) {
                        StatusChip(text = "Заблокирован", tone = ChipTone.Negative)
                    }
                    if (user.mfaEnabled == true) {
                        StatusChip(text = "MFA", tone = ChipTone.Positive)
                    }
                }
            }
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .size(20.dp),
                    strokeWidth = 2.dp
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        InfoRow(label = "Последний вход", value = user.lastLoginAt.adminDateTime())
        InfoRow(label = "Создан", value = user.createdAt.adminDate())
        InfoRow(label = "ID", value = user.id.orDash())

        FlowRow(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (user.blocked == true) {
                OutlinedButton(onClick = onUnblock) {
                    Text("Разблокировать")
                }
            } else {
                OutlinedButton(onClick = onBlock) {
                    Text("Заблокировать")
                }
            }
            TextButton(onClick = onDetails) {
                Text("Сессии и события")
            }
            TextButton(onClick = onLogoutAll) {
                Text("Выйти везде")
            }
        }
    }
}

@Composable
private fun BlockUserDialog(
    user: UserDto,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Заблокировать пользователя") },
        text = {
            Column {
                Text(
                    text = user.email.orDash(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Причина (необязательно)") },
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(reason) }) {
                Text("Заблокировать", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
private fun UserDetailsDialog(
    user: UserDto,
    details: UserDetailsUi,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Сессии и события",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = user.email.orDash(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть")
                    }
                }

                if (details.isLoading) {
                    LoadingBlock(text = "Загружаем сессии…")
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        if (details.error != null) {
                            Text(
                                text = details.error,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }

                        DetailSection(title = "Сессии", count = details.sessions.size) {
                            details.sessions.forEach { SessionRow(it) }
                        }
                        DetailSection(title = "Устройства", count = details.devices.size) {
                            details.devices.forEach { DeviceRow(it) }
                        }
                        DetailSection(title = "События входа", count = details.events.size) {
                            details.events.forEach { EventRow(it) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    count: Int,
    content: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(8.dp))
        StatusChip(text = count.toString(), tone = ChipTone.Neutral)
    }
    content()
}

@Composable
private fun SessionRow(session: SessionDto) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = session.deviceName ?: session.device ?: session.platform.orDash(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            StatusChip(
                text = when {
                    session.revokedAt != null -> "Отозвана"
                    session.isActive == false -> "Неактивна"
                    else -> "Активна"
                },
                tone = when {
                    session.revokedAt != null -> ChipTone.Negative
                    session.isActive == false -> ChipTone.Neutral
                    else -> ChipTone.Positive
                }
            )
        }
        Text(
            text = "IP: ${session.ip ?: session.lastIp.orDash()} · " +
                "вход: ${session.loginAt.adminDateTime()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun DeviceRow(device: DeviceDto) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = device.name ?: device.platform ?: device.fingerprint.orDash(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (device.blocked == true) {
                StatusChip(text = "Заблокировано", tone = ChipTone.Negative)
            } else if (device.trusted == true) {
                StatusChip(text = "Доверенное", tone = ChipTone.Positive)
            }
        }
        Text(
            text = "IP: ${device.lastIp ?: device.firstIp.orDash()} · " +
                "входов: ${device.loginCount ?: 0} · " +
                "доверенное: ${device.trusted.yesNo()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun EventRow(event: AuthEventDto) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = event.event.eventRu(),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${event.createdAt.adminDateTime()} · IP: ${event.ip.orDash()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!event.reason.isNullOrBlank()) {
                Text(
                    text = event.reason.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        StatusChip(
            text = if (event.success == true) "Успех" else "Ошибка",
            tone = if (event.success == true) ChipTone.Positive else ChipTone.Negative
        )
    }
}
