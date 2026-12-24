package com.example.khlink.feature.profile

import android.widget.Toast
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khlink.core.designsystem.components.GradientButton
import com.example.khlink.core.designsystem.components.GradientHeader
import com.example.khlink.core.designsystem.components.KhAvatar
import com.example.khlink.core.designsystem.components.KhErrorBanner
import com.example.khlink.core.designsystem.components.KhIconBubble
import com.example.khlink.core.designsystem.components.KhProgressBar
import com.example.khlink.core.designsystem.components.KhSegmentedControl
import com.example.khlink.core.designsystem.components.KhSectionHeader
import com.example.khlink.core.designsystem.theme.AppTheme
import com.example.khlink.core.designsystem.theme.KhLinkGradients
import com.example.khlink.core.common.CallNotificationIssue
import com.example.khlink.core.common.CallNotificationPermissions

@Composable
fun ProfileScreen(
    versionName: String,
    serverUrl: String,
    onLoggedOut: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var callIssue by remember { mutableStateOf<CallNotificationIssue?>(null) }

    // Перепроверяем системные разрешения на звонки при каждом возврате из настроек.
    DisposableEffect(lifecycleOwner, context) {
        fun refresh() {
            callIssue = CallNotificationPermissions.firstIssue(context)
        }
        refresh()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.loggedOut) {
        if (state.loggedOut) onLoggedOut()
    }
    LaunchedEffect(state.notice) {
        state.notice?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.consumeNotice()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 128.dp)
    ) {
        item(key = "header") {
            ProfileHeader(
                name = state.displayName,
                username = state.displayUsername,
                email = state.email,
                avatarUrl = state.displayAvatar,
                presenceText = state.presenceText,
                onlineVisible = state.settings.onlineVisible,
                onEdit = viewModel::openEdit,
                onRefresh = viewModel::refresh
            )
        }

        if (state.error != null) {
            item(key = "error") {
                KhErrorBanner(
                    message = state.error.orEmpty(),
                    onRetry = viewModel::refresh
                )
            }
        }

        item(key = "account-header") {
            KhSectionHeader(title = "Аккаунт")
        }

        item(key = "account-card") {
            SettingsCard {
                SettingRow(
                    icon = Icons.Default.Edit,
                    title = "Редактировать профиль",
                    subtitle = "Имя, username и ссылка на аватар",
                    onClick = viewModel::openEdit
                )
                SettingsDivider()
                SettingSwitchRow(
                    icon = Icons.Default.Notifications,
                    title = "Уведомления",
                    subtitle = "Новые сообщения и звонки",
                    checked = state.settings.notificationsEnabled,
                    onCheckedChange = { viewModel.toggleNotifications() }
                )
                SettingsDivider()
                SettingRow(
                    icon = Icons.Default.Call,
                    title = "Входящие звонки на весь экран",
                    subtitle = callIssue?.let(CallNotificationPermissions::description)
                        ?: "Звонок открывается поверх блокировки экрана",
                    trailingText = if (callIssue == null) "Включено" else "Разрешить",
                    onClick = {
                        val issue = callIssue
                        if (issue == null) {
                            Toast.makeText(
                                context,
                                "Полноэкранные звонки уже включены",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else if (!CallNotificationPermissions.openSettings(context, issue)) {
                            Toast.makeText(
                                context,
                                "Не удалось открыть настройки",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
                SettingsDivider()
                SettingSwitchRow(
                    icon = Icons.Default.Visibility,
                    title = "Показывать онлайн",
                    subtitle = "Другие видят, когда вы в сети",
                    checked = state.settings.onlineVisible,
                    onCheckedChange = { viewModel.toggleOnlineVisibility() }
                )
            }
        }

        item(key = "theme-header") {
            KhSectionHeader(title = "Оформление")
        }

        item(key = "theme-card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SettingIcon(Icons.Default.DarkMode)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Тема приложения",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Выберите светлое или тёмное оформление",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    KhSegmentedControl(
                        options = listOf(
                            AppTheme.SYSTEM to "Системная",
                            AppTheme.LIGHT to "Светлая",
                            AppTheme.DARK to "Тёмная"
                        ),
                        selected = themeMode,
                        onSelect = viewModel::setTheme
                    )
                }
            }
        }

        item(key = "about-header") {
            KhSectionHeader(title = "О приложении")
        }

        item(key = "about-card") {
            SettingsCard {
                SettingRow(
                    icon = Icons.Default.Info,
                    title = "khLink",
                    subtitle = "Версия $versionName",
                    trailingText = "Мессенджер"
                )
                SettingsDivider()
                SettingRow(
                    icon = Icons.Default.Cloud,
                    title = "Сервер",
                    subtitle = serverUrl.removeSuffix("/"),
                    trailingText = "API"
                )
            }
        }

        item(key = "logout") {
            Spacer(Modifier.height(20.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable(
                        enabled = !state.isLoggingOut,
                        onClick = viewModel::logout
                    ),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (state.isLoggingOut) {
                        KhProgressBar(
                            size = 20.dp,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = if (state.isLoggingOut) "Выходим…" else "Выйти из аккаунта",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item(key = "footer") {
            Spacer(Modifier.height(18.dp))
            Text(
                text = "khLink · общение без границ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }
    }

    if (state.editVisible) {
        EditProfileDialog(
            displayName = state.editDisplayName,
            username = state.editUsername,
            avatarInput = state.editAvatarUrl,
            avatarUrl = state.displayAvatar,
            name = state.displayName,
            isSaving = state.isSaving,
            error = state.error,
            onDisplayNameChange = viewModel::onEditDisplayName,
            onUsernameChange = viewModel::onEditUsername,
            onAvatarInputChange = viewModel::onEditAvatarUrl,
            onSave = viewModel::saveProfile,
            onDismiss = viewModel::closeEdit
        )
    }
}

@Composable
private fun ProfileHeader(
    name: String,
    username: String,
    email: String,
    avatarUrl: String?,
    presenceText: String,
    onlineVisible: Boolean,
    onEdit: () -> Unit,
    onRefresh: () -> Unit
) {
    GradientHeader(
        modifier = Modifier.fillMaxWidth(),
        gradient = KhLinkGradients.aurora,
        shape = RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ваш профиль",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Настройки",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                KhIconBubble(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Обновить",
                    onClick = onRefresh,
                    size = 42.dp
                )
            }

            Spacer(Modifier.height(12.dp))

            Box(contentAlignment = Alignment.BottomEnd) {
                KhAvatar(
                    name = name,
                    url = avatarUrl,
                    size = 96.dp,
                    gradient = KhLinkGradients.sunset,
                    borderColor = Color.White.copy(alpha = 0.55f)
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(onClick = onEdit),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Редактировать",
                        tint = KhLinkGradients.primary.first(),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = name,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (username.isNotBlank()) {
                Text(
                    text = "@$username",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (email.isNotBlank()) {
                Text(
                    text = email,
                    color = Color.White.copy(alpha = 0.66f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = presenceText,
                color = Color.White.copy(alpha = 0.86f),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfilePill(text = if (onlineVisible) "Онлайн виден" else "Онлайн скрыт")
                ProfilePill(text = "Аккаунт khLink")
            }
        }
    }
}

@Composable
private fun ProfilePill(text: String) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.15f)
    ) {
        Text(
            text = text,
            color = Color.White.copy(alpha = 0.86f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIcon(icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (onClick != null) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIcon(icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingIcon(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.secondaryContainer
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    )
}

@Composable
private fun EditProfileDialog(
    displayName: String,
    username: String,
    avatarInput: String,
    avatarUrl: String?,
    name: String,
    isSaving: Boolean,
    error: String?,
    onDisplayNameChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onAvatarInputChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = { if (!isSaving) onDismiss() }) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KhAvatar(
                        name = name,
                        url = avatarUrl,
                        size = 58.dp,
                        gradient = KhLinkGradients.sunset
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Редактировать профиль",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Изменения сохранятся на сервере",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                OutlinedTextField(
                    value = displayName,
                    onValueChange = onDisplayNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Имя") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = editFieldColors()
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = username,
                    onValueChange = onUsernameChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Username") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = editFieldColors()
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = avatarInput,
                    onValueChange = onAvatarInputChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Ссылка на аватар") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    colors = editFieldColors()
                )

                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = error,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clickable(enabled = !isSaving, onClick = onDismiss),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "Отмена",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        GradientButton(
                            text = "Сохранить",
                            onClick = onSave,
                            loading = isSaving,
                            modifier = Modifier.height(50.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun editFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
    unfocusedBorderColor = Color.Transparent,
    cursorColor = MaterialTheme.colorScheme.primary
)
