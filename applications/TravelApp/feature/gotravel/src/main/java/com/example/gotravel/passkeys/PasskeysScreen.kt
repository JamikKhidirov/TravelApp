package com.example.gotravel.passkeys

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.ExtraCard
import com.example.gotravel.common.ExtraCodeBlock
import com.example.gotravel.common.ExtraErrorBox
import com.example.gotravel.common.ExtraPill
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelOutlineButton
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTextField
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.GotravelTonalButton
import com.example.gotravel.common.IconTile
import com.example.gotravel.common.LoginRequiredState
import com.example.gotravel.common.asDateTime
import com.example.gotravel.common.shortId
import com.example.network.gotravel.dto.PasskeyDto
import com.example.network.gotravel.dto.PasskeyLoginBeginDto
import com.example.network.gotravel.dto.PasskeyRegistrationBeginDto
import com.google.gson.GsonBuilder

private val passkeyGson = GsonBuilder().setPrettyPrinting().create()

@Composable
fun PasskeysScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    viewModel: PasskeysViewModel = hiltViewModel()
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
                title = "Ключи доступа",
                subtitle = "Passkeys · WebAuthn",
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
            when {
                !uiState.isAuthorized -> LoginRequiredState(onLoginClick = onLoginClick)

                uiState.isLoading && uiState.passkeys.isEmpty() -> GotravelListSkeleton(rows = 4)

                uiState.error != null && uiState.passkeys.isEmpty() -> ErrorState(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::refresh
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "intro") {
                        ExtraCard(
                            title = "Вход без пароля",
                            subtitle = "Ключи доступа хранятся на устройстве и защищены биометрией или PIN. " +
                                "Сервер поддерживает WebAuthn: список, удаление, регистрация и вход по begin/finish.",
                            icon = Icons.Outlined.Fingerprint,
                            tint = GotravelAccents.Teal,
                            soft = GotravelAccents.TealSoft
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ExtraPill(
                                    text = "Ключей: ${uiState.passkeys.size}",
                                    container = GotravelAccents.TealSoft,
                                    content = GotravelAccents.Teal
                                )
                                ExtraPill(
                                    text = "rp.id: localhost",
                                    container = MaterialTheme.colorScheme.surfaceVariant,
                                    content = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item(key = "list_title") {
                        Text(
                            text = "Мои ключи",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                        )
                    }

                    if (uiState.passkeys.isEmpty() && !uiState.isLoading) {
                        item(key = "empty") {
                            EmptyHint("Ключей пока нет. Начните регистрацию ниже — сервер выдаст challenge.")
                        }
                    } else {
                        items(
                            items = uiState.passkeys,
                            key = { it.id ?: it.credentialId ?: it.hashCode().toString() }
                        ) { passkey ->
                            PasskeyCard(
                                passkey = passkey,
                                isDeleting = uiState.busyAction == "delete:${passkey.id}",
                                onDelete = { passkey.id?.let(viewModel::deletePasskey) }
                            )
                        }
                    }

                    item(key = "register") {
                        RegisterPasskeyCard(
                            uiState = uiState,
                            onBegin = viewModel::registerBegin,
                            onCredentialIdChange = viewModel::onRegisterCredentialIdChange,
                            onClientDataJsonChange = viewModel::onRegisterClientDataJsonChange,
                            onAttestationObjectChange = viewModel::onRegisterAttestationObjectChange,
                            onTransportsChange = viewModel::onRegisterTransportsChange,
                            onFinish = viewModel::registerFinish
                        )
                    }

                    item(key = "login") {
                        LoginPasskeyCard(
                            uiState = uiState,
                            onEmailChange = viewModel::onLoginEmailChange,
                            onCredentialIdChange = viewModel::onLoginCredentialIdChange,
                            onClientDataJsonChange = viewModel::onLoginClientDataJsonChange,
                            onBegin = viewModel::loginBegin,
                            onFinish = viewModel::loginFinish
                        )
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
private fun PasskeyCard(
    passkey: PasskeyDto,
    isDeleting: Boolean,
    onDelete: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.Fingerprint,
                    tint = GotravelAccents.Teal,
                    background = GotravelAccents.TealSoft,
                    size = 42.dp,
                    iconSize = 21.dp
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "Ключ ${passkey.id.shortId()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "credential: ${passkey.credentialId.shortId()} · ${passkey.transports ?: "internal"}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PasskeyFact("Создан", passkey.createdAt.asDateTime(), Modifier.weight(1f))
                PasskeyFact("Использован", passkey.lastUsedAt.asDateTime(), Modifier.weight(1f))
                PasskeyFact("Счётчик", passkey.signCount?.toString() ?: "0", Modifier.weight(0.7f))
            }
            GotravelOutlineButton(
                text = if (isDeleting) "Удаляем…" else "Удалить ключ",
                onClick = onDelete,
                enabled = !isDeleting,
                loading = isDeleting,
                contentColor = MaterialTheme.colorScheme.error,
                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }
}

@Composable
private fun PasskeyFact(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun RegisterPasskeyCard(
    uiState: PasskeysUiState,
    onBegin: () -> Unit,
    onCredentialIdChange: (String) -> Unit,
    onClientDataJsonChange: (String) -> Unit,
    onAttestationObjectChange: (String) -> Unit,
    onTransportsChange: (String) -> Unit,
    onFinish: () -> Unit
) {
    val begin: PasskeyRegistrationBeginDto? = uiState.registerBegin
    ExtraCard(
        title = "Регистрация ключа",
        subtitle = "POST /auth/passkeys/register/begin → ответ аутентификатора → /register/finish",
        icon = Icons.Outlined.Add,
        tint = GotravelAccents.Blue,
        soft = GotravelAccents.BlueSoft
    ) {
        GotravelTonalButton(
            text = "Начать регистрацию (begin)",
            onClick = onBegin,
            loading = uiState.busyAction == "register-begin",
            enabled = !uiState.isBusy,
            modifier = Modifier.fillMaxWidth()
        )
        if (begin != null) {
            ExtraCodeBlock(
                text = passkeyGson.toJson(begin),
                maxLines = 14,
                modifier = Modifier.padding(top = 10.dp)
            )
            Text(
                text = "Платформенный аутентификатор на эмуляторе недоступен. " +
                    "Ответ begin можно передать в finish вручную — сервер проверит подпись и вернёт ошибку, если она неверна.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
            GotravelTextField(
                value = uiState.registerCredentialId,
                onValueChange = onCredentialIdChange,
                label = "credential_id",
                placeholder = "base64url идентификатор ключа",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
            GotravelTextField(
                value = uiState.registerClientDataJson,
                onValueChange = onClientDataJsonChange,
                label = "client_data_json (base64url)",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelTextField(
                value = uiState.registerAttestationObject,
                onValueChange = onAttestationObjectChange,
                label = "attestation_object (base64url)",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            GotravelTextField(
                value = uiState.registerTransports,
                onValueChange = onTransportsChange,
                label = "transports",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
        uiState.registerError?.let {
            ExtraErrorBox(message = it, modifier = Modifier.padding(top = 10.dp))
        }
        if (begin != null) {
            GotravelPrimaryButton(
                text = "Завершить регистрацию (finish)",
                onClick = onFinish,
                loading = uiState.busyAction == "register-finish",
                enabled = !uiState.isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }
}

@Composable
private fun LoginPasskeyCard(
    uiState: PasskeysUiState,
    onEmailChange: (String) -> Unit,
    onCredentialIdChange: (String) -> Unit,
    onClientDataJsonChange: (String) -> Unit,
    onBegin: () -> Unit,
    onFinish: () -> Unit
) {
    val begin: PasskeyLoginBeginDto? = uiState.loginBegin
    ExtraCard(
        title = "Вход по ключу",
        subtitle = "POST /auth/passkeys/login/begin → /login/finish (без пароля)",
        icon = Icons.Outlined.Login,
        tint = GotravelAccents.Violet,
        soft = GotravelAccents.VioletSoft
    ) {
        GotravelTextField(
            value = uiState.loginEmail,
            onValueChange = onEmailChange,
            label = "Email аккаунта",
            placeholder = "name@example.com",
            modifier = Modifier.fillMaxWidth()
        )
        GotravelTonalButton(
            text = "Начать вход (begin)",
            onClick = onBegin,
            loading = uiState.busyAction == "login-begin",
            enabled = !uiState.isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
        )
        if (begin != null) {
            ExtraCodeBlock(
                text = passkeyGson.toJson(begin),
                maxLines = 14,
                modifier = Modifier.padding(top = 10.dp)
            )
            GotravelTextField(
                value = uiState.loginCredentialId,
                onValueChange = onCredentialIdChange,
                label = "credential_id",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
            GotravelTextField(
                value = uiState.loginClientDataJson,
                onValueChange = onClientDataJsonChange,
                label = "client_data_json (base64url)",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
        uiState.loginError?.let {
            ExtraErrorBox(message = it, modifier = Modifier.padding(top = 10.dp))
        }
        if (begin != null) {
            GotravelPrimaryButton(
                text = "Завершить вход (finish)",
                onClick = onFinish,
                loading = uiState.busyAction == "login-finish",
                enabled = !uiState.isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        }
    }
}
