package com.example.gotravel.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.common.PagingState
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OrdersUiState(
    val isAuthorized: Boolean = false,
    val paging: PagingState<OrderDto> = PagingState(),
    val cancellingId: String? = null,
    val message: String? = null
)

/**
 * Заказы пользователя с постраничной подгрузкой.
 *
 * Отмена доступна только для status = pending; после успешного вызова
 * локально помечаем заказ отменённым, чтобы не дёргать список заново.
 */
@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OrdersUiState(isAuthorized = repository.isAuthorized)
    )
    val uiState = _uiState.asStateFlow()

    init {
        loadPage(page = 1, reset = true)
    }

    fun refresh() = loadPage(page = 1, reset = true)

    /** Подхватывает изменение авторизации при возврате на экран. */
    fun syncAuth() {
        if (repository.isAuthorized != _uiState.value.isAuthorized) {
            loadPage(page = 1, reset = true)
        }
    }

    fun retry() = loadPage(page = 1, reset = true)

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    fun loadMore() {
        val paging = _uiState.value.paging
        if (paging.isLoading || paging.isEndReached) return
        loadPage(page = paging.page, reset = false)
    }

    fun cancel(orderId: String) {
        if (_uiState.value.cancellingId != null) return
        _uiState.update { it.copy(cancellingId = orderId) }

        viewModelScope.launch {
            when (val result = repository.cancelOrder(orderId)) {
                is GotravelResult.Success -> _uiState.update { state ->
                    state.copy(
                        cancellingId = null,
                        message = "Заказ отменён",
                        paging = state.paging.copy(
                            items = state.paging.items.map { order ->
                                if (order.id == orderId) {
                                    order.copy(status = "cancelled")
                                } else {
                                    order
                                }
                            }
                        )
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(cancellingId = null, message = result.message)
                }
            }
        }
    }

    private fun loadPage(page: Int, reset: Boolean) {
        val isAuthorized = repository.isAuthorized
        _uiState.update {
            it.copy(
                isAuthorized = isAuthorized,
                paging = it.paging.copy(
                    isLoading = isAuthorized,
                    error = null,
                    items = if (reset) emptyList() else it.paging.items
                )
            )
        }
        if (!isAuthorized) return

        viewModelScope.launch {
            when (val result = repository.getOrders(page)) {
                is GotravelResult.Success -> {
                    val pageData = result.data
                    _uiState.update { state ->
                        state.copy(
                            paging = PagingState(
                                items = if (reset) {
                                    pageData.items
                                } else {
                                    state.paging.items + pageData.items
                                },
                                page = page + 1,
                                isLoading = false,
                                isEndReached = pageData.items.isEmpty() ||
                                    (pageData.totalPages?.let { page >= it } == true)
                            )
                        )
                    }
                }

                is GotravelResult.Failure -> _uiState.update { state ->
                    state.copy(
                        paging = state.paging.copy(isLoading = false, error = result.message)
                    )
                }
            }
        }
    }
}
