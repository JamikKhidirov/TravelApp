package com.example.gotravel.tickets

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Train
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelFilterChip
import com.example.gotravel.common.GotravelSearchField
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.ShimmerCard
import com.example.gotravel.components.TicketCard
import com.example.gotravel.destinations.LoadMoreFooter

/**
 * Билеты: фильтр по виду транспорта, поиск и список рейсов.
 * Фильтры и поиск закреплены над списком и всегда под рукой.
 */
@Composable
fun TicketsScreen(
    onBack: () -> Unit,
    viewModel: TicketsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val paging = uiState.paging

    val tabs = listOf(
        Triple<String?, String, ImageVector?>(null, "Все", null),
        Triple("flight", "Самолёт", Icons.Outlined.Flight),
        Triple("train", "Поезд", Icons.Outlined.Train),
        Triple("bus", "Автобус", Icons.Outlined.DirectionsBus)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { GotravelTopBar(title = "Билеты", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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

                GotravelSearchField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = "Город или перевозчик",
                    onSearch = viewModel::search,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp)
                )

                if (uiState.total != null) {
                    Text(
                        text = "Найдено билетов: ${uiState.total}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, start = 20.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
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
                            EmptyState(
                                title = "Билетов нет",
                                subtitle = "Попробуйте другой вид транспорта или измените запрос"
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
