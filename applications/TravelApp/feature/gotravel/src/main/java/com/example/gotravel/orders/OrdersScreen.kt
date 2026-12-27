package com.example.gotravel.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.LoginRequiredState
import com.example.gotravel.components.OrderCard
import com.example.gotravel.destinations.LoadMoreFooter

/**
 * Список заказов пользователя: оплата и отмена ожидающих заказов.
 */
@Composable
fun OrdersScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    onOpenOrder: (String) -> Unit = {},
    viewModel: OrdersViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val paging = uiState.paging
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.syncAuth() }

    val listState = rememberLazyListState()
    listState.GotravelHideBarsOnScroll()
    val collapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GotravelTopBar(
                title = "Мои заказы",
                subtitle = "Статусы, оплата и отмена",
                collapsed = collapsed,
                onBack = onBack
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                !uiState.isAuthorized -> LoginRequiredState(onLoginClick = onLoginClick)

                paging.isLoading && paging.items.isEmpty() -> GotravelListSkeleton(rows = 4)

                paging.error != null && paging.items.isEmpty() -> ErrorState(
                    message = paging.error!!,
                    onRetry = viewModel::retry
                )

                paging.isEmpty -> EmptyState(
                    title = "Заказов пока нет",
                    subtitle = "Оформите первый заказ в корзине — он появится здесь"
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = paging.items,
                        key = { it.id ?: it.hashCode().toString() }
                    ) { order ->
                        OrderCard(
                            order = order,
                            onOpen = { order.id?.let(onOpenOrder) },
                            onCancel = { order.id?.let(viewModel::cancel) },
                            isCancelling = uiState.cancellingId == order.id,
                            onPay = { viewModel.pay(order) },
                            isPaying = uiState.payingId == order.id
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
