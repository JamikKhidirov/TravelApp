package com.example.gotravel.tours

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelFilterChip
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelOutlineButton
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelSearchField
import com.example.gotravel.common.GotravelText
import com.example.gotravel.common.GotravelTextField
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.GotravelTabBottomPadding
import com.example.gotravel.common.SectionHeader
import com.example.gotravel.common.ShimmerCard
import com.example.gotravel.components.FeaturedTourCard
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
    var filtersOpen by rememberSaveable { mutableStateOf(false) }

    val listState = rememberLazyListState()
    listState.GotravelHideBarsOnScroll()
    val collapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GotravelTopBar(
                title = GotravelText.cityRu(city?.takeIf { it.isNotBlank() })?.let { "Туры · $it" } ?: "Туры",
                subtitle = "Туры на любой вкус и бюджет",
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
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
            ) {
                GotravelSearchField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = if (city.isNullOrBlank()) "Поиск тура" else "Поиск среди туров города",
                    onSearch = viewModel::search
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GotravelFilterChip(
                        text = "Все туры",
                        selected = !uiState.availableOnly,
                        onClick = { viewModel.setAvailableOnly(false) }
                    )
                    GotravelFilterChip(
                        text = "Только доступные",
                        selected = uiState.availableOnly,
                        onClick = { viewModel.setAvailableOnly(true) },
                        leadingIcon = Icons.Outlined.CheckCircle
                    )
                    GotravelFilterChip(
                        text = if (uiState.hasActiveFilters) "Фильтры · активны" else "Цена и длительность",
                        selected = filtersOpen || uiState.hasActiveFilters,
                        onClick = { filtersOpen = !filtersOpen },
                        leadingIcon = Icons.Outlined.Tune
                    )
                }
                AnimatedVisibility(
                    visible = filtersOpen,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GotravelTextField(
                                value = uiState.minPrice,
                                onValueChange = viewModel::onMinPriceChange,
                                label = "Цена от, ₽",
                                placeholder = "0",
                                modifier = Modifier.weight(1f)
                            )
                            GotravelTextField(
                                value = uiState.maxPrice,
                                onValueChange = viewModel::onMaxPriceChange,
                                label = "Цена до, ₽",
                                placeholder = "50 000",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GotravelTextField(
                                value = uiState.minDuration,
                                onValueChange = viewModel::onMinDurationChange,
                                label = "Дней от",
                                placeholder = "1",
                                modifier = Modifier.weight(1f)
                            )
                            GotravelTextField(
                                value = uiState.maxDuration,
                                onValueChange = viewModel::onMaxDurationChange,
                                label = "Дней до",
                                placeholder = "14",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GotravelOutlineButton(
                                text = "Сбросить",
                                onClick = {
                                    filtersOpen = false
                                    viewModel.clearFilters()
                                },
                                enabled = uiState.hasActiveFilters,
                                modifier = Modifier.weight(1f)
                            )
                            GotravelPrimaryButton(
                                text = "Применить",
                                onClick = {
                                    filtersOpen = false
                                    viewModel.applyFilters()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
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
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = GotravelTabBottomPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Витрина «Рекомендуем» — только на общем списке без поиска и фильтров.
                val showFeatured = destinationId.isNullOrBlank() &&
                    uiState.query.isBlank() &&
                    !uiState.availableOnly &&
                    !uiState.hasActiveFilters &&
                    uiState.featured.isNotEmpty()
                if (showFeatured) {
                    item(key = "featured_header") {
                        SectionHeader(
                            title = "Рекомендуем",
                            subtitle = "Выбор путешественников GoTravel"
                        )
                    }
                    item(key = "featured_row") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.featured,
                                key = { "featured_${it.id ?: it.hashCode()}" }
                            ) { tour ->
                                FeaturedTourCard(
                                    tour = tour,
                                    onClick = { tour.id?.let(onOpenTour) }
                                )
                            }
                        }
                    }
                    item(key = "all_header") {
                        Text(
                            text = "Все туры",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(
                                start = 20.dp,
                                end = 20.dp,
                                top = 10.dp,
                                bottom = 2.dp
                            )
                        )
                    }
                }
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
