package com.example.gotravel.tickets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.ShimmerCard
import com.example.gotravel.components.TicketCard
import com.example.gotravel.destinations.LoadMoreFooter

/**
 * Билеты: закреплённый фильтр по транспорту + поиск.
 * Всё в sticky header, поэтому фильтры всегда под рукой.
 */
@Composable
fun TicketsScreen(
    onBack: () -> Unit,
    viewModel: TicketsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val paging = uiState.paging

    val tabs = listOf(
        null to "Все",
        "flight" to "✈️ Самолёт",
        "train" to "🚆 Поезд",
        "bus" to "🚌 Автобус"
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        topBar = { GotravelTopBar(title = "Билеты", onBack = onBack) }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            stickyHeader {
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(tabs) { (type, label) ->
                                FilterChip(
                                    selected = uiState.type == type,
                                    onClick = { viewModel.selectType(type) },
                                    label = { Text(label) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor =
                                            MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.query,
                            onValueChange = viewModel::onQueryChange,
                            placeholder = { Text("Город или перевозчик") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            leadingIcon = {
                                Icon(Icons.Default.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (uiState.query.isNotBlank()) {
                                    TextButton(onClick = viewModel::search) { Text("Найти") }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        )

                        if (uiState.total != null) {
                            Text(
                                text = "Найдено: ${uiState.total}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        }
                    }
                }
            }

            when {
                paging.isLoading && paging.items.isEmpty() -> {
                    items(6) {
                        ShimmerCard(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }

                paging.error != null && paging.items.isEmpty() -> item {
                    Box(
                        modifier = Modifier.fillParentMaxHeight(0.7f),
                        contentAlignment = Alignment.Center
                    ) {
                        ErrorState(message = paging.error!!, onRetry = viewModel::retry)
                    }
                }

                paging.isEmpty -> item {
                    Box(
                        modifier = Modifier.fillParentMaxHeight(0.7f),
                        contentAlignment = Alignment.Center
                    ) {
                        EmptyState(
                            title = "Билетов нет",
                            subtitle = "Попробуйте другой вид транспорта"
                        )
                    }
                }

                else -> {
                    items(paging.items) { ticket ->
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
