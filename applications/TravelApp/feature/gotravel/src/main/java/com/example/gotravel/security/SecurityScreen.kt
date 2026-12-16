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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.LoginRequiredState
import com.example.gotravel.common.asDateTime
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.DeviceTokenDto
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.SessionIpDto
import com.example.uikit.uicomponents.buttons.MainButton

/**
 * Профиль + безопасность: редактирование профиля, смена пароля, MFA (TOTP),
 * сводка, активные сессии с IP, устройства (доверие/блокировка/удаление),
 * история входов, push-устройства и выходы.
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
                item {
                    ProfileCard(
                        uiState = uiState,
                        onStartEdit = viewModel::startEditProfile,
                        onCancelEdit = viewModel::cancelEditProfile,
                        onFirstNameChange = viewModel::onEditFirstNameChange,
                        onLastNameChange = viewModel::onEditLastNameChange,
                        onPhoneChange = viewModel::onEditPhoneChange,
                        onSave = viewModel::saveProfile
                    )
                }

                item {
                    PasswordCard(
                        uiState = uiState,
                        onToggle = viewModel::togglePasswordForm,
                        onOldChange = viewModel::onOldPasswordChange,
                        onNewChange = viewModel::onNewPasswordChange,
                        onSave = viewModel::changePassword
                    )
                }

                item {
                    MfaCard(
                        uiState = uiState,
                        onSetup = viewModel::setupMfa,
                        onCodeChange = viewModel::onMfaCodeChange,
                        onEnable = viewModel::enableMfa,
                        onDisable = viewModel::disableMfa
                    )
                }

                uiState.summary?.let { summary ->
                    item { SummaryCard(summary) }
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
                        val ips = uiState.sessionIps
                            ?.takeIf { it.sessionId == session.id }
                            ?.ips
                        SessionCard(
                            session = session,
                            isRevoking = uiState.revokingId == session.id,
                            isIpsLoading = uiState.sessionIpsLoadingId == session.id,
                            ips = ips,
                            onRevoke = { session.id?.let(viewModel::revokeSession) },
                            onShowIps = { session.id?.let(viewModel::showSessionIps) }
                        )
                    }
                }

                item {
                    OutlinedButton(
                        onClick = viewModel::logoutOthers,
                        enabled = !uiState.isLoggingOutOthers && !uiState.isLoggingOut,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (uiState.isLoggingOutOthers) "Завершаем…" else "Завершить другие сессии")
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
                        DeviceCard(
                            device = device,
                            isBusy = uiState.deviceActionId == device.id,
                            onTrust = { viewModel.toggleTrust(device) },
                            onBlock = { viewModel.toggleBlock(device) },
                            onDelete = { viewModel.deleteDevice(device) }
                        )
                    }
                }

                item {
                    PushDevicesSection(
                        devices = uiState.pushDevices,
                        isBusy = uiState.isRegisteringPush,
                        onRegister = viewModel::registerCurrentPushDevice,
                        onUnregister = viewModel::unregisterPushDevice
                    )
                }

                item {
                    Text(
                        text = "История входов",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (uiState.loginHistory.isEmpty()) {
                    item {
                        Text(
                            text = "История входов пуста",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(
                        uiState.loginHistory,
                        key = { it.id ?: "${it.createdAt}-${it.event}-${it.hashCode()}" }
                    ) { event ->
                        LoginEventCard(event)
                    }
                }

                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    OutlinedButton(
                        onClick = viewModel::logoutAll,
                        enabled = !uiState.isLoggingOut,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Выйти на всех устройствах")
                    }
                }

                item {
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
private fun ProfileCard(
    uiState: SecurityUiState,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onFirstNameChange: (String) -> Unit,
    onLastNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onSave: () -> Unit
) {
    val profile = uiState.profile
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (uiState.isEditingProfile) {
                Text(
                    text = "Редактирование профиля",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = uiState.editFirstName,
                    onValueChange = onFirstNameChange,
                    label = { Text("Имя") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
                OutlinedTextField(
                    value = uiState.editLastName,
                    onValueChange = onLastNameChange,
                    label = { Text("Фамилия") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
                OutlinedTextField(
                    value = uiState.editPhone,
                    onValueChange = onPhoneChange,
                    label = { Text("Телефон") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
                uiState.profileError?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onSave,
                        enabled = !uiState.isSavingProfile
                    ) {
                        Text(if (uiState.isSavingProfile) "Сохраняем…" else "Сохранить")
                    }
                    TextButton(onClick = onCancelEdit, enabled = !uiState.isSavingProfile) {
                        Text("Отмена")
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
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
                    }
                    TextButton(onClick = onStartEdit) { Text("Изменить") }
                }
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
                    text = "MFA: ${if (profile?.mfaEnabled == true || uiState.mfaStatus?.enabled == true) "включена" else "выключена"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun PasswordCard(
    uiState: SecurityUiState,
    onToggle: () -> Unit,
    onOldChange: (String) -> Unit,
    onNewChange: (String) -> Unit,
    onSave: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Пароль",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onToggle, enabled = !uiState.isChangingPassword) {
                    Text(if (uiState.showPasswordForm) "Скрыть" else "Сменить")
                }
            }
            if (uiState.showPasswordForm) {
                OutlinedTextField(
                    value = uiState.oldPassword,
                    onValueChange = onOldChange,
                    label = { Text("Текущий пароль") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                )
                OutlinedTextField(
                    value = uiState.newPassword,
                    onValueChange = onNewChange,
                    label = { Text("Новый пароль (минимум 6 символов)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
                uiState.passwordError?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                Button(
                    onClick = onSave,
                    enabled = !uiState.isChangingPassword,
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    Text(if (uiState.isChangingPassword) "Меняем…" else "Сменить пароль")
                }
            }
        }
    }
}

@Composable
private fun MfaCard(
    uiState: SecurityUiState,
    onSetup: () -> Unit,
    onCodeChange: (String) -> Unit,
    onEnable: () -> Unit,
    onDisable: () -> Unit
) {
    val enabled = uiState.mfaStatus?.enabled == true
    val setup = uiState.mfaSetup
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Двухфакторная аутентификация (MFA)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (enabled) "Статус: включена (TOTP)" else "Статус: выключена",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )

            if (setup != null) {
                Text(
                    text = "Добавьте секрет в Google Authenticator (или другое TOTP-приложение), " +
                        "затем введите 6-значный код ниже.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
                setup.secret?.let { secret ->
                    Text(
                        text = "Секрет: $secret",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                setup.otpauthUrl?.let { url ->
                    Text(
                        text = "Ссылка: $url",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                OutlinedTextField(
                    value = uiState.mfaCode,
                    onValueChange = onCodeChange,
                    label = { Text("6-значный код") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
                Button(
                    onClick = onEnable,
                    enabled = !uiState.isMfaBusy,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(if (uiState.isMfaBusy) "Проверяем…" else "Включить MFA")
                }
            } else if (enabled) {
                OutlinedTextField(
                    value = uiState.mfaCode,
                    onValueChange = onCodeChange,
                    label = { Text("Текущий код для отключения") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
                OutlinedButton(
                    onClick = onDisable,
                    enabled = !uiState.isMfaBusy,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(if (uiState.isMfaBusy) "Проверяем…" else "Отключить MFA")
                }
            } else {
                Button(
                    onClick = onSetup,
                    enabled = !uiState.isMfaBusy,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(if (uiState.isMfaBusy) "Готовим секрет…" else "Настроить MFA")
                }
            }

            uiState.mfaError?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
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
            summary.uniqueIps?.takeIf { it.isNotEmpty() }?.let { ips ->
                Text(
                    text = "Уникальные IP: ${ips.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: SessionDto,
    isRevoking: Boolean,
    isIpsLoading: Boolean,
    ips: List<SessionIpDto>?,
    onRevoke: () -> Unit,
    onShowIps: () -> Unit
) {
    val isCurrent = session.isCurrent == true
    val deviceName = session.deviceName ?: session.device ?: "Устройство"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deviceName + if (isCurrent) "  (текущая)" else "",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = listOfNotNull(
                            session.platform,
                            session.lastIp ?: session.ip
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Активность: ${(session.lastSeenAt ?: session.loginAt).asDateTime()}",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onShowIps,
                    enabled = !isIpsLoading && session.id != null
                ) {
                    Text(if (isIpsLoading) "Загружаем IP…" else "IP-адреса")
                }
            }

            ips?.let { list ->
                if (list.isEmpty()) {
                    Text(
                        text = "История IP для сессии пуста",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    list.forEach { item ->
                        Text(
                            text = buildString {
                                append(item.ip ?: "—")
                                append(" · запросов: ${item.requestCount ?: 0}")
                                item.firstSeenAt?.let { append(" · с ${it.asDateTime()}") }
                                item.lastSeenAt?.let { append(" · до ${it.asDateTime()}") }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceCard(
    device: DeviceDto,
    isBusy: Boolean,
    onTrust: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit
) {
    val trusted = device.trusted == true
    val blocked = device.blocked == true
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = (device.name ?: device.platform ?: "Устройство") +
                    if (device.current == true) "  (текущее)" else "",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = listOfNotNull(
                    device.platform,
                    device.lastIp,
                    if (trusted) "доверенное" else "не доверенное",
                    if (blocked) "заблокировано" else null
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Последний вход: ${device.lastSeenAt.asDateTime()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = onTrust, enabled = !isBusy && device.id != null) {
                    Text(if (trusted) "Снять доверие" else "Доверять")
                }
                TextButton(onClick = onDelete, enabled = !isBusy && device.id != null) {
                    Text("Удалить")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = onBlock, enabled = !isBusy && device.id != null) {
                    Text(if (blocked) "Разблокировать" else "Заблокировать")
                }
            }
        }
    }
}

@Composable
private fun PushDevicesSection(
    devices: List<DeviceTokenDto>,
    isBusy: Boolean,
    onRegister: () -> Unit,
    onUnregister: (String) -> Unit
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
                text = "Push-уведомления (${devices.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Токен этого устройства привязывается к аккаунту через /api/v1/devices/register.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
            OutlinedButton(
                onClick = onRegister,
                enabled = !isBusy,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Text(if (isBusy) "Регистрируем…" else "Зарегистрировать это устройство")
            }
            if (devices.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            }
            devices.forEach { device ->
                val token = device.token
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = device.platform ?: "android",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = token?.let { t ->
                                if (t.length > 24) "${t.take(24)}…" else t
                            } ?: "—",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (token != null) {
                        TextButton(
                            onClick = { onUnregister(token) },
                            enabled = !isBusy
                        ) {
                            Text("Удалить")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginEventCard(event: AuthEventDto) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = (event.event ?: "событие") +
                    if (event.success == false) " (ошибка)" else "",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = listOfNotNull(
                    event.ip,
                    event.platform,
                    event.deviceName
                ).joinToString(" · ").ifBlank { "—" },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!event.reason.isNullOrBlank()) {
                Text(
                    text = "Причина: ${event.reason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = event.createdAt.asDateTime(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
