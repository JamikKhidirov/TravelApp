package com.example.gotravel.developer

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Token
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.ExtraCard
import com.example.gotravel.common.ExtraCodeBlock
import com.example.gotravel.common.ExtraErrorBox
import com.example.gotravel.common.ExtraPill
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelFilterChip
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelOutlineButton
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTextField
import com.example.gotravel.common.GotravelTonalButton
import com.example.gotravel.common.GotravelTopBar

/**
 * OAuth2 / OIDC-песочница: все эндпоинты Swagger в одном экране.
 * Показывает сырые ответы сервера (token, userinfo, discovery, jwks)
 * и позволяет пройти полный PKCE-цикл.
 */
@Composable
fun DeveloperScreen(
    onBack: () -> Unit,
    onOpenAuth: () -> Unit,
    viewModel: DeveloperViewModel = hiltViewModel()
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
                title = "OAuth2 / OIDC",
                subtitle = "Песочница эндпоинтов · /api/v1/oauth",
                collapsed = collapsed,
                onBack = onBack,
                actions = {
                    IconButton(onClick = viewModel::loadDiscovery) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Обновить discovery",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "status") {
                ExtraCard(
                    title = "Песочница OAuth2",
                    subtitle = if (uiState.isAuthorized) {
                        "Вы вошли: authorize и revoke работают с вашим Bearer-токеном"
                    } else {
                        "authorize и revoke требуют входа. token / userinfo / discovery / jwks — публичные."
                    },
                    icon = Icons.Outlined.Code,
                    tint = GotravelAccents.Amber,
                    soft = GotravelAccents.AmberSoft
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExtraPill(
                            text = if (uiState.isAuthorized) "Bearer активен" else "Гость",
                            container = if (uiState.isAuthorized) {
                                GotravelAccents.GreenSoft
                            } else {
                                GotravelAccents.AmberSoft
                            },
                            content = if (uiState.isAuthorized) {
                                GotravelAccents.Green
                            } else {
                                GotravelAccents.Amber
                            }
                        )
                        if (!uiState.isAuthorized) {
                            GotravelTonalButton(
                                text = "Войти",
                                onClick = onOpenAuth,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            item(key = "pkce") {
                ExtraCard(
                    title = "1. PKCE и параметры клиента",
                    subtitle = "code_verifier → S256 → code_challenge",
                    icon = Icons.Outlined.Key,
                    tint = GotravelAccents.Violet,
                    soft = GotravelAccents.VioletSoft
                ) {
                    GotravelTextField(
                        value = uiState.clientId,
                        onValueChange = viewModel::onClientIdChange,
                        label = "client_id",
                        modifier = Modifier.fillMaxWidth()
                    )
                    GotravelTextField(
                        value = uiState.redirectUri,
                        onValueChange = viewModel::onRedirectUriChange,
                        label = "redirect_uri",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    GotravelTextField(
                        value = uiState.scope,
                        onValueChange = viewModel::onScopeChange,
                        label = "scope",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    GotravelTextField(
                        value = uiState.codeVerifier,
                        onValueChange = viewModel::onCodeVerifierChange,
                        label = "code_verifier",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    Text(
                        text = "code_challenge (S256)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp, start = 4.dp)
                    )
                    ExtraCodeBlock(
                        text = uiState.codeChallenge.ifBlank { "—" },
                        maxLines = 3,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    GotravelOutlineButton(
                        text = "Сгенерировать новую пару PKCE",
                        onClick = viewModel::regeneratePkce,
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                }
            }

            item(key = "authorize") {
                ExtraCard(
                    title = "2. Authorize",
                    subtitle = "POST /api/v1/oauth/authorize → code + state",
                    icon = Icons.Outlined.LockOpen,
                    tint = GotravelAccents.Blue,
                    soft = GotravelAccents.BlueSoft
                ) {
                    GotravelTextField(
                        value = uiState.state,
                        onValueChange = viewModel::onStateChange,
                        label = "state",
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!uiState.isAuthorized) {
                        GotravelTextField(
                            value = uiState.email,
                            onValueChange = viewModel::onEmailChange,
                            label = "email (если не вошли)",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        )
                        GotravelTextField(
                            value = uiState.password,
                            onValueChange = viewModel::onPasswordChange,
                            label = "password (если не вошли)",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        )
                    }
                    GotravelPrimaryButton(
                        text = "Получить код (authorize)",
                        onClick = viewModel::authorize,
                        loading = uiState.busyAction == "authorize",
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                }
            }

            item(key = "token") {
                ExtraCard(
                    title = "3. Token",
                    subtitle = "POST /api/v1/oauth/token · ответ без конверта",
                    icon = Icons.Outlined.Token,
                    tint = GotravelAccents.Green,
                    soft = GotravelAccents.GreenSoft
                ) {
                    GotravelTextField(
                        value = uiState.authCode,
                        onValueChange = viewModel::onAuthCodeChange,
                        label = "authorization code",
                        modifier = Modifier.fillMaxWidth()
                    )
                    GotravelPrimaryButton(
                        text = "Обменять code на токен (PKCE)",
                        onClick = viewModel::exchangeCode,
                        loading = uiState.busyAction == "token",
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                    GotravelOutlineButton(
                        text = "Обновить по refresh_token",
                        onClick = viewModel::refreshOauthToken,
                        loading = uiState.busyAction == "refresh",
                        enabled = !uiState.isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    if (uiState.accessToken.isNotBlank()) {
                        ExtraPill(
                            text = "access_token получен · ${uiState.accessToken.take(18)}…",
                            container = GotravelAccents.GreenSoft,
                            content = GotravelAccents.Green,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }

            item(key = "userinfo") {
                ExtraCard(
                    title = "4. Userinfo и отзыв токена",
                    subtitle = "GET/POST /oauth/userinfo · POST /oauth/revoke",
                    icon = Icons.Outlined.Person,
                    tint = GotravelAccents.Teal,
                    soft = GotravelAccents.TealSoft
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GotravelTonalButton(
                            text = "Userinfo GET",
                            onClick = { viewModel.userinfo(post = false) },
                            loading = uiState.busyAction == "userinfo-get",
                            enabled = !uiState.isBusy,
                            modifier = Modifier.weight(1f)
                        )
                        GotravelTonalButton(
                            text = "Userinfo POST",
                            onClick = { viewModel.userinfo(post = true) },
                            loading = uiState.busyAction == "userinfo-post",
                            enabled = !uiState.isBusy,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    GotravelTextField(
                        value = uiState.revokeToken,
                        onValueChange = viewModel::onRevokeTokenChange,
                        label = "token для отзыва",
                        placeholder = "подставится после получения токена",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("access_token", "refresh_token", "id_token").forEach { hint ->
                            GotravelFilterChip(
                                text = hint,
                                selected = uiState.revokeHint == hint,
                                onClick = { viewModel.onRevokeHintChange(hint) }
                            )
                        }
                    }
                    GotravelOutlineButton(
                        text = "Отозвать токен (revoke)",
                        onClick = viewModel::revoke,
                        loading = uiState.busyAction == "revoke",
                        enabled = !uiState.isBusy,
                        contentColor = MaterialTheme.colorScheme.error,
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                }
            }

            item(key = "meta") {
                ExtraCard(
                    title = "5. Метаданные OIDC",
                    subtitle = "Публичные документы провайдера",
                    icon = Icons.Outlined.Code,
                    tint = GotravelAccents.Pink,
                    soft = GotravelAccents.PinkSoft
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GotravelTonalButton(
                            text = "Discovery",
                            onClick = viewModel::loadDiscovery,
                            loading = uiState.busyAction == "OIDC discovery",
                            enabled = !uiState.isBusy,
                            modifier = Modifier.weight(1f)
                        )
                        GotravelTonalButton(
                            text = "JWKS",
                            onClick = viewModel::loadJwks,
                            loading = uiState.busyAction == "JWKS",
                            enabled = !uiState.isBusy,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item(key = "output") {
                val title = uiState.outputTitle
                val output = uiState.output
                if (title != null || output != null || uiState.error != null || uiState.successNote != null) {
                    ExtraCard(
                        title = "Ответ сервера",
                        subtitle = title ?: "Последний запрос",
                        icon = Icons.Outlined.Token,
                        tint = GotravelAccents.Blue,
                        soft = GotravelAccents.BlueSoft
                    ) {
                        uiState.successNote?.let { note ->
                            ExtraPill(
                                text = note,
                                container = GotravelAccents.GreenSoft,
                                content = GotravelAccents.Green
                            )
                        }
                        uiState.error?.let {
                            ExtraErrorBox(
                                message = it,
                                modifier = Modifier.padding(top = if (uiState.successNote != null) 8.dp else 0.dp)
                            )
                        }
                        if (!output.isNullOrBlank()) {
                            ExtraCodeBlock(
                                text = output,
                                maxLines = 60,
                                modifier = Modifier.padding(top = 10.dp)
                            )
                        }
                    }
                } else {
                    Column {
                        Text(
                            text = "Здесь появится сырой JSON-ответ сервера.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Default,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
