package com.example.gotravel.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.CartItemDto
import com.example.network.gotravel.dto.CheckoutRequest
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Одна строка корзины = позиция + подгруженный тур.
 * Сервер в /cart отдаёт только tour_id, поэтому название и destination_id
 * берём отдельным запросом /tours/{id} — так пользователь видит, что покупает.
 */
data class CartLine(
    val item: CartItemDto,
    val tour: TourDto? = null
) {
    val price: Double get() = item.priceAtAdd ?: tour?.price ?: 0.0
    val total: Double get() = price * (item.quantity ?: 1)
    val currency: String get() = tour?.currency ?: "USD"
}

data class CartUiState(
    val isLoading: Boolean = true,
    val isAuthorized: Boolean = false,
    val lines: List<CartLine> = emptyList(),
    val error: String? = null,

    // --- форма оформления ---
    val passengerName: String = "",
    val passengerEmail: String = "",
    val passengerPhone: String = "",
    /** yyyy-MM-dd, вводится вручную или подставляется кнопкой «завтра». */
    val travelDate: String = "",
    val nights: String = "1",
    val adults: String = "1",
    val children: String = "0",

    val isCheckingOut: Boolean = false,
    val isClearing: Boolean = false,
    val checkoutError: String? = null,
    val createdOrder: OrderDto? = null
) {
    val totalPrice: Double get() = lines.sumOf { it.total }
    val currency: String get() = lines.firstOrNull()?.currency ?: "USD"
    val isEmpty: Boolean get() = lines.isEmpty()
}

/**
 * Корзина и оформление заказа.
 *
 * Поток: GET /cart -> (опционально) PUT /cart/item/{id}, DELETE /cart/item/{id}
 * -> POST /cart/checkout -> созданный заказ.
 */
@HiltViewModel
class CartViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CartUiState(isLoading = true, isAuthorized = repository.isAuthorized)
    )
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    /** Перезагрузка при возврате на экран (например, после добавления тура). */
    fun refresh() = load()

    /**
     * Вызывается при возврате на экран: подхватывает вход/выход и
     * перечитывает корзину, если она уже успела загрузиться.
     */
    fun syncAuth() {
        val state = _uiState.value
        val authorized = repository.isAuthorized
        if (authorized != state.isAuthorized) {
            load()
        } else if (authorized && !state.isLoading) {
            load()
        }
    }

    private fun load() {
        _uiState.update { it.copy(isLoading = true, error = null, isAuthorized = repository.isAuthorized) }
        if (!repository.isAuthorized) {
            _uiState.update { it.copy(isLoading = false) }
            return
        }

        viewModelScope.launch {
            when (val result = repository.getCart()) {
                is GotravelResult.Success -> {
                    val items = result.data.items.orEmpty()
                    // Подгружаем туры параллельно — их обычно 1-3 штуки.
                    val lines = items.map { item ->
                        val tour = item.tourId?.let { id ->
                            (repository.getTour(id) as? GotravelResult.Success)?.data
                        }
                        CartLine(item = item, tour = tour)
                    }
                    _uiState.update { it.copy(isLoading = false, lines = lines, error = null) }
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    fun onPassengerNameChange(value: String) = _uiState.update { it.copy(passengerName = value) }
    fun onPassengerEmailChange(value: String) = _uiState.update { it.copy(passengerEmail = value) }
    fun onPassengerPhoneChange(value: String) = _uiState.update { it.copy(passengerPhone = value) }
    fun onTravelDateChange(value: String) = _uiState.update { it.copy(travelDate = value) }
    fun onNightsChange(value: String) = _uiState.update { it.copy(nights = value.filter(Char::isDigit)) }
    fun onAdultsChange(value: String) = _uiState.update { it.copy(adults = value.filter(Char::isDigit)) }
    fun onChildrenChange(value: String) = _uiState.update { it.copy(children = value.filter(Char::isDigit)) }

    fun changeQuantity(itemId: String, currentQuantity: Int, delta: Int) {
        val newQuantity = (currentQuantity + delta).coerceAtLeast(1)
        if (newQuantity == currentQuantity) return

        // Оптимистично обновляем UI, потом подтверждаем сервером.
        _uiState.update { state ->
            state.copy(
                lines = state.lines.map { line ->
                    if (line.item.id == itemId) {
                        line.copy(item = line.item.copy(quantity = newQuantity))
                    } else {
                        line
                    }
                }
            )
        }

        viewModelScope.launch {
            val result = repository.updateCartItemQuantity(itemId, newQuantity)
            if (result is GotravelResult.Failure) {
                // Не получилось — откатываемся к серверной правде.
                _uiState.update { it.copy(error = result.message) }
                load()
            }
        }
    }

    fun remove(itemId: String) {
        _uiState.update { state ->
            state.copy(lines = state.lines.filterNot { it.item.id == itemId })
        }
        viewModelScope.launch {
            val result = repository.removeCartItem(itemId)
            if (result is GotravelResult.Failure) {
                _uiState.update { it.copy(error = result.message) }
                load()
            }
        }
    }

    /** Полностью очищает корзину на сервере (DELETE /cart). */
    fun clearCart() {
        val state = _uiState.value
        if (state.isClearing || state.isCheckingOut || state.lines.isEmpty()) return
        _uiState.update { it.copy(isClearing = true, error = null) }
        viewModelScope.launch {
            when (val result = repository.clearCart()) {
                is GotravelResult.Success -> _uiState.update {
                    it.copy(isClearing = false, lines = emptyList(), error = null)
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isClearing = false, error = result.message)
                }
            }
        }
    }

    fun consumeOrder() = _uiState.update { it.copy(createdOrder = null) }

    fun checkout() {
        val state = _uiState.value
        if (state.isCheckingOut || state.lines.isEmpty()) return

        val name = state.passengerName.trim()
        val email = state.passengerEmail.trim()
        val date = state.travelDate.trim()

        val validationError = when {
            name.isBlank() -> "Укажите имя пассажира"
            !email.contains("@") -> "Укажите корректный email"
            !DATE_REGEX.matches(date) -> "Дата поездки в формате ГГГГ-ММ-ДД"
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(checkoutError = validationError) }
            return
        }

        val firstLine = state.lines.first()
        _uiState.update { it.copy(isCheckingOut = true, checkoutError = null) }

        viewModelScope.launch {
            // destination_id обязателен для checkout. Если тур не подгрузился
            // при открытии корзины — добираем его сейчас.
            val tour = firstLine.tour ?: firstLine.item.tourId?.let { id ->
                (repository.getTour(id) as? GotravelResult.Success)?.data
            }
            val destinationId = tour?.destinationId
            val tourId = tour?.id ?: firstLine.item.tourId

            if (destinationId.isNullOrBlank() || tourId.isNullOrBlank()) {
                _uiState.update {
                    it.copy(
                        isCheckingOut = false,
                        checkoutError = "Не удалось определить тур в корзине"
                    )
                }
                return@launch
            }

            val request = CheckoutRequest(
                tourId = tourId,
                destinationId = destinationId,
                passengerName = name,
                passengerEmail = email,
                passengerPhone = state.passengerPhone.trim().takeIf { it.isNotBlank() },
                travelDate = "$date" + "T00:00:00Z",
                nights = state.nights.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                adults = state.adults.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                children = state.children.toIntOrNull()?.coerceAtLeast(0) ?: 0
            )

            when (val result = repository.checkout(request)) {
                is GotravelResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isCheckingOut = false,
                            createdOrder = result.data,
                            lines = emptyList()
                        )
                    }
                    // После оформления корзина на сервере уже пуста.
                }

                is GotravelResult.Failure -> _uiState.update {
                    it.copy(isCheckingOut = false, checkoutError = result.message)
                }
            }
        }
    }

    private companion object {
        val DATE_REGEX = Regex("""\d{4}-\d{2}-\d{2}""")
    }
}
