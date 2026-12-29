package com.example.gotravel.tickets

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.FlightLand
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelFilterChip
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelText
import com.example.gotravel.common.GotravelTextField
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.GotravelTabBottomPadding
import com.example.gotravel.common.ShimmerCard
import com.example.gotravel.components.TicketCard
import com.example.gotravel.destinations.LoadMoreFooter

/**
 * Билеты: маршрут «Откуда → Куда», вид транспорта и список рейсов.
 *
 * Верхняя панель плавно уменьшается при скролле, нижняя навигация
 * автоматически уезжает вниз (см. GotravelNavGraph). Тап по карточке
 * открывает полноэкранный детальный просмотр билета (GET /tickets/{id}).
 */
@Composable
fun TicketsScreen(
    onBack: () -> Unit,
    onOpenTicket: (String) -> Unit,
    initialOrigin: String? = null,
    initialDestination: String? = null,
    viewModel: TicketsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val paging = uiState.paging

    LaunchedEffect(initialOrigin, initialDestination) {
        viewModel.applyInitialRoute(initialOrigin, initialDestination)
    }

    val listState = rememberLazyListState()
    listState.GotravelHideBarsOnScroll()
    val collapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    val tabs = listOf(
        Triple<String?, String, ImageVector?>(null, "Все", null),
        Triple("flight", "Самолёт", Icons.Outlined.Flight),
        Triple("train", "Поезд", Icons.Outlined.Train),
        Triple("bus", "Автобус", Icons.Outlined.DirectionsBus)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GotravelTopBar(
                title = "Билеты",
                subtitle = "Самолёты, поезда и автобусы",
                collapsed = collapsed,
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                // --- Маршрут: Откуда → Куда ----------------------------------
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GotravelTextField(
                                value = uiState.origin,
                                onValueChange = viewModel::onOriginChange,
                                label = "Откуда",
                                placeholder = "Город",
                                modifier = Modifier.weight(1f),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.FlightTakeoff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                            )
                            Surface(
                                onClick = viewModel::swapRoute,
                                modifier = Modifier.size(42.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.SwapHoriz,
                                        contentDescription = "Поменять города местами",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            GotravelTextField(
                                value = uiState.destination,
                                onValueChange = viewModel::onDestinationChange,
                                label = "Куда",
                                placeholder = "Город",
                                modifier = Modifier.weight(1f),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.FlightLand,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { viewModel.search() })
                            )
                        }

                        GotravelTextField(
                            value = uiState.from,
                            onValueChange = viewModel::onFromChange,
                            label = "Дата отправления от (необязательно)",
                            placeholder = "ГГГГ-ММ-ДД",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.search() })
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val originRu = GotravelText.cityRu(uiState.origin.trim())
                            val destinationRu = GotravelText.cityRu(uiState.destination.trim())
                            val routeHint = when {
                                uiState.origin.isNotBlank() && uiState.destination.isNotBlank() ->
                                    "$originRu → $destinationRu"

                                uiState.origin.isNotBlank() -> "Из $originRu"
                                uiState.destination.isNotBlank() -> "В $destinationRu"
                                else -> "Укажите города — покажем подходящие рейсы"
                            }
                            Text(
                                text = routeHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (uiState.origin.isNotBlank() || uiState.destination.isNotBlank() ||
                                uiState.from.isNotBlank()
                            ) {
                                TextButton(
                                    onClick = viewModel::clearRoute,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Сбросить",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        GotravelPrimaryButton(
                            text = "Найти билеты",
                            onClick = viewModel::search,
                            leadingIcon = Icons.Filled.Search,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        )
                    }
                }

                // --- Вид транспорта -----------------------------------------
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tabs.forEach { (type, label, icon) ->
                        GotravelFilterChip(
                            text = label,
                            selected = uiState.type == type,
                            onClick = { viewModel.selectType(type) },
                            leadingIcon = icon
                        )
                    }
                }

                if (uiState.total != null) {
                    val routeLabel = listOfNotNull(
                        GotravelText.cityRu(uiState.appliedOrigin),
                        GotravelText.cityRu(uiState.appliedDestination)
                    ).joinToString(" → ")
                    Text(
                        text = buildString {
                            append("Найдено билетов: ${uiState.total}")
                            if (routeLabel.isNotBlank()) append(" · $routeLabel")
                            uiState.appliedFrom?.let { append(" · от $it") }
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp, start = 20.dp, end = 20.dp)
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = GotravelTabBottomPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    paging.isLoading && paging.items.isEmpty() -> {
                        items(6) {
                            ShimmerCard(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }

                    paging.error != null && paging.items.isEmpty() -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillParentMaxHeight(0.75f),
                            contentAlignment = Alignment.Center
                        ) {
                            ErrorState(message = paging.error!!, onRetry = viewModel::retry)
                        }
                    }

                    paging.isEmpty -> item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillParentMaxHeight(0.75f),
                            contentAlignment = Alignment.Center
                        ) {
                            val hasRoute = uiState.appliedOrigin != null ||
                                uiState.appliedDestination != null
                            EmptyState(
                                title = "Билетов нет",
                                subtitle = if (hasRoute) {
                                    "По этому маршруту рейсов не нашлось — попробуйте поменять города или вид транспорта"
                                } else {
                                    "Попробуйте другой вид транспорта или укажите города"
                                }
                            )
                        }
                    }

                    else -> {
                        items(
                            items = paging.items,
                            key = { it.id ?: it.hashCode().toString() }
                        ) { ticket ->
                            TicketCard(
                                ticket = ticket,
                                onClick = { ticket.id?.let(onOpenTicket) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                        item {
                            LoadMoreFooter(
                                isLoading = paging.isLoading,
                                isEndReached = paging.isEndReached,
                                onLoadMore = viewModel::loadMore
                            )
                        }
                    }
                }
            }
        }
    }
}
