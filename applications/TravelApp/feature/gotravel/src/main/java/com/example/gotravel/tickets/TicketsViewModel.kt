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
    /** Город отправления («Откуда»). */
    val origin: String = "",
    /** Город прибытия («Куда»). */
    val destination: String = "",
    /** Дата отправления «от» в формате ГГГГ-ММ-ДД (GET /tickets?from=...). */
    val from: String = "",
    val paging: PagingState<TicketDto> = PagingState(),
    val total: Int? = null,
    /** Активный маршрут, по которому реально выполнялся последний поиск. */
    val appliedOrigin: String? = null,
    val appliedDestination: String? = null,
    val appliedFrom: String? = null
)

/**
 * Билеты: маршрут «Откуда → Куда», вид транспорта и постраничный список рейсов.
 *
 * type — ровно то, что ждёт сервер: flight / train / bus.
 * Маршрут уходит в GET /tickets?origin=...&destination=...&type=...
 * Карточка рейса открывается на отдельном экране TicketDetailScreen.
 */
@HiltViewModel
class TicketsViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TicketsUiState())
    val uiState = _uiState.asStateFlow()

    private var initialRouteApplied = false

    init {
        loadPage(page = 1, reset = true)
    }

    /**
     * Применяет маршрут, переданный с главной («Откуда» / «Куда»),
     * один раз при первом открытии экрана.
     */
    fun applyInitialRoute(origin: String?, destination: String?) {
        if (initialRouteApplied) return
        initialRouteApplied = true
        if (origin.isNullOrBlank() && destination.isNullOrBlank()) return
        _uiState.update {
            it.copy(
                origin = origin.orEmpty().trim().take(MAX_CITY_LENGTH),
                destination = destination.orEmpty().trim().take(MAX_CITY_LENGTH)
            )
        }
        loadPage(page = 1, reset = true)
    }

    fun selectType(type: String?) {
        if (_uiState.value.type == type) return
        _uiState.update { it.copy(type = type) }
        loadPage(page = 1, reset = true)
    }

    fun onOriginChange(value: String) =
        _uiState.update { it.copy(origin = value.take(MAX_CITY_LENGTH)) }

    fun onDestinationChange(value: String) =
        _uiState.update { it.copy(destination = value.take(MAX_CITY_LENGTH)) }

    /** Дата «от»: оставляем только цифры и дефисы, максимум 10 символов ГГГГ-ММ-ДД. */
    fun onFromChange(value: String) =
        _uiState.update { it.copy(from = value.filter { it.isDigit() || it == '-' }.take(10)) }

    /** Меняет города местами и сразу обновляет выдачу. */
    fun swapRoute() {
        val state = _uiState.value
        if (state.origin.isBlank() && state.destination.isBlank()) return
        _uiState.update {
            it.copy(origin = state.destination, destination = state.origin)
        }
        loadPage(page = 1, reset = true)
    }

    fun clearRoute() {
        _uiState.update { it.copy(origin = "", destination = "", from = "") }
        loadPage(page = 1, reset = true)
    }

    /** Поиск по введённому маршруту (кнопка «Найти билеты» / IME Search). */
    fun search() = loadPage(page = 1, reset = true)

    fun retry() = loadPage(page = 1, reset = true)

    fun loadMore() {
        val paging = _uiState.value.paging
        if (paging.isLoading || paging.isEndReached) return
        loadPage(page = paging.page, reset = false)
    }

    private fun loadPage(page: Int, reset: Boolean) {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                appliedOrigin = state.origin.trim().takeIf { value -> value.isNotBlank() },
                appliedDestination = state.destination.trim().takeIf { value -> value.isNotBlank() },
                appliedFrom = state.from.trim().takeIf { value -> DATE_REGEX.matches(value) },
                paging = it.paging.copy(
                    isLoading = true,
                    error = null,
                    items = if (reset) emptyList() else it.paging.items
                )
            )
        }

        viewModelScope.launch {
            val current = _uiState.value
            when (
                val result = repository.getTickets(
                    page = page,
                    type = current.type,
                    origin = current.appliedOrigin,
                    destination = current.appliedDestination,
                    from = current.appliedFrom
                )
            ) {
                is GotravelResult.Success -> {
                    val pageData = result.data
                    _uiState.update { state ->
                        state.copy(
                            total = pageData.total,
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

    private companion object {
        const val MAX_CITY_LENGTH = 48
        val DATE_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")
    }
}
