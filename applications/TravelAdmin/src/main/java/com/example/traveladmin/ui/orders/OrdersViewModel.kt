package com.example.traveladmin.ui.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.result.GotravelResult
import com.example.traveladmin.data.AdminRepository
import com.example.traveladmin.ui.ListUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OrdersUiState(
    val list: ListUiState<OrderDto> = ListUiState(),
    val statusFilter: String? = null,
    val actionOrderId: String? = null,
    val message: String? = null,
    val error: String? = null
)

/**
 * Заказы: постраничный список, смена статуса и назначение партнёра.
 */
@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val repository: AdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrdersUiState())
    val uiState = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        refresh()
    }

    fun refresh() = load(reset = true)

    fun loadMore() {
        val list = _uiState.value.list
        if (list.isLoading || list.isEndReached) return
        load(reset = false)
    }

    private fun load(reset: Boolean) {
        loadJob?.cancel()
        val current = _uiState.value.list
        val nextPage = if (reset) 1 else current.page + 1

        loadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    list = it.list.copy(
                        isLoading = true,
                        isRefreshing = !reset,
                        error = null
                    )
                )
            }

            when (val result = repository.getOrders(nextPage)) {
                is GotravelResult.Success -> {
                    val page = result.data
                    _uiState.update { state ->
                        val merged = if (reset) page.items else state.list.items + page.items
                        val total = page.total ?: state.list.total
                        val byTotal = total != null && merged.size >= total
                        val byPages = page.totalPages?.let { nextPage >= it } ?: false
                        val end = page.items.isEmpty() || byTotal || byPages

                        state.copy(
                            list = ListUiState(
                                items = merged,
                                isLoading = false,
                                isRefreshing = false,
                                error = null,
                                page = nextPage,
                                total = total,
                                isEndReached = end
                            )
                        )
                    }
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(
                        list = it.list.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = result.message
                        )
                    )
                }
            }
        }
    }

    fun setStatusFilter(status: String?) {
        _uiState.update { it.copy(statusFilter = status) }
    }

    fun updateStatus(orderId: String, status: String) = perform(orderId) {
        repository.updateOrderStatus(orderId, status)
    }

    fun assignPartner(orderId: String, partnerId: String) = perform(orderId) {
        if (partnerId.isBlank()) {
            GotravelResult.Failure("Укажите ID партнёра")
        } else {
            repository.assignPartner(orderId, partnerId)
        }
    }

    private fun perform(orderId: String, action: suspend () -> GotravelResult<Unit>) {
        if (_uiState.value.actionOrderId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(actionOrderId = orderId, error = null) }
            when (val result = action()) {
                is GotravelResult.Success -> {
                    _uiState.update {
                        it.copy(actionOrderId = null, message = "Заказ обновлён")
                    }
                    refresh()
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(actionOrderId = null, error = result.message)
                }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun consumeError() {
        _uiState.update { it.copy(error = null) }
    }
}
