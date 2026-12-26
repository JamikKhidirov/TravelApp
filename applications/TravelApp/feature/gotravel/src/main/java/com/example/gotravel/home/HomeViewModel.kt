package com.example.gotravel.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.VoucherDto
import com.example.network.gotravel.result.GotravelPage
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val destinations: List<DestinationDto> = emptyList(),
    /** Топ направлений по рейтингу (/destinations/top). */
    val topDestinations: List<DestinationDto> = emptyList(),
    val tours: List<TourDto> = emptyList(),
    /** Рекомендуемые туры (/tours/featured). */
    val featuredTours: List<TourDto> = emptyList(),
    /** Готовые предложения (/vouchers). */
    val vouchers: List<VoucherDto> = emptyList(),
    val tickets: List<TicketDto> = emptyList(),
    val error: String? = null,
    val isAuthorized: Boolean = false
)

/**
 * Главная лента GoTravel.
 *
 * Грузим публичные витрины параллельно:
 *  - направления (/destinations) и топ направлений (/destinations/top);
 *  - туры (/tours) и рекомендуемые туры (/tours/featured);
 *  - готовые предложения (/vouchers);
 *  - билеты (/tickets).
 *
 * Если одна витрина упала — остальные всё равно показываем, а ошибку
 * выводим отдельной плашкой.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    init {
        refresh()
    }

    /** Обновляет только признак авторизации при возврате на экран. */
    fun syncAuth() {
        val isAuthorized = repository.isAuthorized
        if (_uiState.value.isAuthorized != isAuthorized) {
            _uiState.update { it.copy(isAuthorized = isAuthorized) }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null,
                    isAuthorized = repository.isAuthorized
                )
            }

            coroutineScope {
                val destinationsDeferred = async { repository.getDestinations(page = 1) }
                val topDestinationsDeferred = async { repository.getTopDestinations(limit = 10) }
                val toursDeferred = async { repository.getTours(page = 1) }
                val featuredToursDeferred = async { repository.getFeaturedTours(limit = 8) }
                val vouchersDeferred = async { repository.getVouchers(page = 1, pageSize = 6) }
                val ticketsDeferred = async { repository.getTickets(page = 1) }

                val destinationsResult = destinationsDeferred.await()
                val topDestinationsResult = topDestinationsDeferred.await()
                val toursResult = toursDeferred.await()
                val featuredToursResult = featuredToursDeferred.await()
                val vouchersResult = vouchersDeferred.await()
                val ticketsResult = ticketsDeferred.await()

                val error = listOf(
                    destinationsResult,
                    toursResult,
                    ticketsResult
                ).mapNotNull { (it as? GotravelResult.Failure)?.message }
                    .firstOrNull()

                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        destinations = destinationsResult.itemsOrEmpty().take(10),
                        topDestinations = topDestinationsResult.dataOrNull().orEmpty().take(10),
                        tours = toursResult.itemsOrEmpty().take(6),
                        featuredTours = featuredToursResult.dataOrNull().orEmpty().take(8),
                        vouchers = vouchersResult.itemsOrEmpty()
                            .filter { it.isActive != false }
                            .take(6),
                        tickets = ticketsResult.itemsOrEmpty().take(8),
                        error = error,
                        isAuthorized = repository.isAuthorized
                    )
                }
            }
        }
    }
}

private fun <T> GotravelResult<T>.dataOrNull(): T? = when (this) {
    is GotravelResult.Success -> data
    is GotravelResult.Failure -> null
}

private fun <T> GotravelResult<GotravelPage<T>>.itemsOrEmpty(): List<T> = when (this) {
    is GotravelResult.Success -> data.items
    is GotravelResult.Failure -> emptyList()
}
