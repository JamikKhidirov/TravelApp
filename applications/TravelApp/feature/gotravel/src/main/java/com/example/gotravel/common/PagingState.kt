package com.example.gotravel.common

/**
 * Состояние постраничного списка. Одинаково для направлений, туров,
 * билетов и заказов, поэтому вынесено в один generic-класс.
 *
 * @param page номер СЛЕДУЮЩЕЙ страницы, которую нужно запросить
 * @param isEndReached сервер вернул пустую страницу — дальше грузить нечего
 */
data class PagingState<T>(
    val items: List<T> = emptyList(),
    val page: Int = 1,
    val isLoading: Boolean = false,
    val isEndReached: Boolean = false,
    val error: String? = null
) {
    val isEmpty: Boolean get() = items.isEmpty() && !isLoading && error == null
}
