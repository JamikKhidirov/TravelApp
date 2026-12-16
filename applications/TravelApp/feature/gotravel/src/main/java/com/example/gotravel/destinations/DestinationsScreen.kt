package com.example.gotravel.destinations

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.ShimmerCard
import com.example.gotravel.components.DestinationCard

/**
 * Направления (города/страны).
 *
 * Поиск закреплён в sticky header — он остаётся на экране при скролле,
 * как в современных каталогах. Тап по карточке открывает туры города.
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
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        topBar = { GotravelTopBar(title = "Направления", onBack = onBack) }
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
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.query,
                            onValueChange = viewModel::onQueryChange,
                            placeholder = { Text("Город или страна") },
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
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (uiState.total != null) {
                            Text(
                                text = "Найдено: ${uiState.total}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 6.dp, start = 4.dp)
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
                            title = "Ничего не найдено",
                            subtitle = "Попробуйте другой город или страну"
                        )
                    }
                }

                else -> {
                    items(paging.items) { destination ->
                        DestinationCard(
                            destination = destination,
                            onClick = {
                                onOpenTours(destination.id, destination.city ?: destination.name)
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

/**
 * Общий подвал списков: «Показать ещё» + индикатор.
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
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            isLoading -> CircularProgressIndicator(strokeWidth = 2.dp)
            !isEndReached -> TextButton(onClick = onLoadMore) {
                Text("Показать ещё")
            }
            else -> Text(
                text = "Это все результаты",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
