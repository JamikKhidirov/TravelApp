package com.example.gotravel.tickets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TicketDetailUiState(
    val isLoading: Boolean = true,
    val ticket: TicketDto? = null,
    /** Другие рейсы по этому же маршруту или того же типа. */
    val related: List<TicketDto> = emptyList(),
    val error: String? = null
)

/**
 * Детальный экран билета:
 *  - GET /tickets/{id} — полная карточка рейса;
 *  - GET /tickets?type=&origin=&destination= — другие рейсы этого маршрута,
 *    если по маршруту пусто, показываем другие рейсы того же типа.
 */
@HiltViewModel
class TicketDetailViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TicketDetailUiState())
    val uiState = _uiState.asStateFlow()

    private var startedId: String? = null

    fun start(ticketId: String) {
        if (startedId == ticketId && (_uiState.value.ticket != null || _uiState.value.isLoading)) return
        startedId = ticketId
        load(ticketId)
    }

    fun retry() {
        startedId?.let(::load)
    }

    private fun load(ticketId: String) {
        _uiState.value = TicketDetailUiState(isLoading = true)
        viewModelScope.launch {
            when (val result = repository.getTicket(ticketId)) {
                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }

                is GotravelResult.Success -> {
                    val ticket = result.data
                    _uiState.update { it.copy(isLoading = false, ticket = ticket) }
                    loadRelated(ticket)
                }
            }
        }
    }

    private fun loadRelated(ticket: TicketDto) {
        viewModelScope.launch {
            val hasRoute = !ticket.originCity.isNullOrBlank() || !ticket.destinationCity.isNullOrBlank()
            if (hasRoute) {
                val routeResult = repository.getTickets(
                    page = 1,
                    type = ticket.type,
                    origin = ticket.originCity,
                    destination = ticket.destinationCity
                )
                val routeItems = when (routeResult) {
                    is GotravelResult.Success -> routeResult.data.items
                    is GotravelResult.Failure -> emptyList()
                }
                val filtered = routeItems.filter { it.id != ticket.id }.take(8)
                if (filtered.isNotEmpty()) {
                    _uiState.update { it.copy(related = filtered) }
                    return@launch
                }
            }

            when (val fallback = repository.getTickets(page = 1, type = ticket.type)) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(related = fallback.data.items.filter { item -> item.id != ticket.id }.take(8))
                }

                is GotravelResult.Failure -> Unit
            }
        }
    }
}
