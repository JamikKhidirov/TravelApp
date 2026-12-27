package com.example.gotravel.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.EventDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EventsUiState(
    val isLoading: Boolean = true,
    val events: List<EventDto> = emptyList(),
    val error: String? = null,
    /** Фильтр по агрегату: destination | tour | ticket | voucher | ... */
    val aggregate: String? = null,
    /** Фильтр по конкретной сущности (aggregate_id). */
    val aggregateId: String = "",
    val appliedAggregateId: String? = null,
    val limit: Int = 50,
    val expandedId: String? = null
)

/**
 * Лента событий каталога: GET /api/v1/events.
 * Поддерживает фильтры aggregate, aggregate_id и limit (1..200).
 */
@HiltViewModel
class EventsViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EventsUiState())
    val uiState = _uiState.asStateFlow()

    private var requestSerial = 0

    init {
        load()
    }

    fun refresh() = load()

    fun retry() = load()

    fun selectAggregate(aggregate: String?) {
        if (_uiState.value.aggregate == aggregate) return
        _uiState.update { it.copy(aggregate = aggregate) }
        load()
    }

    fun onAggregateIdChange(value: String) {
        _uiState.update { it.copy(aggregateId = value.take(64)) }
    }

    fun selectLimit(limit: Int) {
        if (_uiState.value.limit == limit) return
        _uiState.update { it.copy(limit = limit) }
        load()
    }

    fun applyFilter() {
        _uiState.update {
            it.copy(appliedAggregateId = it.aggregateId.trim().takeIf { value -> value.isNotBlank() })
        }
        load()
    }

    fun clearAggregateId() {
        _uiState.update { it.copy(aggregateId = "", appliedAggregateId = null) }
        load()
    }

    fun toggleExpanded(id: String?) {
        _uiState.update { state ->
            state.copy(expandedId = if (state.expandedId == id) null else id)
        }
    }

    private fun load() {
        val serial = ++requestSerial
        val state = _uiState.value
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = repository.getEvents(
                aggregate = state.aggregate,
                aggregateId = state.appliedAggregateId,
                limit = state.limit
            )
            if (serial != requestSerial) return@launch
            when (result) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(isLoading = false, events = result.data, error = null)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
            }
        }
    }
}
