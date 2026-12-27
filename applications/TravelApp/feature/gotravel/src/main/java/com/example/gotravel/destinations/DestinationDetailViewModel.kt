package com.example.gotravel.destinations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.CityPackagesDto
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.VoucherDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DestinationDetailUiState(
    val isLoading: Boolean = true,
    val destination: DestinationDto? = null,
    /** Туры направления: GET /tours?destination_id=... */
    val tours: List<TourDto> = emptyList(),
    /** Готовые предложения направления: GET /vouchers?destination_id=... */
    val vouchers: List<VoucherDto> = emptyList(),
    /** Билеты в город направления: GET /tickets?destination=... */
    val tickets: List<TicketDto> = emptyList(),
    /** Агрегированные пакеты города: GET /cities/{city}/packages. */
    val packages: CityPackagesDto? = null,
    val error: String? = null
)

/**
 * Детальный экран направления:
 *  - GET /destinations/{id} — карточка города/страны;
 *  - GET /tours?destination_id=... — туры направления;
 *  - GET /vouchers?destination_id=... — готовые предложения;
 *  - GET /tickets?destination=... — билеты в город (если город известен).
 */
@HiltViewModel
class DestinationDetailViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DestinationDetailUiState())
    val uiState = _uiState.asStateFlow()

    private var startedId: String? = null

    fun start(destinationId: String) {
        if (startedId == destinationId &&
            (_uiState.value.destination != null || _uiState.value.isLoading)
        ) return
        startedId = destinationId
        load(destinationId)
    }

    fun retry() {
        startedId?.let(::load)
    }

    private fun load(destinationId: String) {
        _uiState.value = DestinationDetailUiState(isLoading = true)
        viewModelScope.launch {
            when (val result = repository.getDestination(destinationId)) {
                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }

                is GotravelResult.Success -> {
                    val destination = result.data
                    _uiState.update { it.copy(isLoading = false, destination = destination) }
                    loadExtras(destination)
                }
            }
        }
    }

    private fun loadExtras(destination: DestinationDto) {
        viewModelScope.launch {
            coroutineScope {
                val toursDeferred = async {
                    repository.getTours(page = 1, destinationId = destination.id)
                }
                val vouchersDeferred = async {
                    repository.getVouchers(
                        destinationId = destination.id,
                        page = 1,
                        pageSize = 8
                    )
                }
                val cityName = destination.city?.takeIf { it.isNotBlank() }
                    ?: destination.name?.takeIf { it.isNotBlank() }
                val ticketsDeferred = async {
                    val city = cityName ?: return@async null
                    repository.getTickets(page = 1, destination = city)
                }
                val packagesDeferred = async {
                    val city = cityName ?: return@async null
                    repository.getCityPackages(city)
                }

                val packages = when (val r = packagesDeferred.await()) {
                    is GotravelResult.Success -> r.data
                    else -> null
                }
                val tours = when (val r = toursDeferred.await()) {
                    is GotravelResult.Success -> r.data.items.take(10)
                    is GotravelResult.Failure -> emptyList()
                }
                val vouchers = when (val r = vouchersDeferred.await()) {
                    is GotravelResult.Success -> r.data.items
                        .filter { it.isActive != false }
                        .take(8)

                    is GotravelResult.Failure -> emptyList()
                }
                val tickets = when (val r = ticketsDeferred.await()) {
                    is GotravelResult.Success -> r?.data?.items.orEmpty().take(8)
                    else -> emptyList()
                }

                _uiState.update {
                    it.copy(
                        tours = tours,
                        vouchers = vouchers,
                        tickets = tickets,
                        packages = packages
                    )
                }
            }
        }
    }
}
