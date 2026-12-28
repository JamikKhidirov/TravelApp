package com.example.gotravel.tours

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.common.PagingState
import com.example.gotravel.common.rubToUsd
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ToursUiState(
    val destinationId: String? = null,
    val city: String? = null,
    val query: String = "",
    /** Показывать только туры, где ещё есть свободные места. */
    val availableOnly: Boolean = false,
    /** Поля фильтров «Цена» и «Длительность» (ввод пользователя). */
    val minPrice: String = "",
    val maxPrice: String = "",
    val minDuration: String = "",
    val maxDuration: String = "",
    /** Применённые фильтры — уходят в GET /tours/search. */
    val appliedMinPrice: Double? = null,
    val appliedMaxPrice: Double? = null,
    val appliedMinDuration: Int? = null,
    val appliedMaxDuration: Int? = null,
    /** Рекомендуемые туры (/tours/featured) — витрина над списком. */
    val featured: List<TourDto> = emptyList(),
    val paging: PagingState<TourDto> = PagingState(),
    val total: Int? = null
) {
    val hasActiveFilters: Boolean
        get() = appliedMinPrice != null || appliedMaxPrice != null ||
            appliedMinDuration != null || appliedMaxDuration != null
}

/**
 * Список туров.
 *
 * Экран один, но открывается в двух режимах:
 *  - из меню: все туры (/tours)
 *  - из направления: туры конкретного города (/tours?destination_id=...)
 *
 * destinationId приходит из роута и передаётся в [start].
 */
@HiltViewModel
class ToursViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ToursUiState())
    val uiState = _uiState.asStateFlow()

    private var startedKey: Pair<String?, String?>? = null
    private var requestSerial = 0

    init {
        loadFeatured()
    }

    private fun loadFeatured() {
        viewModelScope.launch {
            val result = repository.getFeaturedTours(limit = 8)
            if (result is GotravelResult.Success) {
                _uiState.update { it.copy(featured = result.data) }
            }
        }
    }

    fun setAvailableOnly(value: Boolean) {
        if (_uiState.value.availableOnly == value) return
        _uiState.update { it.copy(availableOnly = value) }
        loadPage(page = 1, reset = true)
    }

    fun start(destinationId: String?, city: String?) {
        val key = destinationId to city
        if (startedKey == key) return
        val isFirstStart = startedKey == null
        startedKey = key
        _uiState.update {
            it.copy(
                destinationId = destinationId,
                city = city,
                query = if (isFirstStart) it.query else ""
            )
        }
        loadPage(page = 1, reset = true)
    }

    fun onQueryChange(value: String) = _uiState.update { it.copy(query = value) }

    fun onMinPriceChange(value: String) = _uiState.update {
        it.copy(minPrice = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(9))
    }

    fun onMaxPriceChange(value: String) = _uiState.update {
        it.copy(maxPrice = value.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(9))
    }

    fun onMinDurationChange(value: String) =
        _uiState.update { it.copy(minDuration = value.filter(Char::isDigit).take(3)) }

    fun onMaxDurationChange(value: String) =
        _uiState.update { it.copy(maxDuration = value.filter(Char::isDigit).take(3)) }

    /** Применяет цену/длительность: поиск идёт через GET /tours/search. */
    fun applyFilters() {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                // Пользователь вводит цену в рублях; в API передаём доллары.
                appliedMinPrice = state.minPrice.replace(',', '.').toDoubleOrNull()?.let(::rubToUsd),
                appliedMaxPrice = state.maxPrice.replace(',', '.').toDoubleOrNull()?.let(::rubToUsd),
                appliedMinDuration = state.minDuration.toIntOrNull(),
                appliedMaxDuration = state.maxDuration.toIntOrNull()
            )
        }
        loadPage(page = 1, reset = true)
    }

    fun clearFilters() {
        _uiState.update {
            it.copy(
                minPrice = "",
                maxPrice = "",
                minDuration = "",
                maxDuration = "",
                appliedMinPrice = null,
                appliedMaxPrice = null,
                appliedMinDuration = null,
                appliedMaxDuration = null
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
            val result = repository.getTours(
                page = page,
                destinationId = state.destinationId,
                query = state.query,
                available = if (state.availableOnly) true else null,
                minPrice = state.appliedMinPrice,
                maxPrice = state.appliedMaxPrice,
                minDuration = state.appliedMinDuration,
                maxDuration = state.appliedMaxDuration
            )
            if (serial != requestSerial) return@launch
            when (result) {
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
