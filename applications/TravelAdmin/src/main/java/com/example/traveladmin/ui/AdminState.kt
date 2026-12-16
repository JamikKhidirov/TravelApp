package com.example.traveladmin.ui

/**
 * Состояние постраничного списка, общее для пользователей и заказов.
 *
 * Админские ручки отдают страницы по 20 записей, поэтому держим текущую
 * страницу и признак конца, чтобы не дёргать сервер зря.
 */
data class ListUiState<T>(
    val items: List<T> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val page: Int = 0,
    val total: Int? = null,
    val isEndReached: Boolean = false
)
