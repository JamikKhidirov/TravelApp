package com.example.gotravel.destinations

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelSearchField
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.GotravelTonalButton
import com.example.gotravel.common.ShimmerCard
import com.example.gotravel.components.DestinationCard

/**
 * Направления (города и страны): поиск закреплён над списком,
 * тап по карточке открывает туры этого города.
 */
@Composable
fun DestinationsScreen(
    onBack: () -> Unit,
    onOpenTours: (destinationId: String?, city: String?) -> Unit,
    viewModel: DestinationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val paging = uiState.paging

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { GotravelTopBar(title = "Направления", onBack = onBack) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
            ) {
                GotravelSearchField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = "Город или страна",
                    onSearch = viewModel::search
                )
                if (uiState.total != null) {
                    Text(
                        text = "Найдено: ${uiState.total}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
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
                                title = "Ничего не найдено",
                                subtitle = "Попробуйте другой город или страну"
                            )
                        }
                    }

                    else -> {
                        items(
                            items = paging.items,
                            key = { it.id ?: it.hashCode().toString() }
                        ) { destination ->
                            DestinationCard(
                                destination = destination,
                                onClick = {
                                    onOpenTours(
                                        destination.id,
                                        destination.city ?: destination.name
                                    )
                                },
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

/**
 * Общий подвал списков: «Показать ещё», индикатор загрузки или подпись о конце.
 */
@Composable
fun LoadMoreFooter(
    isLoading: Boolean,
    isEndReached: Boolean,
    onLoadMore: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            isLoading -> CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.5.dp,
                color = MaterialTheme.colorScheme.primary
            )

            !isEndReached -> GotravelTonalButton(
                text = "Показать ещё",
                onClick = onLoadMore
            )

            else -> Text(
                text = "Вы посмотрели все результаты",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
