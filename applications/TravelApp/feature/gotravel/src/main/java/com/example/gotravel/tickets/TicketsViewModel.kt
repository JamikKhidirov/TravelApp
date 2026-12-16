package com.example.gotravel.tickets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.common.PagingState
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TicketsUiState(
    /** null = все виды транспорта */
    val type: String? = null,
    val query: String = "",
    val paging: PagingState<TicketDto> = PagingState(),
    val total: Int? = null
)

/**
 * Билеты: переключатель вида транспорта + поиск.
 *
 * type — это ровно то, что ждёт сервер: flight / train / bus.
 */
@HiltViewModel
class TicketsViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TicketsUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadPage(page = 1, reset = true)
    }

    fun selectType(type: String?) {
        if (_uiState.value.type == type) return
        _uiState.update { it.copy(type = type) }
        loadPage(page = 1, reset = true)
    }

    fun onQueryChange(value: String) = _uiState.update { it.copy(query = value) }

    fun search() = loadPage(page = 1, reset = true)

    fun retry() = loadPage(page = 1, reset = true)

    fun loadMore() {
        val paging = _uiState.value.paging
        if (paging.isLoading || paging.isEndReached) return
        loadPage(page = paging.page, reset = false)
    }

    private fun loadPage(page: Int, reset: Boolean) {
        _uiState.update {
            it.copy(
                paging = it.paging.copy(
                    isLoading = true,
                    error = null,
                    items = if (reset) emptyList() else it.paging.items
                )
            )
        }

        viewModelScope.launch {
            val state = _uiState.value
            when (
                val result = repository.getTickets(
                    page = page,
                    type = state.type,
                    query = state.query
                )
            ) {
                is GotravelResult.Success -> {
                    val pageData = result.data
                    _uiState.update { current ->
                        current.copy(
                            total = pageData.total,
                            paging = PagingState(
                                items = if (reset) pageData.items else current.paging.items + pageData.items,
                                page = page + 1,
                                isLoading = false,
                                isEndReached = pageData.items.isEmpty() ||
                                    (pageData.totalPages?.let { page >= it } == true)
                            )
                        )
                    }
                }

                is GotravelResult.Failure -> _uiState.update { current ->
                    current.copy(
                        paging = current.paging.copy(isLoading = false, error = result.message)
                    )
                }
            }
        }
    }
}
