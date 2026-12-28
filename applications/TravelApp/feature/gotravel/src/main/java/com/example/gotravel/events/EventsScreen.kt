package com.example.gotravel.events

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tour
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.ExtraCard
import com.example.gotravel.common.ExtraCodeBlock
import com.example.gotravel.common.ExtraErrorBox
import com.example.gotravel.common.ExtraPill
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelFilterChip
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTextField
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.IconTile
import com.example.gotravel.common.asDateTime
import com.example.gotravel.common.prettyJsonString
import com.example.gotravel.common.shortId
import com.example.gotravel.destinations.LoadMoreFooter
import com.example.network.gotravel.dto.EventDto

/**
 * События каталога: GET /api/v1/events.
 * Фильтры по агрегату и id сущности, лимит, раскрытие payload.
 */
@Composable
fun EventsScreen(
    onBack: () -> Unit,
    viewModel: EventsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    listState.GotravelHideBarsOnScroll()
    val collapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    val aggregates = listOf(
        null to "Все",
        "destination" to "Направления",
        "tour" to "Туры",
        "ticket" to "Билеты",
        "voucher" to "Ваучеры",
        "review" to "Отзывы"
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GotravelTopBar(
                title = "События каталога",
                subtitle = "Лента изменений · /api/v1/events",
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
            when {
                uiState.isLoading && uiState.events.isEmpty() -> GotravelListSkeleton(rows = 5)

                uiState.error != null && uiState.events.isEmpty() -> ErrorState(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::retry
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "filters") {
                        ExtraCard(
                            title = "Фильтры",
                            subtitle = "Тип сущности, её id и размер выборки",
                            icon = Icons.Outlined.Bolt,
                            tint = GotravelAccents.Violet,
                            soft = GotravelAccents.VioletSoft
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                aggregates.forEach { (value, label) ->
                                    GotravelFilterChip(
                                        text = label,
                                        selected = uiState.aggregate == value,
                                        onClick = { viewModel.selectAggregate(value) }
                                    )
                                }
                            }
                            GotravelTextField(
                                value = uiState.aggregateId,
                                onValueChange = viewModel::onAggregateIdChange,
                                label = "aggregate_id (необязательно)",
                                placeholder = "UUID направления, тура или билета",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(20, 50, 100).forEach { limit ->
                                        GotravelFilterChip(
                                            text = "$limit",
                                            selected = uiState.limit == limit,
                                            onClick = { viewModel.selectLimit(limit) }
                                        )
                                    }
                                }
                                if (uiState.aggregateId.isNotBlank()) {
                                    ExtraPill(
                                        text = "Сброс",
                                        container = MaterialTheme.colorScheme.surfaceVariant,
                                        content = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.clickableReset(viewModel::clearAggregateId)
                                    )
                                }
                            }
                            GotravelPrimaryButton(
                                text = "Применить",
                                onClick = viewModel::applyFilter,
                                loading = uiState.isLoading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp)
                            )
                        }
                    }

                    if (uiState.error != null) {
                        item(key = "error") {
                            ExtraErrorBox(message = uiState.error.orEmpty())
                        }
                    }

                    item(key = "count") {
                        Text(
                            text = "Событий: ${uiState.events.size}" +
                                (uiState.aggregate?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                        )
                    }

                    if (uiState.events.isEmpty() && !uiState.isLoading) {
                        item(key = "empty") {
                            EmptyState(
                                title = "Событий нет",
                                subtitle = "Попробуйте выбрать другой агрегат или очистить aggregate_id",
                                modifier = Modifier.fillParentMaxHeight(0.55f)
                            )
                        }
                    } else {
                        items(
                            items = uiState.events,
                            key = { it.id ?: "${it.type}-${it.aggregateId}-${it.createdAt}-${it.hashCode()}" }
                        ) { event ->
                            EventCard(
                                event = event,
                                expanded = uiState.expandedId == (event.id ?: event.hashCode().toString()),
                                onToggle = {
                                    viewModel.toggleExpanded(event.id ?: event.hashCode().toString())
                                }
                            )
                        }
                    }

                    if (uiState.events.isNotEmpty()) {
                        item(key = "footer") {
                            LoadMoreFooter(
                                isLoading = uiState.isLoading,
                                isEndReached = true,
                                onLoadMore = {}
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Modifier.clickableReset(onClick: () -> Unit): Modifier =
    this.then(Modifier.clickable(onClick = onClick))

@Composable
private fun EventCard(
    event: EventDto,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val accent = eventAccent(event.aggregate)
    val payloadPretty = remember(event.payload) { prettyJsonString(event.payload) }
    val key = event.id ?: event.hashCode().toString()

    Surface(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = eventIcon(event.aggregate),
                    tint = accent.first,
                    background = accent.second,
                    size = 40.dp,
                    iconSize = 20.dp,
                    shape = RoundedCornerShape(12.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        text = event.type?.replace('_', ' ')?.replaceFirstChar { it.uppercase() }
                            ?: "Событие",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${event.aggregate ?: "catalog"} · ${event.aggregateId.shortId()} · ${event.createdAt.asDateTime()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                ExtraPill(
                    text = event.aggregate ?: "event",
                    container = accent.second,
                    content = accent.first
                )
            }

            if (!event.payload.isNullOrBlank()) {
                ExtraCodeBlock(
                    text = if (expanded) payloadPretty else payloadPretty,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    text = if (expanded) "Свернуть" else "Показать payload полностью",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun eventAccent(aggregate: String?): Pair<Color, Color> = when (aggregate?.lowercase()) {
    "destination" -> GotravelAccents.Blue to GotravelAccents.BlueSoft
    "tour" -> GotravelAccents.Violet to GotravelAccents.VioletSoft
    "ticket" -> GotravelAccents.Pink to GotravelAccents.PinkSoft
    "voucher" -> GotravelAccents.Green to GotravelAccents.GreenSoft
    "review" -> GotravelAccents.Amber to GotravelAccents.AmberSoft
    else -> GotravelAccents.Teal to GotravelAccents.TealSoft
}

private fun eventIcon(aggregate: String?) = when (aggregate?.lowercase()) {
    "destination" -> Icons.Outlined.Place
    "tour" -> Icons.Outlined.Tour
    "ticket" -> Icons.Outlined.ConfirmationNumber
    "voucher" -> Icons.Outlined.LocalOffer
    else -> Icons.Outlined.Event
}
