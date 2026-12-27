package com.example.gotravel.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gotravel.data.GotravelRepository
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.dto.PaymentDto
import com.example.network.gotravel.result.GotravelResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OrderDetailUiState(
    val isLoading: Boolean = true,
    val order: OrderDto? = null,
    val payments: List<PaymentDto> = emptyList(),
    val error: String? = null,
    val busyAction: String? = null,
    val message: String? = null,
    val provider: String = "stripe"
)

/**
 * Детали заказа: GET /orders/{id}, список платежей, оплата
 * (POST /payments → confirm → статус paid), отмена и смена статуса.
 */
@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val repository: GotravelRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrderDetailUiState())
    val uiState = _uiState.asStateFlow()

    private var startedOrderId: String? = null

    fun start(orderId: String) {
        if (startedOrderId == orderId && (_uiState.value.order != null || _uiState.value.isLoading)) return
        startedOrderId = orderId
        load(orderId, initial = true)
    }

    fun retry() {
        startedOrderId?.let { load(it, initial = _uiState.value.order == null) }
    }

    fun refresh() {
        startedOrderId?.let { load(it, initial = false) }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    fun selectProvider(provider: String) = _uiState.update { it.copy(provider = provider) }

    private fun load(orderId: String, initial: Boolean) {
        _uiState.update {
            it.copy(
                isLoading = initial,
                error = if (initial) null else it.error
            )
        }
        viewModelScope.launch {
            coroutineScope {
                val orderDeferred = async { repository.getOrder(orderId) }
                val paymentsDeferred = async { repository.getPaymentsByOrder(orderId) }
                val order = orderDeferred.await()
                val payments = paymentsDeferred.await()

                when (order) {
                    is GotravelResult.Success -> _uiState.update {
                        it.copy(
                            isLoading = false,
                            order = order.data,
                            payments = (payments as? GotravelResult.Success)?.data.orEmpty(),
                            error = (payments as? GotravelResult.Failure)?.message
                        )
                    }

                    is GotravelResult.Failure -> _uiState.update {
                        it.copy(isLoading = false, error = order.message)
                    }
                }
            }
        }
    }

    /** Полный цикл оплаты: POST /payments → POST /payments/{id}/confirm → статус paid. */
    fun pay() {
        val state = _uiState.value
        val order = state.order ?: return
        val orderId = order.id ?: return
        val amount = order.totalPrice ?: return
        if (state.busyAction != null) return
        if (order.status != "pending") return

        _uiState.update { it.copy(busyAction = "pay") }
        viewModelScope.launch {
            val payment = repository.createPayment(
                orderId = orderId,
                amount = amount,
                currency = order.currency?.takeIf { it.isNotBlank() } ?: "USD",
                provider = state.provider
            )
            when (payment) {
                is GotravelResult.Failure -> fail(payment.message)
                is GotravelResult.Success -> {
                    val paymentId = payment.data.id
                    if (paymentId.isNullOrBlank()) {
                        fail("Платёж создан без id")
                        return@launch
                    }
                    when (val confirm = repository.confirmPayment(paymentId)) {
                        is GotravelResult.Failure -> fail(confirm.message)
                        is GotravelResult.Success -> {
                            when (val status = repository.updateOrderStatus(orderId, "paid")) {
                                is GotravelResult.Failure -> fail(status.message)
                                is GotravelResult.Success -> {
                                    _uiState.update {
                                        it.copy(busyAction = null, message = "Заказ оплачен")
                                    }
                                    load(orderId, initial = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun cancel() {
        val orderId = _uiState.value.order?.id ?: return
        if (_uiState.value.busyAction != null) return
        _uiState.update { it.copy(busyAction = "cancel") }
        viewModelScope.launch {
            when (val result = repository.cancelOrder(orderId)) {
                is GotravelResult.Success -> {
                    _uiState.update { it.copy(busyAction = null, message = "Заказ отменён") }
                    load(orderId, initial = false)
                }

                is GotravelResult.Failure -> fail(result.message)
            }
        }
    }

    fun updateStatus(status: String) {
        val orderId = _uiState.value.order?.id ?: return
        if (_uiState.value.busyAction != null) return
        _uiState.update { it.copy(busyAction = "status:$status") }
        viewModelScope.launch {
            when (val result = repository.updateOrderStatus(orderId, status)) {
                is GotravelResult.Success -> {
                    _uiState.update { it.copy(busyAction = null, message = "Статус изменён: $status") }
                    load(orderId, initial = false)
                }

                is GotravelResult.Failure -> fail(result.message)
            }
        }
    }

    /** Создать платёж без подтверждения — чтобы увидеть его в списке платежей. */
    fun createPaymentOnly() {
        val state = _uiState.value
        val order = state.order ?: return
        val orderId = order.id ?: return
        val amount = order.totalPrice ?: return
        if (state.busyAction != null) return
        _uiState.update { it.copy(busyAction = "create-payment") }
        viewModelScope.launch {
            when (
                val result = repository.createPayment(
                    orderId = orderId,
                    amount = amount,
                    currency = order.currency?.takeIf { it.isNotBlank() } ?: "USD",
                    provider = state.provider
                )
            ) {
                is GotravelResult.Success -> {
                    _uiState.update {
                        it.copy(busyAction = null, message = "Платёж создан: ${result.data.id?.take(8)}")
                    }
                    load(orderId, initial = false)
                }

                is GotravelResult.Failure -> fail(result.message)
            }
        }
    }

    fun confirmPayment(paymentId: String) {
        if (_uiState.value.busyAction != null) return
        val orderId = _uiState.value.order?.id
        _uiState.update { it.copy(busyAction = "confirm-payment:$paymentId") }
        viewModelScope.launch {
            when (val result = repository.confirmPayment(paymentId)) {
                is GotravelResult.Success -> {
                    _uiState.update { it.copy(busyAction = null, message = "Платёж подтверждён") }
                    orderId?.let { load(it, initial = false) }
                }

                is GotravelResult.Failure -> fail(result.message)
            }
        }
    }

    private fun fail(message: String) = _uiState.update {
        it.copy(busyAction = null, message = message)
    }
}
