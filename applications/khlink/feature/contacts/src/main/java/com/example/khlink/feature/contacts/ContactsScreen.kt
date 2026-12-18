package com.example.khlink.feature.contacts

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.khlink.core.designsystem.components.GradientHeader
import com.example.khlink.core.designsystem.components.KhAvatar
import com.example.khlink.core.designsystem.components.KhChip
import com.example.khlink.core.designsystem.components.KhEmptyState
import com.example.khlink.core.designsystem.components.KhErrorBanner
import com.example.khlink.core.designsystem.components.KhIconBubble
import com.example.khlink.core.designsystem.components.KhProgressBarThemed
import com.example.khlink.core.designsystem.components.KhSearchField
import com.example.khlink.core.designsystem.components.KhSectionHeader
import com.example.khlink.core.designsystem.components.ShimmerBlock
import com.example.khlink.core.designsystem.components.pressScale
import com.example.khlink.core.designsystem.theme.KhLinkGradients
import com.example.khlink.core.common.asLastSeen
import com.example.khlink.core.domain.model.Chat
import com.example.khlink.core.domain.model.Contact
import com.example.khlink.core.domain.model.User

@Composable
fun ContactsScreen(
    onOpenChat: (Chat) -> Unit,
    onOpenProfile: (String) -> Unit = {},
    viewModel: ContactsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val contacts = state.visibleContacts()
    val requests = state.visibleRequests()

    LaunchedEffect(state.openedChat) {
        state.openedChat?.let {
            onOpenChat(it)
            viewModel.consumeOpenedChat()
        }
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
        contentPadding = PaddingValues(bottom = 118.dp)
    ) {
        item(key = "header") {
            ContactsHeader(
                total = state.contacts.size,
                online = state.contacts.count { it.user.isOnline },
                query = state.query,
                onQueryChange = viewModel::onQueryChange,
                onRefresh = viewModel::refresh
            )
        }

        item(key = "filter") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KhChip(
                    text = "Все",
                    selected = !state.onlyOnline,
                    onClick = { if (state.onlyOnline) viewModel.toggleOnline() }
                )
                KhChip(
                    text = "Онлайн",
                    selected = state.onlyOnline,
                    onClick = { if (!state.onlyOnline) viewModel.toggleOnline() }
                )
            }
        }

        if (state.error != null) {
            item(key = "error") {
                KhErrorBanner(message = state.error.orEmpty())
            }
        }

        if (requests.isNotEmpty()) {
            item(key = "requests-title") {
                KhSectionHeader(title = "Заявки · ${requests.size}")
            }
            items(requests, key = { "request-${it.user.id}" }) { contact ->
                ContactRequestRow(
                    contact = contact,
                    pending = state.pendingUserId == contact.user.id,
                    onAccept = { viewModel.acceptRequest(contact.user.id) }
                )
            }
        }

        if (state.query.trim().length >= 2) {
            item(key = "search-title") {
                KhSectionHeader(title = "Глобальный поиск")
            }

            if (state.isSearching) {
                item(key = "searching") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KhProgressBarThemed(size = 18.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Ищем людей…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (state.searchError != null) {
                item(key = "search-error") {
                    KhErrorBanner(
                        message = state.searchError.orEmpty(),
                        onRetry = viewModel::retrySearch
                    )
                }
            } else if (state.foundUsers.isEmpty()) {
                item(key = "search-empty") {
                    Text(
                        text = "Никого не нашли. Проверьте username.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp)
                    )
                }
            } else {
                items(state.foundUsers, key = { "found-${it.id}" }) { user ->
                    FoundUserRow(
                        user = user,
                        pending = state.pendingUserId == user.id,
                        onAdd = { viewModel.addContact(user.id) },
                        onOpenChat = { viewModel.openChat(user.id) },
                        onOpenProfile = { onOpenProfile(user.id) }
                    )
                }
            }
        }

        if (state.isLoading && contacts.isEmpty()) {
            items(count = 7, key = { "contact-shimmer-$it" }) {
                ContactSkeleton()
            }
        } else if (state.loadError != null && state.contacts.isEmpty()) {
            item(key = "load-error") {
                KhEmptyState(
                    icon = Icons.Default.ErrorOutline,
                    title = "Не удалось загрузить контакты",
                    subtitle = state.loadError.orEmpty(),
                    actionText = "Повторить",
                    onAction = viewModel::refresh
                )
            }
        } else if (contacts.isEmpty()) {
            item(key = "empty") {
                KhEmptyState(
                    icon = Icons.Rounded.Person,
                    title = if (state.onlyOnline) "Никого нет онлайн" else "Контактов пока нет",
                    subtitle = if (state.onlyOnline) {
                        "Снимите фильтр, чтобы увидеть всех."
                    } else {
                        "Найдите человека по username и добавьте в контакты."
                    },
                    actionText = if (state.onlyOnline) "Показать всех" else "Обновить",
                    onAction = {
                        if (state.onlyOnline) viewModel.toggleOnline() else viewModel.refresh()
                    }
                )
            }
        } else {
            item(key = "contacts-title") {
                KhSectionHeader(title = "Мои контакты · ${contacts.size}")
            }
            items(contacts, key = { it.user.id }) { contact ->
                ContactRow(
                    contact = contact,
                    pending = state.pendingUserId == contact.user.id,
                    onOpenChat = { viewModel.openChat(contact.user.id) },
                    onOpenProfile = { onOpenProfile(contact.user.id) },
                    onRemove = { viewModel.removeContact(contact.user.id) },
                    onBlock = { viewModel.blockUser(contact.user.id) }
                )
            }
        }
    }
}

@Composable
private fun ContactsHeader(
    total: Int,
    online: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    onRefresh: () -> Unit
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Люди рядом",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Контакты",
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

            Row(verticalAlignment = Alignment.CenterVertically) {
                StatPill(label = "Всего", value = total.toString())
                Spacer(Modifier.width(8.dp))
                StatPill(label = "Онлайн", value = online.toString(), accent = true)
            }

            Spacer(Modifier.height(14.dp))

            KhSearchField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = "Найти человека по username",
                container = Color.White.copy(alpha = 0.94f),
                textColor = Color(0xFF14122B),
                hintColor = Color(0xFF6B6885)
            )
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, accent: Boolean = false) {
    Surface(
        shape = CircleShape,
        color = if (accent) Color(0xFF55F0B4).copy(alpha = 0.22f) else Color.White.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun ContactRow(
    contact: Contact,
    pending: Boolean,
    onOpenChat: () -> Unit,
    onOpenProfile: () -> Unit,
    onRemove: () -> Unit,
    onBlock: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    var menuOpen by remember { mutableStateOf(false) }
    val user = contact.user
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onOpenChat
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenProfile)
        ) {
            KhAvatar(
                name = user.shownName,
                url = user.avatarUrl,
                size = 52.dp,
                showOnline = true,
                online = user.isOnline,
                gradient = contactGradient(user.id)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = user.shownName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (user.username.isNotBlank()) "@${user.username}" else user.email.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (user.isOnline) "в сети" else user.lastSeen.asLastSeen(),
                style = MaterialTheme.typography.labelSmall,
                color = if (user.isOnline) {
                    Color(0xFF16A34A)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
        if (pending) {
            KhProgressBarThemed(size = 20.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Forum,
                    contentDescription = "Написать",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
            Box {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { menuOpen = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Действия",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Профиль") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Person, contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            onOpenProfile()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Удалить из контактов") },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onRemove()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Заблокировать") },
                        leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onBlock()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactRequestRow(
    contact: Contact,
    pending: Boolean,
    onAccept: () -> Unit
) {
    val user = contact.user
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            KhAvatar(
                name = user.shownName,
                url = user.avatarUrl,
                size = 48.dp,
                gradient = KhLinkGradients.sunset
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.shownName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Хочет добавить вас в контакты",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Brush.linearGradient(KhLinkGradients.primary))
                    .clickable(enabled = !pending, onClick = onAccept)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                if (pending) {
                    KhProgressBarThemed(size = 16.dp)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Принять",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FoundUserRow(
    user: User,
    pending: Boolean,
    onAdd: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenProfile: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onOpenChat)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenProfile)
        ) {
            KhAvatar(
                name = user.shownName,
                url = user.avatarUrl,
                size = 44.dp,
                showOnline = true,
                online = user.isOnline,
                gradient = KhLinkGradients.ocean
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = user.shownName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "@${user.username}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = if (user.isOnline) "в сети" else user.lastSeen.asLastSeen(),
                style = MaterialTheme.typography.labelSmall,
                color = if (user.isOnline) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(enabled = !pending, onClick = onAdd),
            contentAlignment = Alignment.Center
        ) {
            if (pending) {
                KhProgressBarThemed(size = 16.dp)
            } else {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = "Добавить",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun ContactSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ShimmerBlock(modifier = Modifier.size(52.dp), shape = CircleShape)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(15.dp),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(Modifier.height(7.dp))
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(11.dp),
                shape = RoundedCornerShape(6.dp)
            )
        }
    }
}

private fun contactGradient(seed: String): List<Color> {
    val palettes = listOf(
        listOf(Color(0xFF6C5CE7), Color(0xFF8B5CF6)),
        listOf(Color(0xFF00C2C7), Color(0xFF3B82F6)),
        listOf(Color(0xFFFF5C8A), Color(0xFFFF9A62)),
        listOf(Color(0xFF4A3AFF), Color(0xFF00C2C7))
    )
    val index = (seed.hashCode() and Int.MAX_VALUE) % palettes.size
    return palettes[index]
}
