package com.example.gotravel.tours

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.FullScreenLoading
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.components.TourCard
import com.example.gotravel.destinations.LoadMoreFooter

/**
 * Список туров. Заголовок показывает город, если экран открыт
 * из направления.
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
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        topBar = {
            GotravelTopBar(
                title = city?.let { "Туры: $it" } ?: "Туры",
                onBack = onBack
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("Поиск тура") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.query.isNotBlank()) {
                        TextButton(onClick = viewModel::search) { Text("Найти") }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )

            when {
                paging.isLoading && paging.items.isEmpty() -> FullScreenLoading()

                paging.error != null && paging.items.isEmpty() -> ErrorState(
                    message = paging.error!!,
                    onRetry = viewModel::retry
                )

                paging.isEmpty -> EmptyState(
                    title = "Туров нет",
                    subtitle = "Попробуйте изменить запрос"
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(paging.items) { tour ->
                        TourCard(
                            tour = tour,
                            onClick = { tour.id?.let(onOpenTour) }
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
