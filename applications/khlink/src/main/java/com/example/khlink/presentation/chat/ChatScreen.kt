package com.example.khlink.presentation.chat

import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.khlink.core.ui.components.GradientHeader
import com.example.khlink.core.ui.components.KhAvatar
import com.example.khlink.core.ui.components.KhEmptyState
import com.example.khlink.core.ui.components.KhErrorBanner
import com.example.khlink.core.ui.components.KhIconBubble
import com.example.khlink.core.ui.components.KhProgressBar
import com.example.khlink.core.ui.components.KhProgressBarThemed
import com.example.khlink.core.ui.components.KhVoiceWaveform
import com.example.khlink.core.ui.theme.KhLinkGradients
import com.example.khlink.core.util.asClock
import com.example.khlink.core.util.asDayLabel
import com.example.khlink.core.util.asDuration
import com.example.khlink.domain.model.Message
import com.example.khlink.domain.model.MessageType
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun ChatScreen(
    onBack: () -> Unit,
    viewModel: ChatViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val context = LocalContext.current

    val extraItems = (if (state.error != null && state.messages.isNotEmpty()) 1 else 0)
    LaunchedEffect(state.messages.size, state.peerTyping) {
        if (state.messages.isNotEmpty()) {
            val target = extraItems + state.messages.size - 1 + if (state.peerTyping) 1 else 0
            listState.animateScrollToItem(target.coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChatHeader(
                title = state.headerTitle,
                avatarUrl = state.headerAvatar,
                status = state.headerStatus,
                online = state.peerOnline,
                isRealtimeOnline = state.isRealtimeOnline,
                onBack = onBack,
                onCall = {
                    Toast.makeText(context, "Звонки появятся в следующем обновлении", Toast.LENGTH_SHORT).show()
                },
                onVideoCall = {
                    Toast.makeText(context, "Видеозвонки появятся в следующем обновлении", Toast.LENGTH_SHORT).show()
                }
            )

            Box(modifier = Modifier.weight(1f)) {
                when {
                    state.isLoading && state.messages.isEmpty() -> ChatLoading()

                    state.error != null && state.messages.isEmpty() -> {
                        KhEmptyState(
                            icon = Icons.Default.ErrorOutline,
                            title = "Не удалось загрузить",
                            subtitle = state.error.orEmpty(),
                            actionText = "Повторить",
                            onAction = viewModel::refresh,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    state.messages.isEmpty() -> {
                        KhEmptyState(
                            icon = Icons.Rounded.Forum,
                            title = "Начните разговор",
                            subtitle = "Напишите первое сообщение — оно появится здесь.",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    else -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 12.dp,
                                bottom = 12.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (state.error != null) {
                                item(key = "error") {
                                    KhErrorBanner(
                                        message = state.error.orEmpty(),
                                        onRetry = viewModel::refresh
                                    )
                                }
                            }

                            itemsIndexed(
                                items = state.messages,
                                key = { _, message -> message.id }
                            ) { index, message ->
                                val day = message.createdAt.asDayLabel()
                                val previousDay = state.messages
                                    .getOrNull(index - 1)
                                    ?.createdAt
                                    ?.asDayLabel()

                                if (index == 0 || day != previousDay) {
                                    DayChip(day)
                                }

                                MessageBubble(
                                    message = message,
                                    isMine = message.isMine(state.currentUserId),
                                    showSender = state.chat?.isGroup() == true,
                                    senderFallback = if (message.senderId == state.currentUserId) {
                                        state.currentUserName
                                    } else {
                                        state.chat?.participants
                                            ?.firstOrNull { it.id == message.senderId }
                                            ?.shownName
                                            .orEmpty()
                                    }
                                )
                            }

                            if (state.peerTyping) {
                                item(key = "typing") {
                                    TypingBubble(
                                        name = state.chat
                                            ?.peer(state.currentUserId)
                                            ?.shownName
                                            ?: state.headerTitle
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ChatInputBar(
                draft = state.draft,
                isSending = state.isSending,
                onDraftChange = viewModel::onDraftChange,
                onSend = viewModel::send,
                onAttach = {
                    Toast.makeText(context, "Вложения скоро", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

@Composable
private fun ChatHeader(
    title: String,
    avatarUrl: String?,
    status: String,
    online: Boolean,
    isRealtimeOnline: Boolean,
    onBack: () -> Unit,
    onCall: () -> Unit,
    onVideoCall: () -> Unit
) {
    GradientHeader(
        modifier = Modifier.fillMaxWidth(),
        gradient = KhLinkGradients.aurora,
        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp)
                .padding(top = 6.dp, bottom = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KhIconBubble(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    onClick = onBack,
                    size = 42.dp
                )

                Spacer(Modifier.width(8.dp))

                KhAvatar(
                    name = title,
                    url = avatarUrl,
                    size = 44.dp,
                    showOnline = true,
                    online = online,
                    gradient = KhLinkGradients.sunset,
                    borderColor = Color.White.copy(alpha = 0.35f)
                )

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isRealtimeOnline) Color(0xFF55F0B4)
                                    else Color.White.copy(alpha = 0.5f)
                                )
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = status.ifBlank {
                                if (isRealtimeOnline) "в сети" else "офлайн"
                            },
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                KhIconBubble(
                    icon = Icons.Default.Call,
                    contentDescription = "Позвонить",
                    onClick = onCall,
                    size = 40.dp
                )
                Spacer(Modifier.width(6.dp))
                KhIconBubble(
                    icon = Icons.Default.Videocam,
                    contentDescription = "Видеозвонок",
                    onClick = onVideoCall,
                    size = 40.dp
                )
            }
        }
    }
}

@Composable
private fun DayChip(day: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
        ) {
            Text(
                text = day,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun MessageBubble(
    message: Message,
    isMine: Boolean,
    showSender: Boolean,
    senderFallback: String
) {
    val bubbleShape = if (isMine) {
        RoundedCornerShape(
            topStart = 22.dp,
            topEnd = 22.dp,
            bottomStart = 22.dp,
            bottomEnd = 7.dp
        )
    } else {
        RoundedCornerShape(
            topStart = 22.dp,
            topEnd = 22.dp,
            bottomStart = 7.dp,
            bottomEnd = 22.dp
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom
    ) {
        if (!isMine) {
            KhAvatar(
                name = senderFallback.ifBlank { "K" },
                url = null,
                size = 28.dp,
                gradient = KhLinkGradients.ocean
            )
            Spacer(Modifier.width(6.dp))
        }

        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 312.dp)
        ) {
            if (!isMine && showSender && senderFallback.isNotBlank()) {
                Text(
                    text = senderFallback,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp, bottom = 3.dp)
                )
            }

            val background: Brush = if (isMine) {
                Brush.linearGradient(KhLinkGradients.bubbleOut)
            } else {
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.surface
                    )
                )
            }

            Column(
                modifier = Modifier
                    .clip(bubbleShape)
                    .background(background)
                    .padding(
                        horizontal = if (message.type == MessageType.IMAGE) 5.dp else 13.dp,
                        vertical = if (message.type == MessageType.IMAGE) 5.dp else 9.dp
                    )
            ) {
                MessageContent(message = message, isMine = isMine)

                Spacer(Modifier.height(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = message.createdAt.asClock(),
                        fontSize = 10.sp,
                        color = if (isMine) {
                            Color.White.copy(alpha = 0.76f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    if (isMine) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.DoneAll,
                            contentDescription = if (message.isRead) "Прочитано" else "Отправлено",
                            tint = if (message.isRead) {
                                Color(0xFF7EF1FF)
                            } else {
                                Color.White.copy(alpha = 0.62f)
                            },
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (message.reactions.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    message.reactions.forEach { reaction ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${reaction.emoji} ${reaction.count}",
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageContent(message: Message, isMine: Boolean) {
    val textColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface

    if (message.isDeleted) {
        Text(
            text = "Сообщение удалено",
            color = textColor.copy(alpha = 0.65f),
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic
        )
        return
    }

    when (message.type) {
        MessageType.IMAGE -> {
            val url = message.mediaUrl
            if (!url.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = url,
                    contentDescription = "Фото",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .widthIn(max = 250.dp)
                        .height(170.dp)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    when (painter.state) {
                        is AsyncImagePainter.State.Success -> SubcomposeAsyncImageContent()
                        else -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            KhProgressBarThemed(size = 22.dp)
                        }
                    }
                }
                if (message.text.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = message.text,
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Text(
                    text = message.text.ifBlank { "Фотография" },
                    color = textColor,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        MessageType.VOICE -> VoiceMessageContent(message, isMine)

        MessageType.DOCUMENT -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            if (isMine) Color.White.copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        tint = if (isMine) Color.White else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column {
                    Text(
                        text = message.text.ifBlank { "Документ" },
                        color = textColor,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Нажмите, чтобы открыть",
                        color = textColor.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        else -> {
            Text(
                text = message.text.ifBlank { "…" },
                color = textColor,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun VoiceMessageContent(message: Message, isMine: Boolean) {
    var playing by remember(message.id) { mutableStateOf(false) }
    val color = if (isMine) Color.White else MaterialTheme.colorScheme.primary
    val progress by animateFloatAsState(
        targetValue = if (playing) 1f else 0f,
        animationSpec = if (playing) {
            tween(durationMillis = 18_000, easing = LinearEasing)
        } else {
            tween(durationMillis = 0)
        },
        label = "voiceProgress"
    )

    LaunchedEffect(playing) {
        if (playing) {
            delay(18_000)
            playing = false
        }
    }

    val duration = message.durationSec.asDuration().ifBlank {
        val seconds = abs(message.id.hashCode()) % 38 + 12
        "0:${seconds.toString().padStart(2, '0')}"
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (isMine) Color.White.copy(alpha = 0.22f)
                    else MaterialTheme.colorScheme.primaryContainer
                )
                .clickable { playing = !playing },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Пауза" else "Воспроизвести",
                tint = color,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(Modifier.width(9.dp))
        KhVoiceWaveform(
            progress = progress,
            color = color,
            modifier = Modifier
                .width(158.dp)
                .height(28.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = duration,
            color = color.copy(alpha = 0.8f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun TypingBubble(name: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KhAvatar(
            name = name,
            url = null,
            size = 28.dp,
            gradient = KhLinkGradients.ocean
        )
        Spacer(Modifier.width(6.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Text(
                text = "$name печатает…",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ChatLoading() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        KhProgressBarThemed(size = 34.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Загружаем сообщения…",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ChatInputBar(
    draft: String,
    isSending: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onAttach: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            KhIconBubble(
                icon = Icons.Rounded.AttachFile,
                contentDescription = "Прикрепить",
                onClick = onAttach,
                size = 44.dp,
                container = MaterialTheme.colorScheme.surfaceVariant,
                tint = MaterialTheme.colorScheme.primary
            )

            Spacer(Modifier.width(7.dp))

            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        text = "Сообщение…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                shape = RoundedCornerShape(22.dp),
                textStyle = MaterialTheme.typography.bodyMedium,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary
                )
            )

            Spacer(Modifier.width(7.dp))

            val sendScale by animateFloatAsState(
                targetValue = if (draft.isBlank()) 0.92f else 1f,
                animationSpec = tween(180),
                label = "sendScale"
            )
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .scale(sendScale)
                    .clip(CircleShape)
                    .background(
                        if (draft.isNotBlank() || isSending) {
                            Brush.linearGradient(KhLinkGradients.primary)
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    MaterialTheme.colorScheme.surfaceVariant
                                )
                            )
                        }
                    )
                    .clickable(enabled = draft.isNotBlank() && !isSending, onClick = onSend),
                contentAlignment = Alignment.Center
            ) {
                if (isSending) {
                    KhProgressBar(size = 20.dp, color = Color.White)
                } else {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Отправить",
                        tint = if (draft.isNotBlank()) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}
