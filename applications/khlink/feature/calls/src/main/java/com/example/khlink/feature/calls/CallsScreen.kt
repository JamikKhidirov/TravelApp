package com.example.khlink.feature.calls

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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.khlink.core.designsystem.components.ShimmerBlock
import com.example.khlink.core.designsystem.components.pressScale
import com.example.khlink.core.designsystem.theme.KhLinkGradients
import com.example.khlink.core.common.asChatTime
import com.example.khlink.core.common.asDuration
import com.example.khlink.core.domain.model.CallRecord

@Composable
fun CallsScreen(
    onOpenCall: (CallLaunch) -> Unit = {},
    viewModel: CallsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val calls = state.visibleCalls()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is CallsEffect.OpenCall -> onOpenCall(effect.launch)
                is CallsEffect.ShowNotice ->
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 118.dp)
    ) {
        item(key = "header") {
            CallsHeader(
                total = state.calls.size,
                missed = state.calls.count { it.isMissed },
                onRefresh = { viewModel.onIntent(CallsIntent.Refresh) }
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
                    text = "Все звонки",
                    selected = state.filter == CallFilter.ALL,
                    onClick = { viewModel.onIntent(CallsIntent.FilterChanged(CallFilter.ALL)) }
                )
                KhChip(
                    text = "Пропущенные",
                    selected = state.filter == CallFilter.MISSED,
                    onClick = { viewModel.onIntent(CallsIntent.FilterChanged(CallFilter.MISSED)) }
                )
            }
        }

        if (state.error != null && state.calls.isNotEmpty()) {
            item(key = "error") {
                KhErrorBanner(
                    message = state.error.orEmpty(),
                    onRetry = { viewModel.onIntent(CallsIntent.Refresh) }
                )
            }
        }

        when {
            state.isLoading && state.calls.isEmpty() -> {
                items(count = 7, key = { "call-shimmer-$it" }) {
                    CallSkeleton()
                }
            }

            state.error != null && state.calls.isEmpty() -> {
                item(key = "load-error") {
                    KhEmptyState(
                        icon = Icons.Default.ErrorOutline,
                        title = "Не удалось загрузить историю",
                        subtitle = state.error.orEmpty(),
                        actionText = "Повторить",
                        onAction = { viewModel.onIntent(CallsIntent.Refresh) }
                    )
                }
            }

            calls.isEmpty() -> {
                item(key = "empty") {
                    KhEmptyState(
                        icon = Icons.Default.Call,
                        title = if (state.filter == CallFilter.MISSED) {
                            "Пропущенных нет"
                        } else {
                            "История пуста"
                        },
                        subtitle = "Здесь появятся входящие, исходящие и пропущенные звонки.",
                        actionText = if (state.filter == CallFilter.MISSED) {
                            "Показать все"
                        } else {
                            "Обновить"
                        },
                        onAction = {
                            if (state.filter == CallFilter.MISSED) {
                                viewModel.onIntent(CallsIntent.FilterChanged(CallFilter.ALL))
                            } else {
                                viewModel.onIntent(CallsIntent.Refresh)
                            }
                        }
                    )
                }
            }

            else -> {
                items(calls, key = { it.id }) { call ->
                    CallRow(
                        call = call,
                        isStarting = state.isStartingCall && state.startingCallId == call.id,
                        onCall = {
                            viewModel.onIntent(CallsIntent.CallClicked(call))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CallsHeader(
    total: Int,
    missed: Int,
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
                .padding(top = 14.dp, bottom = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Оставайтесь на связи",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "Звонки",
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

            Spacer(Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CallStat(label = "Всего", value = total.toString())
                CallStat(
                    label = "Пропущено",
                    value = missed.toString(),
                    accent = missed > 0
                )
            }
        }
    }
}

@Composable
private fun CallStat(label: String, value: String, accent: Boolean = false) {
    Surface(
        shape = CircleShape,
        color = if (accent) {
            Color(0xFFFF5C8A).copy(alpha = 0.28f)
        } else {
            Color.White.copy(alpha = 0.14f)
        }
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
private fun CallRow(
    call: CallRecord,
    isStarting: Boolean,
    onCall: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val directionIcon: ImageVector = when {
        call.isMissed -> Icons.Default.CallMissed
        call.isIncoming -> Icons.Default.CallReceived
        else -> Icons.Default.CallMade
    }
    val directionColor = when {
        call.isMissed -> Color(0xFFE11D48)
        call.isIncoming -> Color(0xFF16A34A)
        else -> MaterialTheme.colorScheme.primary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                enabled = !isStarting,
                interactionSource = interaction,
                indication = null,
                onClick = onCall
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        KhAvatar(
            name = call.peerName,
            url = call.peerAvatar,
            size = 52.dp,
            gradient = callGradient(call.id)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = call.peerName,
                style = MaterialTheme.typography.titleMedium,
                color = if (call.isMissed) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = directionIcon,
                    contentDescription = null,
                    tint = directionColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = when {
                        call.isMissed -> "Пропущенный"
                        call.isIncoming -> "Входящий"
                        else -> "Исходящий"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = directionColor
                )
                if (call.isVideo) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
                val duration = call.durationSec.asDuration()
                if (duration.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = duration,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = call.startedAt.asChatTime(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(KhLinkGradients.primary)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (call.isVideo) Icons.Default.Videocam else Icons.Default.Call,
                    contentDescription = "Позвонить",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun CallSkeleton() {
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
                    .fillMaxWidth(0.52f)
                    .height(15.dp),
                shape = RoundedCornerShape(8.dp)
            )
            Spacer(Modifier.height(7.dp))
            ShimmerBlock(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(11.dp),
                shape = RoundedCornerShape(6.dp)
            )
        }
        ShimmerBlock(
            modifier = Modifier
                .size(34.dp),
            shape = CircleShape
        )
    }
}

private fun callGradient(seed: String): List<Color> {
    val palettes = listOf(
        listOf(Color(0xFF6C5CE7), Color(0xFF8B5CF6)),
        listOf(Color(0xFF00C2C7), Color(0xFF3B82F6)),
        listOf(Color(0xFFFF5C8A), Color(0xFFFF9A62)),
        listOf(Color(0xFF4A3AFF), Color(0xFF00C2C7))
    )
    val index = (seed.hashCode() and Int.MAX_VALUE) % palettes.size
    return palettes[index]
}
