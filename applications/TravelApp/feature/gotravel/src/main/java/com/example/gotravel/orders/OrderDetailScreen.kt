package com.example.gotravel.orders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tour
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.DetailInfoRow
import com.example.gotravel.common.DetailSectionTitle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.ExtraCard
import com.example.gotravel.common.ExtraErrorBox
import com.example.gotravel.common.ExtraPill
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelFilterChip
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelOutlineButton
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTonalButton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.asDate
import com.example.gotravel.common.asDateTime
import com.example.gotravel.common.asRub
import com.example.gotravel.common.shortId
import com.example.network.gotravel.dto.OrderDto
import com.example.network.gotravel.dto.PaymentDto

private val orderStatuses = listOf("pending", "paid", "completed", "cancelled")
private val paymentProviders = listOf("stripe", "paypal", "apple_pay")

@Composable
fun OrderDetailScreen(
    orderId: String,
    onBack: () -> Unit,
    onOpenTour: (String) -> Unit,
    viewModel: OrderDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(orderId) { viewModel.start(orderId) }

    val listState = rememberLazyListState()
    listState.GotravelHideBarsOnScroll()
    val collapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GotravelTopBar(
                title = "Заказ",
                subtitle = "№ ${orderId.shortId()} · платежи и статус",
                collapsed = collapsed,
                onBack = onBack,
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Обновить",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val order = uiState.order
            when {
                uiState.isLoading && order == null -> GotravelListSkeleton(rows = 5)

                uiState.error != null && order == null -> ErrorState(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::retry
                )

                order == null -> EmptyState(
                    title = "Заказ не найден",
                    subtitle = "Возможно, он был удалён или недоступен для этого аккаунта"
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "summary") {
                        OrderSummaryCard(order)
                    }

                    item(key = "details") {
                        ExtraCard(
                            title = "Детали поездки",
                            subtitle = "GET /api/v1/orders/{id}",
                            icon = Icons.Outlined.CalendarMonth,
                            tint = GotravelAccents.Blue,
                            soft = GotravelAccents.BlueSoft
                        ) {
                            DetailInfoRow("Статус", order.status ?: "—")
                            DetailInfoRow("Дата поездки", order.travelDate.asDate())
                            DetailInfoRow("Ночей", (order.nights ?: 0).toString())
                            DetailInfoRow(
                                "Путешественники",
                                "${order.adults ?: 0} взр. · ${order.children ?: 0} дет."
                            )
                            DetailInfoRow("Пассажир", order.passengerName?.takeIf { it.isNotBlank() } ?: "—")
                            DetailInfoRow("Email", order.passengerEmail?.takeIf { it.isNotBlank() } ?: "—")
                            DetailInfoRow("Телефон", order.passengerPhone?.takeIf { it.isNotBlank() } ?: "—")
                            DetailInfoRow("Партнёр", order.partnerId?.takeIf { it.isNotBlank() } ?: "Не назначен")
                            DetailInfoRow("Создан", order.createdAt.asDateTime())
                            DetailInfoRow("Обновлён", order.updatedAt.asDateTime())
                            DetailInfoRow("ID заказа", order.id ?: "—")
                        }
                    }

                    order.tourId?.let { tourId ->
                        item(key = "tour") {
                            GotravelTonalButton(
                                text = "Открыть тур из заказа",
                                onClick = { onOpenTour(tourId) },
                                leadingIcon = Icons.Outlined.Tour,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item(key = "actions") {
                        ExtraCard(
                            title = "Оплата и статус",
                            subtitle = "POST /payments · /confirm · /orders/{id}/status · /cancel",
                            icon = Icons.Outlined.CreditCard,
                            tint = GotravelAccents.Green,
                            soft = GotravelAccents.GreenSoft
                        ) {
                            Text(
                                text = "Платёжный провайдер",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                paymentProviders.forEach { provider ->
                                    GotravelFilterChip(
                                        text = provider,
                                        selected = uiState.provider == provider,
                                        onClick = { viewModel.selectProvider(provider) }
                                    )
                                }
                            }

                            if (order.status == "pending") {
                                GotravelPrimaryButton(
                                    text = if (uiState.busyAction == "pay") "Оплачиваем…" else "Оплатить заказ",
                                    onClick = viewModel::pay,
                                    loading = uiState.busyAction == "pay",
                                    enabled = uiState.busyAction == null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp)
                                )
                                GotravelOutlineButton(
                                    text = if (uiState.busyAction == "cancel") "Отменяем…" else "Отменить заказ",
                                    onClick = viewModel::cancel,
                                    loading = uiState.busyAction == "cancel",
                                    enabled = uiState.busyAction == null,
                                    contentColor = MaterialTheme.colorScheme.error,
                                    borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                )
                            }

                            GotravelOutlineButton(
                                text = "Создать платёж без подтверждения",
                                onClick = viewModel::createPaymentOnly,
                                loading = uiState.busyAction == "create-payment",
                                enabled = uiState.busyAction == null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            )

                            Text(
                                text = "Сменить статус заказа",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 14.dp)
                            )
                            Column(
                                modifier = Modifier.padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                orderStatuses.filter { it != order.status }.chunked(2).forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { status ->
                                            val busy = uiState.busyAction == "status:$status"
                                            GotravelOutlineButton(
                                                text = if (busy) "…" else statusRu(status),
                                                onClick = { viewModel.updateStatus(status) },
                                                loading = busy,
                                                enabled = uiState.busyAction == null,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (row.size == 1) {
                                            Column(modifier = Modifier.weight(1f)) {}
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "payments_title") {
                        DetailSectionTitle(
                            title = "Платежи",
                            subtitle = "GET /api/v1/payments/order/{orderId} · всего: ${uiState.payments.size}"
                        )
                    }

                    if (uiState.payments.isEmpty()) {
                        item(key = "payments_empty") {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "Платежей по этому заказу пока нет",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(
                            items = uiState.payments,
                            key = { it.id ?: "${it.createdAt}-${it.hashCode()}" }
                        ) { payment ->
                            PaymentCard(
                                payment = payment,
                                isConfirming = uiState.busyAction == "confirm-payment:${payment.id}",
                                actionsEnabled = uiState.busyAction == null,
                                onConfirm = { payment.id?.let(viewModel::confirmPayment) }
                            )
                        }
                    }

                    if (uiState.error != null) {
                        item(key = "error") {
                            ExtraErrorBox(message = uiState.error.orEmpty())
                        }
                    }
                }
            }
        }
    }
}

private fun statusRu(status: String?): String = when (status) {
    "pending" -> "Ожидает"
    "paid" -> "Оплачен"
    "completed" -> "Завершён"
    "cancelled" -> "Отменён"
    else -> status ?: "—"
}

@Composable
private fun statusColor(status: String?): Pair<Color, Color> = when (status) {
    "paid" -> GotravelAccents.Green to GotravelAccents.GreenSoft
    "completed" -> GotravelAccents.Blue to GotravelAccents.BlueSoft
    "cancelled" -> GotravelAccents.Pink to GotravelAccents.PinkSoft
    else -> GotravelAccents.Amber to GotravelAccents.AmberSoft
}

@Composable
private fun OrderSummaryCard(order: OrderDto) {
    val (content, container) = statusColor(order.status)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Заказ #${order.id.shortId().uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = order.totalPrice.asRub(order.currency),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                ExtraPill(
                    text = statusRu(order.status),
                    container = container,
                    content = content
                )
            }
            Row(
                modifier = Modifier.padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text(
                    text = order.passengerName?.takeIf { it.isNotBlank() } ?: "Пассажир не указан",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PaymentCard(
    payment: PaymentDto,
    isConfirming: Boolean,
    actionsEnabled: Boolean,
    onConfirm: () -> Unit
) {
    val (content, container) = when (payment.status?.lowercase()) {
        "success", "succeeded", "paid" -> GotravelAccents.Green to GotravelAccents.GreenSoft
        "failed", "error" -> GotravelAccents.Pink to GotravelAccents.PinkSoft
        else -> GotravelAccents.Amber to GotravelAccents.AmberSoft
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = payment.amount.asRub(payment.currency),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Платёж ${payment.id.shortId()} · ${payment.provider ?: "—"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                ExtraPill(text = payment.status ?: "—", container = container, content = content)
            }
            DetailInfoRow("Транзакция", payment.transactionId?.takeIf { it.isNotBlank() } ?: "—")
            DetailInfoRow("Создан", payment.createdAt.asDateTime())
            if (payment.status.equals("pending", ignoreCase = true)) {
                GotravelPrimaryButton(
                    text = if (isConfirming) "Подтверждаем…" else "Подтвердить платёж",
                    onClick = onConfirm,
                    loading = isConfirming,
                    enabled = actionsEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }
        }
    }
}
