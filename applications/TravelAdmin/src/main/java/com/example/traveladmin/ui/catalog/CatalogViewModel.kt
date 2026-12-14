package com.example.traveladmin.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.VoucherDto
import com.example.network.gotravel.result.GotravelResult
import com.example.traveladmin.data.AdminRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CatalogKind(val title: String) {
    Destination("Направление"),
    Tour("Тур"),
    Voucher("Ваучер"),
    Ticket("Билет")
}

data class CatalogUiState(
    val kind: CatalogKind = CatalogKind.Destination,
    val values: Map<String, String> = emptyMap(),
    val isSubmitting: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

/**
 * Каталог: создание направлений, туров, ваучеров и билетов.
 *
 * Форма универсальная: набор полей задаётся экраном, а ViewModel хранит
 * значения в Map. Это позволяет не заводить отдельный ViewModel на каждый тип.
 */
@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val repository: AdminRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CatalogUiState())
    val uiState = _uiState.asStateFlow()

    fun setKind(kind: CatalogKind) {
        if (_uiState.value.kind == kind) return
        _uiState.update {
            it.copy(kind = kind, values = emptyMap(), error = null)
        }
    }

    fun onValueChange(key: String, value: String) {
        _uiState.update { state ->
            state.copy(values = state.values + (key to value), error = null)
        }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isSubmitting) return
        val v = state.values

        val requiredError = when (state.kind) {
            CatalogKind.Destination ->
                if (v.txt("name").isBlank()) "Укажите название направления" else null
            CatalogKind.Tour ->
                if (v.txt("title").isBlank()) "Укажите название тура" else null
            CatalogKind.Voucher ->
                if (v.txt("title").isBlank()) "Укажите название ваучера" else null
            CatalogKind.Ticket ->
                if (v.txt("originCity").isBlank() || v.txt("destinationCity").isBlank()) {
                    "Укажите город отправления и прибытия"
                } else {
                    null
                }
        }

        if (requiredError != null) {
            _uiState.update { it.copy(error = requiredError) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }

            val result = when (state.kind) {
                CatalogKind.Destination -> repository.createDestination(
                    DestinationDto(
                        name = v.txt("name"),
                        country = v.opt("country"),
                        city = v.opt("city"),
                        description = v.opt("description"),
                        imageUrl = v.opt("imageUrl"),
                        priceFrom = v.dbl("priceFrom"),
                        currency = v.opt("currency")
                    )
                )

                CatalogKind.Tour -> repository.createTour(
                    TourDto(
                        destinationId = v.opt("destinationId"),
                        title = v.txt("title"),
                        description = v.opt("description"),
                        price = v.dbl("price"),
                        currency = v.opt("currency"),
                        durationDays = v.int("durationDays"),
                        startDate = v.opt("startDate"),
                        endDate = v.opt("endDate"),
                        imageUrl = v.opt("imageUrl"),
                        available = true
                    )
                )

                CatalogKind.Voucher -> repository.createVoucher(
                    VoucherDto(
                        title = v.txt("title"),
                        description = v.opt("description"),
                        destinationId = v.opt("destinationId"),
                        price = v.dbl("price"),
                        currency = v.opt("currency"),
                        durationNights = v.int("durationNights"),
                        includesFlight = v.bool("includesFlight"),
                        includesHotel = v.bool("includesHotel"),
                        includesMeal = v.bool("includesMeal"),
                        imageUrl = v.opt("imageUrl"),
                        isActive = true
                    )
                )

                CatalogKind.Ticket -> repository.createTicket(
                    TicketDto(
                        type = v.opt("type") ?: "flight",
                        provider = v.opt("provider"),
                        originCity = v.txt("originCity"),
                        originCountry = v.opt("originCountry"),
                        destinationCity = v.txt("destinationCity"),
                        destinationCountry = v.opt("destinationCountry"),
                        departureAt = v.opt("departureAt"),
                        arrivalAt = v.opt("arrivalAt"),
                        price = v.dbl("price"),
                        currency = v.opt("currency"),
                        carrier = v.opt("carrier"),
                        number = v.opt("number"),
                        travelClass = v.opt("travelClass"),
                        availableSeats = v.int("availableSeats")
                    )
                )
            }

            when (result) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        message = "Запись создана",
                        values = emptyMap()
                    )
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isSubmitting = false, error = result.message)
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

private fun Map<String, String>.txt(key: String): String =
    this[key]?.trim().orEmpty()

private fun Map<String, String>.opt(key: String): String? =
    this[key]?.trim()?.takeIf { it.isNotBlank() }

private fun Map<String, String>.dbl(key: String): Double? =
    this[key]?.trim()?.replace(',', '.')?.toDoubleOrNull()

private fun Map<String, String>.int(key: String): Int? =
    this[key]?.trim()?.toIntOrNull()

private fun Map<String, String>.bool(key: String): Boolean? =
    when (this[key]?.trim()?.lowercase()) {
        "true", "да", "1", "yes" -> true
        "false", "нет", "0", "no" -> false
        else -> null
    }
