package com.example.gotravel.vouchers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.DestinationDto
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

data class VoucherDetailUiState(
    val isLoading: Boolean = true,
    val voucher: VoucherDto? = null,
    val destination: DestinationDto? = null,
    /** Туры этого направления (GET /tours?destination_id=...). */
    val tours: List<TourDto> = emptyList(),
    /** Другие готовые предложения направления (GET /vouchers?destination_id=...). */
    val otherVouchers: List<VoucherDto> = emptyList(),
    val error: String? = null
)

/**
 * Экран готового предложения (ваучера):
 *  - GET /vouchers/{id} — само предложение;
 *  - GET /destinations/{id} — направление пакета;
 *  - GET /tours?destination_id=... — туры этого направления;
 *  - GET /vouchers?destination_id=... — другие пакеты направления.
 */
@HiltViewModel
class VoucherDetailViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(VoucherDetailUiState())
    val uiState = _uiState.asStateFlow()

    private var startedId: String? = null

    fun start(voucherId: String) {
        if (startedId == voucherId && (_uiState.value.voucher != null || _uiState.value.isLoading)) return
        startedId = voucherId
        load(voucherId)
    }

    fun retry() {
        startedId?.let(::load)
    }

    private fun load(voucherId: String) {
        _uiState.value = VoucherDetailUiState(isLoading = true)
        viewModelScope.launch {
            when (val result = repository.getVoucher(voucherId)) {
                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }

                is GotravelResult.Success -> {
                    val voucher = result.data
                    _uiState.update { it.copy(isLoading = false, voucher = voucher) }
                    loadExtras(voucher)
                }
            }
        }
    }

    private fun loadExtras(voucher: VoucherDto) {
        val destinationId = voucher.destinationId?.takeIf { it.isNotBlank() } ?: return
        viewModelScope.launch {
            coroutineScope {
                val destinationDeferred = async { repository.getDestination(destinationId) }
                val toursDeferred = async { repository.getTours(page = 1, destinationId = destinationId) }
                val vouchersDeferred = async {
                    repository.getVouchers(destinationId = destinationId, page = 1, pageSize = 10)
                }

                val destination = when (val r = destinationDeferred.await()) {
                    is GotravelResult.Success -> r.data
                    is GotravelResult.Failure -> null
                }
                val tours = when (val r = toursDeferred.await()) {
                    is GotravelResult.Success -> r.data.items.take(8)
                    is GotravelResult.Failure -> emptyList()
                }
                val otherVouchers = when (val r = vouchersDeferred.await()) {
                    is GotravelResult.Success -> r.data.items
                        .filter { it.id != voucher.id && it.isActive != false }
                        .take(8)

                    is GotravelResult.Failure -> emptyList()
                }

                _uiState.update {
                    it.copy(
                        destination = destination,
                        tours = tours,
                        otherVouchers = otherVouchers
                    )
                }
            }
        }
    }
}
