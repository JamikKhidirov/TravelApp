package com.example.gotravel.security

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelBottomBarHeight
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelOutlineButton
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTag
import com.example.gotravel.common.GotravelTextField
import com.example.gotravel.common.GotravelTonalButton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.GotravelTabBottomPadding
import com.example.gotravel.common.IconTile
import com.example.gotravel.common.LoginRequiredState
import com.example.gotravel.common.SectionHeader
import com.example.gotravel.common.asDateTime
import com.example.network.gotravel.dto.AuthEventDto
import com.example.network.gotravel.dto.DeviceDto
import com.example.network.gotravel.dto.DeviceTokenDto
import com.example.network.gotravel.dto.SecuritySummaryDto
import com.example.network.gotravel.dto.SessionDto
import com.example.network.gotravel.dto.SessionIpDto

/**
 * Профиль и безопасность в едином стиле GoTravel:
 * шапка профиля, сводка, пароль и MFA, сессии с IP, устройства,
 * push-уведомления, история входов и выход из аккаунта.
 */
@Composable
fun SecurityScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    onLoggedOut: () -> Unit,
    onOpenDevice: (String) -> Unit = {},
    onOpenMore: () -> Unit = {},
    viewModel: SecurityViewModel = hiltViewModel()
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GotravelTopBar(
                title = "Профиль",
                subtitle = "Личные данные и безопасность",
                collapsed = collapsed,
                onBack = onBack
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = GotravelBottomBarHeight)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                !uiState.isAuthorized -> LoginRequiredState(onLoginClick = onLoginClick)

                uiState.isLoading -> GotravelListSkeleton(rows = 4)

                uiState.error != null -> ErrorState(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::refresh
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = GotravelTabBottomPadding
                    ),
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

                    uiState.summary?.let { summary ->
                        item { SummaryCard(summary) }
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

                    item {
                        SectionHeader(
                            title = "Активные сессии",
                            subtitle = "Устройства, с которых выполнен вход",
                            modifier = Modifier.padding(horizontal = 0.dp, vertical = 0.dp)
                        )
                    }

                    if (uiState.sessions.isEmpty()) {
                        item { EmptyHint("Список сессий пуст") }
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
                        GotravelOutlineButton(
                            text = if (uiState.isLoggingOutOthers) "Завершаем…" else "Завершить другие сессии",
                            onClick = viewModel::logoutOthers,
                            enabled = !uiState.isLoggingOutOthers && !uiState.isLoggingOut,
                            loading = uiState.isLoggingOutOthers,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        SectionHeader(
                            title = "Устройства",
                            subtitle = "Доверенные и заблокированные",
                            modifier = Modifier.padding(horizontal = 0.dp, vertical = 0.dp)
                        )
                    }

                    if (uiState.devices.isEmpty()) {
                        item { EmptyHint("Данных об устройствах нет") }
                    } else {
                        items(uiState.devices, key = { it.id ?: it.hashCode().toString() }) { device ->
                            DeviceCard(
                                device = device,
                                isBusy = uiState.deviceActionId == device.id,
                                onOpen = { device.id?.let(onOpenDevice) },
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
                            manualToken = uiState.manualPushToken,
                            onManualTokenChange = viewModel::onManualPushTokenChange,
                            onRegisterManual = viewModel::registerManualPushToken,
                            onRegister = viewModel::registerCurrentPushDevice,
                            onUnregister = viewModel::unregisterPushDevice
                        )
                    }

                    item {
                        SectionHeader(
                            title = "История входов",
                            subtitle = uiState.loginHistoryTotal?.let { "Всего событий: $it" },
                            modifier = Modifier.padding(horizontal = 0.dp, vertical = 0.dp)
                        )
                    }

                    if (uiState.loginHistory.isEmpty()) {
                        item { EmptyHint("История входов пуста") }
                    } else {
                        items(
                            uiState.loginHistory,
                            key = { it.id ?: "${it.createdAt}-${it.event}-${it.hashCode()}" }
                        ) { event ->
                            LoginEventCard(event)
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GotravelOutlineButton(
                                text = "Все разделы GoTravel · события, passkeys, OAuth, realtime",
                                onClick = onOpenMore,
                                modifier = Modifier.fillMaxWidth()
                            )
                            GotravelOutlineButton(
                                text = "Выйти на всех устройствах",
                                onClick = viewModel::logoutAll,
                                enabled = !uiState.isLoggingOut,
                                loading = uiState.isLoggingOut,
                                contentColor = MaterialTheme.colorScheme.error,
                                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            )
                            GotravelPrimaryButton(
                                text = if (uiState.isLoggingOut) "Выходим…" else "Выйти из аккаунта",
                                onClick = viewModel::logout,
                                enabled = !uiState.isLoggingOut,
                                loading = uiState.isLoggingOut,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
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
    val fullName = listOfNotNull(profile?.firstName, profile?.lastName)
        .filter { it.isNotBlank() }
        .joinToString(" ")
        .ifBlank { "Пользователь" }
    val initials = listOfNotNull(profile?.firstName, profile?.lastName)
        .mapNotNull { it.trim().firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .take(2)
        .ifBlank { "G" }
    val mfaEnabled = profile?.mfaEnabled == true || uiState.mfaStatus?.enabled == true

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (uiState.isEditingProfile) {
                Text(
                    text = "Редактирование профиля",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GotravelTextField(
                        value = uiState.editFirstName,
                        onValueChange = onFirstNameChange,
                        label = "Имя",
                        modifier = Modifier.fillMaxWidth()
                    )
                    GotravelTextField(
                        value = uiState.editLastName,
                        onValueChange = onLastNameChange,
                        label = "Фамилия",
                        modifier = Modifier.fillMaxWidth()
                    )
                    GotravelTextField(
                        value = uiState.editPhone,
                        onValueChange = onPhoneChange,
                        label = "Телефон",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                uiState.profileError?.let { error ->
                    InlineError(error)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GotravelPrimaryButton(
                        text = if (uiState.isSavingProfile) "Сохраняем…" else "Сохранить",
                        onClick = onSave,
                        enabled = !uiState.isSavingProfile,
                        loading = uiState.isSavingProfile,
                        modifier = Modifier.weight(1f)
                    )
                    GotravelOutlineButton(
                        text = "Отмена",
                        onClick = onCancelEdit,
                        enabled = !uiState.isSavingProfile,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 14.dp)
                    ) {
                        Text(
                            text = fullName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = profile?.email ?: "—",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    GotravelTonalButton(
                        text = "Изменить",
                        onClick = onStartEdit
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProfileFact(
                        icon = Icons.Outlined.Smartphone,
                        label = "Телефон",
                        value = profile?.phone?.takeIf { it.isNotBlank() } ?: "Не указан",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileFact(
                        icon = Icons.Outlined.Shield,
                        label = "Защита",
                        value = if (mfaEnabled) "MFA включена" else "MFA выключена",
                        modifier = Modifier.weight(1f)
                    )
                }

                val role = profile?.role?.takeIf { it.isNotBlank() }
                if (role != null) {
                    GotravelTag(
                        text = "Роль: $role",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileFact(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.padding(start = 8.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(summary: SecuritySummaryDto) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Сводка безопасности",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStat(
                    icon = Icons.Outlined.Devices,
                    value = (summary.activeSessions ?: 0).toString(),
                    label = "активных сессий",
                    tint = GotravelAccents.Blue,
                    soft = GotravelAccents.BlueSoft,
                    modifier = Modifier.weight(1f)
                )
                SummaryStat(
                    icon = Icons.Outlined.PhoneAndroid,
                    value = (summary.totalDevices ?: 0).toString(),
                    label = "устройств",
                    tint = GotravelAccents.Violet,
                    soft = GotravelAccents.VioletSoft,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStat(
                    icon = Icons.Outlined.Key,
                    value = (summary.successfulLogins24h ?: 0).toString(),
                    label = "входов за сутки",
                    tint = GotravelAccents.Green,
                    soft = GotravelAccents.GreenSoft,
                    modifier = Modifier.weight(1f)
                )
                SummaryStat(
                    icon = Icons.Outlined.Lock,
                    value = (summary.failedLogins24h ?: 0).toString(),
                    label = "неудачных попыток",
                    tint = if ((summary.failedLogins24h ?: 0) > 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    soft = if ((summary.failedLogins24h ?: 0) > 0) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Последний вход: ${summary.lastLoginAt.asDateTime()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 7.dp)
                )
            }
            summary.uniqueIps?.takeIf { it.isNotEmpty() }?.let { ips ->
                Text(
                    text = "Уникальные IP: ${ips.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SummaryStat(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    soft: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            IconTile(
                icon = icon,
                tint = tint,
                background = soft,
                size = 34.dp,
                iconSize = 18.dp,
                shape = RoundedCornerShape(10.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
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
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Key,
                    tint = GotravelAccents.Blue,
                    background = GotravelAccents.BlueSoft,
                    size = 42.dp,
                    iconSize = 21.dp,
                    shape = RoundedCornerShape(13.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        text = "Пароль",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Смена пароля завершит другие сессии",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onToggle, enabled = !uiState.isChangingPassword) {
                    Text(
                        text = if (uiState.showPasswordForm) "Скрыть" else "Сменить",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (uiState.showPasswordForm) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GotravelTextField(
                        value = uiState.oldPassword,
                        onValueChange = onOldChange,
                        label = "Текущий пароль",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    GotravelTextField(
                        value = uiState.newPassword,
                        onValueChange = onNewChange,
                        label = "Новый пароль (минимум 6 символов)",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                uiState.passwordError?.let { error -> InlineError(error) }
                GotravelPrimaryButton(
                    text = if (uiState.isChangingPassword) "Меняем…" else "Сменить пароль",
                    onClick = onSave,
                    enabled = !uiState.isChangingPassword,
                    loading = uiState.isChangingPassword,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Shield,
                    tint = if (enabled) GotravelAccents.Green else GotravelAccents.Violet,
                    background = if (enabled) GotravelAccents.GreenSoft else GotravelAccents.VioletSoft,
                    size = 42.dp,
                    iconSize = 21.dp,
                    shape = RoundedCornerShape(13.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        text = "Двухфакторная аутентификация",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (enabled) "Включена · TOTP-приложение" else "Выключена · рекомендуется включить",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                GotravelTag(
                    text = if (enabled) "Вкл" else "Выкл",
                    containerColor = if (enabled) GotravelAccents.GreenSoft else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (enabled) GotravelAccents.Green else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (setup != null) {
                Text(
                    text = "Добавьте секрет в Google Authenticator (или другое TOTP-приложение), " +
                        "затем введите 6-значный код ниже.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
                setup.secret?.let { secret ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Секретный ключ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = secret,
                                style = MaterialTheme.typography.titleSmall,
                                fontSize = 15.sp,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
                setup.otpauthUrl?.let { url ->
                    Text(
                        text = "Ссылка: $url",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                GotravelTextField(
                    value = uiState.mfaCode,
                    onValueChange = onCodeChange,
                    label = "6-значный код",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                )
                MfaError(uiState.mfaError)
                GotravelPrimaryButton(
                    text = if (uiState.isMfaBusy) "Проверяем…" else "Включить MFA",
                    onClick = onEnable,
                    enabled = !uiState.isMfaBusy,
                    loading = uiState.isMfaBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
            } else if (enabled) {
                GotravelTextField(
                    value = uiState.mfaCode,
                    onValueChange = onCodeChange,
                    label = "Текущий код для отключения",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
                MfaError(uiState.mfaError)
                GotravelOutlineButton(
                    text = if (uiState.isMfaBusy) "Проверяем…" else "Отключить MFA",
                    onClick = onDisable,
                    enabled = !uiState.isMfaBusy,
                    loading = uiState.isMfaBusy,
                    contentColor = MaterialTheme.colorScheme.error,
                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
            } else {
                MfaError(uiState.mfaError)
                GotravelPrimaryButton(
                    text = if (uiState.isMfaBusy) "Готовим секрет…" else "Настроить MFA",
                    onClick = onSetup,
                    enabled = !uiState.isMfaBusy,
                    loading = uiState.isMfaBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun MfaError(error: String?) {
    if (error != null) InlineError(error)
}

@Composable
private fun InlineError(error: String) {
    Text(
        text = error,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(top = 8.dp)
    )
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
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = if (isCurrent) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Devices,
                    tint = if (isCurrent) GotravelAccents.Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                    background = if (isCurrent) GotravelAccents.BlueSoft else MaterialTheme.colorScheme.surfaceVariant,
                    size = 42.dp,
                    iconSize = 21.dp,
                    shape = RoundedCornerShape(13.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = deviceName,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isCurrent) {
                            GotravelTag(
                                text = "Текущая",
                                containerColor = GotravelAccents.BlueSoft,
                                contentColor = GotravelAccents.Blue,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                    Text(
                        text = listOfNotNull(
                            session.platform,
                            session.lastIp ?: session.ip
                        ).joinToString(" · ").ifBlank { "—" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (!isCurrent) {
                    TextButton(onClick = onRevoke, enabled = !isRevoking) {
                        Text(
                            text = if (isRevoking) "…" else "Завершить",
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Активность: ${(session.lastSeenAt ?: session.loginAt).asDateTime()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 6.dp)
                )
                TextButton(
                    onClick = onShowIps,
                    enabled = !isIpsLoading && session.id != null,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isIpsLoading) "Загружаем…" else "IP-адреса",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                }
            }

            ips?.let { list ->
                HorizontalDivider(
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                if (list.isEmpty()) {
                    Text(
                        text = "История IP для сессии пуста",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        list.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = item.ip ?: "—",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = " · запросов: ${item.requestCount ?: 0}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = buildString {
                                    item.firstSeenAt?.let { append("с ${it.asDateTime()}") }
                                    item.lastSeenAt?.let { append(" · до ${it.asDateTime()}") }
                                }.trimStart(' ', '·'),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
    onOpen: () -> Unit,
    onTrust: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit
) {
    val trusted = device.trusted == true
    val blocked = device.blocked == true

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.PhoneAndroid,
                    tint = if (blocked) {
                        MaterialTheme.colorScheme.error
                    } else if (trusted) {
                        GotravelAccents.Green
                    } else {
                        GotravelAccents.Violet
                    },
                    background = if (blocked) {
                        MaterialTheme.colorScheme.errorContainer
                    } else if (trusted) {
                        GotravelAccents.GreenSoft
                    } else {
                        GotravelAccents.VioletSoft
                    },
                    size = 42.dp,
                    iconSize = 21.dp,
                    shape = RoundedCornerShape(13.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        text = (device.name ?: device.platform ?: "Устройство") +
                            if (device.current == true) " · текущее" else "",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(device.platform, device.lastIp)
                            .distinct()
                            .joinToString(" · ")
                            .ifBlank { "—" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GotravelTag(
                    text = if (trusted) "Доверенное" else "Не доверенное",
                    containerColor = if (trusted) GotravelAccents.GreenSoft else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (trusted) GotravelAccents.Green else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (blocked) {
                    GotravelTag(
                        text = "Заблокировано",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error
                    )
                }
            }

            Text(
                text = "Последний вход: ${device.lastSeenAt.asDateTime()}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )

            HorizontalDivider(
                modifier = Modifier.padding(top = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DeviceAction(
                    text = when {
                        isBusy -> "…"
                        trusted -> "Снять доверие"
                        else -> "Доверять"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    enabled = !isBusy && device.id != null,
                    onClick = onTrust
                )
                DeviceAction(
                    text = if (blocked) "Разблокировать" else "Заблокировать",
                    color = if (blocked) GotravelAccents.Green else GotravelAccents.Amber,
                    enabled = !isBusy && device.id != null,
                    onClick = onBlock
                )
                DeviceAction(
                    text = "Удалить",
                    color = MaterialTheme.colorScheme.error,
                    enabled = !isBusy && device.id != null,
                    onClick = onDelete
                )
            }
        }
    }
}

@Composable
private fun DeviceAction(
    text: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            color = if (enabled) color else color.copy(alpha = 0.45f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PushDevicesSection(
    devices: List<DeviceTokenDto>,
    isBusy: Boolean,
    manualToken: String,
    onManualTokenChange: (String) -> Unit,
    onRegisterManual: () -> Unit,
    onRegister: () -> Unit,
    onUnregister: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Notifications,
                    tint = GotravelAccents.Pink,
                    background = GotravelAccents.PinkSoft,
                    size = 42.dp,
                    iconSize = 21.dp,
                    shape = RoundedCornerShape(13.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        text = "Push-уведомления",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Подключено устройств: ${devices.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "Токен этого устройства привязывается к аккаунту, чтобы присылать " +
                    "уведомления о статусе заказов и безопасности.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp)
            )
            GotravelTonalButton(
                text = if (isBusy) "Регистрируем…" else "Зарегистрировать это устройство",
                onClick = onRegister,
                enabled = !isBusy,
                loading = isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )
            Text(
                text = "Если FCM недоступен, вставьте push-токен вручную:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )
            GotravelTextField(
                value = manualToken,
                onValueChange = onManualTokenChange,
                label = "Push-токен",
                placeholder = "fcm-token…",
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(
                onClick = onRegisterManual,
                enabled = !isBusy && manualToken.isNotBlank(),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = "Привязать токен к аккаунту",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!isBusy && manualToken.isNotBlank()) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    }
                )
            }
            devices.forEach { device ->
                val token = device.token
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = device.platform ?: "android",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = token?.let { t ->
                                if (t.length > 28) "${t.take(28)}…" else t
                            } ?: "—",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (token != null) {
                        DeviceAction(
                            text = "Удалить",
                            color = MaterialTheme.colorScheme.error,
                            enabled = !isBusy,
                            onClick = { onUnregister(token) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginEventCard(event: AuthEventDto) {
    val failed = event.success == false
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            IconTile(
                icon = if (failed) Icons.Outlined.Lock else Icons.Outlined.Key,
                tint = if (failed) MaterialTheme.colorScheme.error else GotravelAccents.Blue,
                background = if (failed) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    GotravelAccents.BlueSoft
                },
                size = 36.dp,
                iconSize = 18.dp,
                shape = RoundedCornerShape(11.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = eventTitle(event.event),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = event.createdAt.asDateTime(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = listOfNotNull(
                        event.ip,
                        event.platform,
                        event.deviceName
                    ).joinToString(" · ").ifBlank { "—" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (!event.reason.isNullOrBlank()) {
                    Text(
                        text = "Причина: ${event.reason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (failed) {
                    GotravelTag(
                        text = "Ошибка входа",
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

private fun eventTitle(event: String?): String = when (event?.lowercase()) {
    "login" -> "Вход в аккаунт"
    "logout" -> "Выход из аккаунта"
    "register", "signup" -> "Регистрация"
    "password_change", "password_changed" -> "Смена пароля"
    "mfa_enabled" -> "MFA включена"
    "mfa_disabled" -> "MFA отключена"
    "login_failed" -> "Неудачный вход"
    "refresh" -> "Обновление сессии"
    null, "" -> "Событие безопасности"
    else -> event.replaceFirstChar { it.uppercase() }
}
