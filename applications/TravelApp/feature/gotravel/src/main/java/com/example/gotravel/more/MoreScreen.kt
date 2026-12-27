package com.example.gotravel.more

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.ExtraActionRow
import com.example.gotravel.common.ExtraPill
import com.example.gotravel.common.ExtraStatusDot
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.revealOnAppear

/**
 * Хаб «Ещё»: доступ к разделам, которых нет в нижнем баре —
 * события каталога, passkeys, OAuth-песочница, диагностика, realtime,
 * админ-панель, заказы и безопасность.
 */
@Composable
fun MoreScreen(
    onBack: () -> Unit,
    onOpenEvents: () -> Unit,
    onOpenPasskeys: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenRealtime: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenSecurity: () -> Unit,
    onLoginClick: () -> Unit,
    viewModel: MoreViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.syncAuth() }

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
                title = "Ещё",
                subtitle = "Все возможности GoTravel",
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (uiState.isLoading && uiState.role == null && uiState.serverOk == null) {
                GotravelListSkeleton(rows = 6)
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "status") {
                        AccountStatusCard(
                            uiState = uiState,
                            onLoginClick = onLoginClick,
                            onOpenSecurity = onOpenSecurity,
                            modifier = Modifier.revealOnAppear(index = 0)
                        )
                    }

                    item(key = "title_catalog") {
                        Text(
                            text = "Каталог и возможности",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                        )
                    }

                    item(key = "events") {
                        ExtraActionRow(
                            title = "События каталога",
                            subtitle = "Лента изменений /api/v1/events",
                            icon = Icons.Outlined.Bolt,
                            tint = GotravelAccents.Violet,
                            soft = GotravelAccents.VioletSoft,
                            onClick = onOpenEvents,
                            revealIndex = 1
                        )
                    }
                    item(key = "orders") {
                        ExtraActionRow(
                            title = "Мои заказы",
                            subtitle = if (uiState.isAuthorized) {
                                "Статусы, оплата и детали заказа"
                            } else {
                                "Нужен вход в аккаунт"
                            },
                            icon = Icons.Outlined.ReceiptLong,
                            tint = GotravelAccents.Blue,
                            soft = GotravelAccents.BlueSoft,
                            onClick = onOpenOrders,
                            revealIndex = 2
                        )
                    }
                    item(key = "security") {
                        ExtraActionRow(
                            title = "Профиль и безопасность",
                            subtitle = "Сессии, устройства, MFA, пароль",
                            icon = Icons.Outlined.Shield,
                            tint = GotravelAccents.Green,
                            soft = GotravelAccents.GreenSoft,
                            onClick = {
                                if (uiState.isAuthorized) onOpenSecurity() else onLoginClick()
                            },
                            revealIndex = 3
                        )
                    }

                    item(key = "title_account") {
                        Text(
                            text = "Аккаунт и разработка",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                        )
                    }

                    item(key = "passkeys") {
                        ExtraActionRow(
                            title = "Ключи доступа (Passkeys)",
                            subtitle = "WebAuthn: список, удаление, вход",
                            icon = Icons.Outlined.Fingerprint,
                            tint = GotravelAccents.Teal,
                            soft = GotravelAccents.TealSoft,
                            onClick = onOpenPasskeys,
                            revealIndex = 4
                        )
                    }
                    item(key = "developer") {
                        ExtraActionRow(
                            title = "OAuth2 / OIDC-песочница",
                            subtitle = "authorize, PKCE-токен, userinfo, discovery",
                            icon = Icons.Outlined.Code,
                            tint = GotravelAccents.Amber,
                            soft = GotravelAccents.AmberSoft,
                            onClick = onOpenDeveloper,
                            revealIndex = 5
                        )
                    }
                    item(key = "realtime") {
                        ExtraActionRow(
                            title = "Realtime-хаб (/ws)",
                            subtitle = "Комнаты, геолокация, сообщения",
                            icon = Icons.Outlined.Sensors,
                            tint = GotravelAccents.Pink,
                            soft = GotravelAccents.PinkSoft,
                            onClick = onOpenRealtime,
                            revealIndex = 6
                        )
                    }
                    item(key = "diagnostics") {
                        ExtraActionRow(
                            title = "Диагностика сервера",
                            subtitle = "Health, источники данных, синхронизация",
                            icon = Icons.Outlined.MonitorHeart,
                            tint = GotravelAccents.Green,
                            soft = GotravelAccents.GreenSoft,
                            onClick = onOpenDiagnostics,
                            revealIndex = 7
                        )
                    }
                    item(key = "admin") {
                        ExtraActionRow(
                            title = "Админ-панель",
                            subtitle = if (uiState.isAdmin) {
                                "Статистика, пользователи, заказы, push"
                            } else {
                                "Доступна только роли admin · войдите как администратор"
                            },
                            icon = Icons.Outlined.AdminPanelSettings,
                            tint = GotravelAccents.Blue,
                            soft = GotravelAccents.BlueSoft,
                            onClick = onOpenAdmin,
                            revealIndex = 8
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountStatusCard(
    uiState: MoreUiState,
    onLoginClick: () -> Unit,
    onOpenSecurity: () -> Unit,
    modifier: Modifier = Modifier
) {
    val serverOk = uiState.serverOk == true
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            !uiState.isAuthorized -> "Гость"
                            uiState.userName != null -> uiState.userName
                            uiState.email != null -> uiState.email
                            else -> "Аккаунт GoTravel"
                        } ?: "Аккаунт GoTravel",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (uiState.isAuthorized) {
                        Text(
                            text = uiState.email ?: "—",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                uiState.role?.let { role ->
                    ExtraPill(
                        text = role,
                        container = if (uiState.isAdmin) {
                            GotravelAccents.BlueSoft
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        content = if (uiState.isAdmin) {
                            GotravelAccents.Blue
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExtraStatusDot(
                    color = when (uiState.serverOk) {
                        true -> GotravelAccents.Green
                        false -> MaterialTheme.colorScheme.error
                        null -> MaterialTheme.colorScheme.outline
                    }
                )
                Text(
                    text = when {
                        uiState.serverOk == true -> "Сервер доступен · ${uiState.serverStatus ?: "ok"}"
                        uiState.serverOk == false -> "Сервер недоступен"
                        else -> "Проверяем сервер…"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                if (uiState.isAuthorized) {
                    ExtraPill(
                        text = "Профиль",
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onOpenSecurity)
                    )
                } else {
                    ExtraPill(
                        text = "Войти",
                        container = MaterialTheme.colorScheme.primaryContainer,
                        content = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable(onClick = onLoginClick)
                    )
                }
            }

            if (uiState.serverOk == false && !uiState.serverError.isNullOrBlank()) {
                Text(
                    text = uiState.serverError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (uiState.isAuthorized && !uiState.email.isNullOrBlank()) {
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = "Защищённые ручки работают с вашим токеном",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
