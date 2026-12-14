package com.example.gotravel.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.LoginRequiredState
import com.example.gotravel.components.OrderCard
import com.example.gotravel.destinations.LoadMoreFooter

/**
 * Список заказов + отмена ожидающих.
 */
@Composable
fun OrdersScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    viewModel: OrdersViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val paging = uiState.paging

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        topBar = { GotravelTopBar(title = "Мои заказы", onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->

        when {
            !uiState.isAuthorized -> LoginRequiredState(onLoginClick = onLoginClick)

            paging.isLoading && paging.items.isEmpty() -> GotravelListSkeleton(rows = 4)

            paging.error != null && paging.items.isEmpty() -> ErrorState(
                message = paging.error!!,
                onRetry = viewModel::retry
            )

            paging.isEmpty -> EmptyState(
                title = "Заказов нет",
                subtitle = "Оформите первый заказ в корзине"
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(paging.items, key = { it.id ?: it.hashCode().toString() }) { order ->
                    OrderCard(
                        order = order,
                        onCancel = { order.id?.let(viewModel::cancel) }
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
