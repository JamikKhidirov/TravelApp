package com.example.gotravel.tours

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelSearchField
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.ShimmerCard
import com.example.gotravel.components.TourCard
import com.example.gotravel.destinations.LoadMoreFooter

/**
 * Список туров. Если экран открыт из направления — в заголовке город,
 * поиск закреплён над списком.
 */
@Composable
fun ToursScreen(
    destinationId: String?,
    city: String?,
    onBack: () -> Unit,
    onOpenTour: (tourId: String) -> Unit,
    viewModel: ToursViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(destinationId, city) {
        viewModel.start(destinationId, city)
    }

    val paging = uiState.paging

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GotravelTopBar(
                title = city?.takeIf { it.isNotBlank() }?.let { "Туры · $it" } ?: "Туры",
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
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
            ) {
                GotravelSearchField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = if (city.isNullOrBlank()) "Поиск тура" else "Поиск среди туров города",
                    onSearch = viewModel::search
                )
                if (uiState.total != null) {
                    Text(
                        text = "Найдено туров: ${uiState.total}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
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
                            ShimmerCard(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                imageSize = 104
                            )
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
                                title = "Туров нет",
                                subtitle = if (city.isNullOrBlank()) {
                                    "Попробуйте изменить запрос"
                                } else {
                                    "В этом направлении пока нет туров — попробуйте другой город"
                                }
                            )
                        }
                    }

                    else -> {
                        items(
                            items = paging.items,
                            key = { it.id ?: it.hashCode().toString() }
                        ) { tour ->
                            TourCard(
                                tour = tour,
                                onClick = { tour.id?.let(onOpenTour) },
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
