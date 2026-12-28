package com.example.gotravel.destinations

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.gotravel.common.GotravelTonalButton
import com.example.gotravel.common.ShimmerCard
import com.example.gotravel.components.DestinationCard

/**
 * Направления (города и страны): поиск и фильтр по странам закреплены над
 * списком, тап по карточке открывает детальную страницу направления.
 */
@Composable
fun DestinationsScreen(
    onBack: () -> Unit,
    onOpenDestination: (destinationId: String, city: String?) -> Unit,
    viewModel: DestinationsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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
                title = "Направления",
                subtitle = "Города и страны для путешествий",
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
                    placeholder = "Город или страна",
                    onSearch = viewModel::search
                )
                if (uiState.countries.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GotravelFilterChip(
                            text = "Все страны",
                            selected = uiState.selectedCountry == null,
                            onClick = { viewModel.selectCountry(null) }
                        )
                        uiState.countries.forEach { country ->
                            GotravelFilterChip(
                                text = GotravelText.countryRu(country) ?: country,
                                selected = uiState.selectedCountry == country,
                                onClick = {
                                    viewModel.selectCountry(
                                        if (uiState.selectedCountry == country) null else country
                                    )
                                }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GotravelFilterChip(
                        text = if (uiState.hasActiveFilters) "Фильтры · активны" else "Город, рейтинг, цена",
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
                        GotravelTextField(
                            value = uiState.city,
                            onValueChange = viewModel::onCityChange,
                            label = "Город",
                            placeholder = "Например, Париж",
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GotravelTextField(
                                value = uiState.minRating,
                                onValueChange = viewModel::onMinRatingChange,
                                label = "Рейтинг от (0–5)",
                                placeholder = "4.5",
                                modifier = Modifier.weight(1f)
                            )
                            GotravelTextField(
                                value = uiState.maxPrice,
                                onValueChange = viewModel::onMaxPriceChange,
                                label = "Цена до, ₽",
                                placeholder = "100 000",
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
                        text = "Найдено: ${uiState.total}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                    )
                }
            }

            LazyColumn(
                state = listState,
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
                                    destination.id?.let { id ->
                                        onOpenDestination(
                                            id,
                                            destination.city ?: destination.name
                                        )
                                    }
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
