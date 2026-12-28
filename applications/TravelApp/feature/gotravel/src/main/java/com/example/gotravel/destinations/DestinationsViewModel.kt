package com.example.gotravel.destinations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.common.PagingState
import com.example.gotravel.common.rubToUsd
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DestinationsUiState(
    val query: String = "",
    /** Страны из /destinations/countries для быстрого фильтра-чипов. */
    val countries: List<String> = emptyList(),
    val selectedCountry: String? = null,
    /** Доп. фильтры поиска: город, минимальный рейтинг, максимальная цена. */
    val city: String = "",
    val minRating: String = "",
    val maxPrice: String = "",
    val appliedCity: String? = null,
    val appliedMinRating: Double? = null,
    val appliedMaxPrice: Double? = null,
    val paging: PagingState<DestinationDto> = PagingState(),
    val total: Int? = null
) {
    val hasActiveFilters: Boolean
        get() = appliedCity != null || appliedMinRating != null || appliedMaxPrice != null
}

/**
 * Направления: публичная ручка, работает без логина.
 * Поиск идёт через /destinations/search, когда введён запрос,
 * иначе — обычный список /destinations.
 */
@HiltViewModel
class DestinationsViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DestinationsUiState())
    val uiState = _uiState.asStateFlow()

    private var requestSerial = 0

    init {
        loadCountries()
        loadPage(page = 1, reset = true)
    }

    private fun loadCountries() {
        viewModelScope.launch {
            val result = repository.getCountries()
            if (result is GotravelResult.Success) {
                _uiState.update { state ->
                    state.copy(
                        countries = result.data
                            .filter { it.isNotBlank() }
                            .distinct()
                            .sorted()
                            .take(14)
                    )
                }
            }
        }
    }

    fun selectCountry(country: String?) {
        if (_uiState.value.selectedCountry == country) return
        _uiState.update { it.copy(selectedCountry = country) }
        loadPage(page = 1, reset = true)
    }

    fun onQueryChange(value: String) {
        _uiState.update { it.copy(query = value) }
    }

    fun onCityChange(value: String) = _uiState.update { it.copy(city = value.take(48)) }

    fun onMinRatingChange(value: String) = _uiState.update {
        it.copy(minRating = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(3))
    }

    fun onMaxPriceChange(value: String) = _uiState.update {
        it.copy(maxPrice = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(9))
    }

    fun applyFilters() {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                appliedCity = state.city.trim().takeIf { v -> v.isNotBlank() },
                appliedMinRating = state.minRating.replace(',', '.').toDoubleOrNull()?.coerceIn(0.0, 5.0),
                // Пользователь вводит цену в рублях; API ждёт доллары.
                appliedMaxPrice = state.maxPrice.replace(',', '.').toDoubleOrNull()?.let(::rubToUsd)
            )
        }
        loadPage(page = 1, reset = true)
    }

    fun clearFilters() {
        _uiState.update {
            it.copy(
                city = "",
                minRating = "",
                maxPrice = "",
                appliedCity = null,
                appliedMinRating = null,
                appliedMaxPrice = null
            )
        }
        loadPage(page = 1, reset = true)
    }

    fun search() = loadPage(page = 1, reset = true)

    fun retry() = loadPage(page = 1, reset = true)

    fun loadMore() {
        val paging = _uiState.value.paging
        if (paging.isLoading || paging.isEndReached) return
        loadPage(page = paging.page, reset = false)
    }

    private fun loadPage(page: Int, reset: Boolean) {
        val serial = ++requestSerial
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
                val result = repository.getDestinations(
                    page = page,
                    query = state.query,
                    country = state.selectedCountry,
                    city = state.appliedCity,
                    minRating = state.appliedMinRating,
                    maxPrice = state.appliedMaxPrice
                )
            ) {
                is GotravelResult.Success -> {
                    if (serial != requestSerial) return@launch
                    val pageData = result.data
                    _uiState.update { state ->
                        val merged = if (reset) pageData.items else state.paging.items + pageData.items
                        state.copy(
                            total = pageData.total,
                            paging = PagingState(
                                items = merged,
                                page = page + 1,
                                isLoading = false,
                                isEndReached = pageData.items.isEmpty() ||
                                    (pageData.totalPages?.let { page >= it } == true)
                            )
                        )
                    }
                }

                is GotravelResult.Failure -> {
                    if (serial != requestSerial) return@launch
                    _uiState.update { state ->
                        state.copy(
                            paging = state.paging.copy(isLoading = false, error = result.message)
                        )
                    }
                }
            }
        }
    }
}
