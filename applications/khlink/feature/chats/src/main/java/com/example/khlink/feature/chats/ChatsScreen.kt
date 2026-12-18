package com.example.khlink.feature.chats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khlink.core.designsystem.components.GradientHeader
import com.example.khlink.core.designsystem.components.KhAvatar
import com.example.khlink.core.designsystem.components.KhChip
import com.example.khlink.core.designsystem.components.KhEmptyState
import com.example.khlink.core.designsystem.components.KhErrorBanner
import com.example.khlink.core.designsystem.components.KhIconBubble
import com.example.khlink.core.designsystem.components.KhSearchField
import com.example.khlink.core.designsystem.components.ShimmerBlock
import com.example.khlink.core.designsystem.components.pressScale
import com.example.khlink.core.designsystem.theme.KhLinkGradients
import com.example.khlink.core.common.asChatTime
import com.example.khlink.core.common.asLastSeen
import com.example.khlink.core.common.initials
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.MessageType

/**
 * Список чатов.
 *
 * Сверху — «живая» градиентная шапка с профилем и поиском, ниже — фильтры
 * и карточки чатов. При realtime-событии список тихо обновляется, не мигая
 * полноэкранной загрузкой.
 */
@Composable
fun ChatsScreen(
    onOpenChat: (Chat) -> Unit,
    onNewChat: () -> Unit,
    onUnreadChanged: (Int) -> Unit,
    viewModel: ChatsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val visibleChats = state.visibleChats()

    LaunchedEffect(state.unreadTotal) {
        onUnreadChanged(state.unreadTotal)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 118.dp)
        ) {
            item(key = "header") {
                ChatsHeader(
                    name = state.currentUserName.ifBlank { "друг" },
                    avatarUrl = state.currentUserAvatar,
                    unreadTotal = state.unreadTotal,
                    isRealtimeOnline = state.isRealtimeOnline,
                    query = state.query,
                    onQueryChange = viewModel::onQueryChange,
                    onRefresh = viewModel::refresh,
                    onNewChat = onNewChat
                )
            }

            item(key = "filters") {
                ChatFilters(
                    selected = state.filter,
                    onSelect = viewModel::onFilterChange
                )
            }

            if (state.error != null && state.chats.isNotEmpty()) {
                item(key = "error") {
                    KhErrorBanner(
                        message = state.error.orEmpty(),
                        onRetry = viewModel::refresh
                    )
                }
            }

            when {
                state.isLoading && state.chats.isEmpty() -> {
                    items(count = 7, key = { "shimmer-$it" }) {
                        ChatRowSkeleton()
                    }
                }

                state.error != null && state.chats.isEmpty() -> {
                    item(key = "load-error") {
                        KhEmptyState(
                            icon = Icons.Default.ErrorOutline,
                            title = "Не удалось загрузить чаты",
                            subtitle = state.error.orEmpty(),
                            actionText = "Повторить",
                            onAction = viewModel::refresh
                        )
                    }
                }

                visibleChats.isEmpty() -> {
                    item(key = "empty") {
                        val filtered = state.query.isNotBlank() ||
                            state.filter != ChatFilter.ALL
                        KhEmptyState(
                            icon = Icons.Rounded.Forum,
                            title = if (filtered) "Ничего не найдено" else "Пока тихо",
                            subtitle = if (filtered) {
                                "Попробуйте другой запрос или снимите фильтр."
                            } else {
                                "Начните первый диалог — он появится здесь."
                            },
                            actionText = if (filtered) "Сбросить" else "Новый чат",
                            onAction = {
                                if (filtered) {
                                    viewModel.onQueryChange("")
                                    viewModel.onFilterChange(ChatFilter.ALL)
                                } else {
                                    onNewChat()
                                }
                            }
                        )
                    }
                }

                else -> {
                    items(
                        items = visibleChats,
                        key = { it.id }
                    ) { chat ->
                        ChatRow(
                            chat = chat,
                            currentUserId = state.currentUserId,
                            onClick = { onOpenChat(chat) }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.isRefreshing,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = "Обновляем…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ChatsHeader(
    name: String,
    avatarUrl: String?,
    unreadTotal: Int,
    isRealtimeOnline: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onNewChat: () -> Unit
) {
    GradientHeader(
        modifier = Modifier.fillMaxWidth(),
        gradient = KhLinkGradients.aurora,
        shape = RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KhAvatar(
                    name = name,
                    url = avatarUrl,
                    size = 50.dp,
                    showOnline = true,
                    online = isRealtimeOnline,
                    gradient = listOf(Color(0xFFFF5C8A), Color(0xFFFF9A62)),
                    borderColor = Color.White.copy(alpha = 0.35f)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Привет, $name",
                        color = Color.White.copy(alpha = 0.82f),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Чаты",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                KhIconBubble(
                    icon = Icons.Rounded.Refresh,
                    contentDescription = "Обновить",
                    onClick = onRefresh,
                    size = 42.dp
                )
                Spacer(Modifier.width(8.dp))
                KhIconBubble(
                    icon = Icons.Default.Add,
                    contentDescription = "Новый чат",
                    onClick = onNewChat,
                    size = 42.dp,
                    container = Color.White.copy(alpha = 0.24f)
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(
                            if (isRealtimeOnline) Color(0xFF55F0B4) else Color.White.copy(alpha = 0.5f)
                        )
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (isRealtimeOnline) "На связи" else "Нет соединения",
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = if (unreadTotal > 0) {
                            "$unreadTotal новых"
                        } else {
                            "Всё прочитано"
                        },
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            KhSearchField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = "Поиск по имени или сообщению",
                container = Color.White.copy(alpha = 0.94f),
                textColor = Color(0xFF14122B),
                hintColor = Color(0xFF6B6885)
            )
        }
    }
}

@Composable
private fun ChatFilters(
    selected: ChatFilter,
    onSelect: (ChatFilter) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ChatFilter.entries.forEach { filter ->
            KhChip(
                text = when (filter) {
                    ChatFilter.ALL -> "Все"
                    ChatFilter.UNREAD -> "Непрочитанные"
                    ChatFilter.GROUPS -> "Группы"
                },
                selected = filter == selected,
                onClick = { onSelect(filter) }
            )
        }
    }
}

@Composable
private fun ChatRow(
    chat: Chat,
    currentUserId: String?,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val title = chat.displayTitle(currentUserId)
    val preview = chat.lastMessage?.let { message ->
        when (message.type) {
            MessageType.VOICE -> "Голосовое сообщение"
            MessageType.IMAGE -> "Фотография"
            MessageType.VIDEO -> "Видео"
            MessageType.DOCUMENT -> "Документ"
            else -> message.text.ifBlank { "Сообщение" }
        }
    } ?: "Нет сообщений"
    val peer = chat.peer(currentUserId)
    val statusLine = if (chat.isGroup() || peer == null) {
        null
    } else if (peer.isOnline) {
        "в сети"
    } else {
        peer.lastSeen?.takeIf { it.isNotBlank() }?.asLastSeen()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(RoundedCornerShape(22.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        color = if (chat.unreadCount > 0) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
        } else {
            Color.Transparent
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KhAvatar(
                name = title,
                url = chat.displayAvatar(currentUserId),
                size = 56.dp,
                showOnline = true,
                online = chat.peer(currentUserId)?.isOnline == true,
                gradient = avatarGradient(chat.id)
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (chat.isGroup()) {
                        Icon(
                            imageVector = Icons.Rounded.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (chat.unreadCount > 0) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = (chat.lastMessage?.createdAt ?: chat.updatedAt).asChatTime(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (chat.unreadCount > 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (chat.unreadCount > 0) FontWeight.Bold else FontWeight.Normal
                    )
                }

                Spacer(Modifier.height(3.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (chat.unreadCount > 0) {
                        Spacer(Modifier.width(8.dp))
                        UnreadBadge(chat.unreadCount)
                    }
                }

                if (!statusLine.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (peer?.isOnline == true) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun UnreadBadge(count: Int) {
    Box(
        modifier = Modifier
            .height(22.dp)
            .widthIn(min = 22.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(KhLinkGradients.primary))
            .padding(horizontal = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (count > 9) "9+" else count.toString(),
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun ChatRowSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShimmerBlock(
            modifier = Modifier.size(56.dp),
            shape = CircleShape
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(16.dp),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(Modifier.height(8.dp))
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.82f)
                    .height(12.dp),
                shape = RoundedCornerShape(6.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        ShimmerBlock(
            modifier = Modifier
                .width(38.dp)
                .height(12.dp),
            shape = RoundedCornerShape(6.dp)
        )
    }
}

private fun avatarGradient(seed: String): List<Color> {
    val palettes = listOf(
        listOf(Color(0xFF6C5CE7), Color(0xFF8B5CF6)),
        listOf(Color(0xFF00C2C7), Color(0xFF3B82F6)),
        listOf(Color(0xFFFF5C8A), Color(0xFFFF9A62)),
        listOf(Color(0xFF4A3AFF), Color(0xFF00C2C7))
    )
    val index = (seed.initials().hashCode() + seed.length).mod(palettes.size)
    return palettes[index]
}
