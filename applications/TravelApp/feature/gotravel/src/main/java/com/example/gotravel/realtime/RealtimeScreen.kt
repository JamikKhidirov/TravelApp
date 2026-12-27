package com.example.gotravel.realtime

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
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Sensors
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.ExtraCard
import com.example.gotravel.common.ExtraCodeBlock
import com.example.gotravel.common.ExtraErrorBox
import com.example.gotravel.common.ExtraPill
import com.example.gotravel.common.ExtraStatusDot
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelOutlineButton
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTextField
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.GotravelTonalButton

/**
 * Realtime-хаб (/ws): подключение к комнате, отправка геолокации,
 * вход в комнату и чат/события. Журнал кадров — внизу экрана.
 */
@Composable
fun RealtimeScreen(
    onBack: () -> Unit,
    viewModel: RealtimeViewModel = hiltViewModel()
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
                title = "Realtime",
                subtitle = "WebSocket-хаб · /ws",
                collapsed = collapsed,
                onBack = onBack,
                actions = {
                    IconButton(onClick = viewModel::clearLog) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = "Очистить журнал",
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
            item(key = "connection") {
                ExtraCard(
                    title = "Подключение",
                    subtitle = "ws://…/ws?room=…&user_id=…&name=…",
                    icon = Icons.Outlined.Sensors,
                    tint = if (uiState.isConnected) GotravelAccents.Green else GotravelAccents.Blue,
                    soft = if (uiState.isConnected) GotravelAccents.GreenSoft else GotravelAccents.BlueSoft
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExtraStatusDot(
                            color = when {
                                uiState.isConnected -> GotravelAccents.Green
                                uiState.isConnecting -> GotravelAccents.Amber
                                else -> MaterialTheme.colorScheme.outline
                            }
                        )
                        Text(
                            text = when {
                                uiState.isConnected -> "Подключено · комната «${uiState.room.ifBlank { "global" }}»"
                                uiState.isConnecting -> "Подключаемся…"
                                else -> "Не подключено"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp)
                        )
                        ExtraPill(
                            text = if (uiState.isConnected) "online" else "offline",
                            container = if (uiState.isConnected) {
                                GotravelAccents.GreenSoft
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            content = if (uiState.isConnected) {
                                GotravelAccents.Green
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    GotravelTextField(
                        value = uiState.room,
                        onValueChange = viewModel::onRoomChange,
                        label = "Комната (room)",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                    GotravelTextField(
                        value = uiState.userId,
                        onValueChange = viewModel::onUserIdChange,
                        label = "user_id (необязательно)",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    GotravelTextField(
                        value = uiState.name,
                        onValueChange = viewModel::onNameChange,
                        label = "Имя (необязательно)",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    if (!uiState.isConnected) {
                        GotravelPrimaryButton(
                            text = "Подключиться",
                            onClick = viewModel::connect,
                            loading = uiState.isConnecting,
                            enabled = !uiState.isConnecting,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        )
                    } else {
                        GotravelOutlineButton(
                            text = "Отключиться",
                            onClick = viewModel::disconnect,
                            contentColor = MaterialTheme.colorScheme.error,
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        )
                    }
                }
            }

            uiState.error?.let { error ->
                item(key = "error") {
                    ExtraErrorBox(message = error)
                }
            }

            item(key = "location") {
                ExtraCard(
                    title = "Геолокация",
                    subtitle = "{type:\"location\", location:{lat,lng,accuracy}}",
                    icon = Icons.Outlined.LocationOn,
                    tint = GotravelAccents.Pink,
                    soft = GotravelAccents.PinkSoft
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GotravelTextField(
                            value = uiState.lat,
                            onValueChange = viewModel::onLatChange,
                            label = "Широта",
                            modifier = Modifier.weight(1f)
                        )
                        GotravelTextField(
                            value = uiState.lng,
                            onValueChange = viewModel::onLngChange,
                            label = "Долгота",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    GotravelTextField(
                        value = uiState.accuracy,
                        onValueChange = viewModel::onAccuracyChange,
                        label = "Точность, м (accuracy)",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    GotravelTonalButton(
                        text = "Отправить геолокацию",
                        onClick = viewModel::sendLocation,
                        enabled = uiState.isConnected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                }
            }

            item(key = "chat") {
                ExtraCard(
                    title = "Комната и сообщения",
                    subtitle = "{type:\"join\", room} · {type:\"chat\", message}",
                    icon = Icons.Outlined.Chat,
                    tint = GotravelAccents.Violet,
                    soft = GotravelAccents.VioletSoft
                ) {
                    GotravelTonalButton(
                        text = "Войти в комнату (join)",
                        onClick = viewModel::joinRoom,
                        enabled = uiState.isConnected,
                        modifier = Modifier.fillMaxWidth()
                    )
                    GotravelTextField(
                        value = uiState.messageType,
                        onValueChange = viewModel::onMessageTypeChange,
                        label = "Тип события (type)",
                        placeholder = "chat",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                    GotravelTextField(
                        value = uiState.messageText,
                        onValueChange = viewModel::onMessageTextChange,
                        label = "Сообщение",
                        placeholder = "Текст сообщения или события",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    )
                    GotravelOutlineButton(
                        text = "Отправить сообщение",
                        onClick = viewModel::sendMessage,
                        enabled = uiState.isConnected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    )
                }
            }

            item(key = "log_title") {
                Text(
                    text = "Журнал кадров · ${uiState.entries.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
            }

            if (uiState.entries.isEmpty()) {
                item(key = "log_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "Кадры появятся после подключения к /ws",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(
                    items = uiState.entries,
                    key = { it.id }
                ) { entry ->
                    LogEntryCard(entry)
                }
            }
        }
    }
}

@Composable
private fun LogEntryCard(entry: RealtimeLogEntry) {
    val (label, accent, soft) = when (entry.direction) {
        "in" -> Triple("входящее", GotravelAccents.Green, GotravelAccents.GreenSoft)
        "out" -> Triple("исходящее", GotravelAccents.Blue, GotravelAccents.BlueSoft)
        else -> Triple("система", MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExtraPill(text = label, container = soft, content = accent)
                Text(
                    text = entry.time,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (entry.direction == "system") {
                Text(
                    text = entry.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 6.dp)
                )
            } else {
                ExtraCodeBlock(
                    text = entry.text,
                    maxLines = 20,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
