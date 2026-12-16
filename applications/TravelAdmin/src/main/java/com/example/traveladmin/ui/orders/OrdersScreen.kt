package com.example.traveladmin.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.network.gotravel.dto.OrderDto
import com.example.traveladmin.ui.adminDate
import com.example.traveladmin.ui.adminDateTime
import com.example.traveladmin.ui.adminMoney
import com.example.traveladmin.ui.components.AdminCard
import com.example.traveladmin.ui.components.ChipTone
import com.example.traveladmin.ui.components.EmptyBlock
import com.example.traveladmin.ui.components.ErrorBlock
import com.example.traveladmin.ui.components.InfoRow
import com.example.traveladmin.ui.components.LoadMoreRow
import com.example.traveladmin.ui.components.LoadingBlock
import com.example.traveladmin.ui.components.SectionHeader
import com.example.traveladmin.ui.components.StatusChip
import com.example.traveladmin.ui.orDash
import com.example.traveladmin.ui.orderStatusRu

/**
 * Заказы: пассажиры, суммы и оперативное управление статусами.
 */
@Composable
fun OrdersScreen(
    onToast: (String) -> Unit,
    viewModel: OrdersViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var statusOrder by remember { mutableStateOf<OrderDto?>(null) }
    var partnerOrder by remember { mutableStateOf<OrderDto?>(null) }

    LaunchedEffect(uiState.message) {
        uiState.message?.let {
            onToast(it)
            viewModel.consumeMessage()
        }
    }
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            onToast(it)
            viewModel.consumeError()
        }
    }

    val list = uiState.list
    val visibleOrders = uiState.statusFilter?.let { status ->
        list.items.filter { it.status == status }
    } ?: list.items

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = "Заказы",
                subtitle = "Всего: ${list.total ?: list.items.size}",
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = viewModel::refresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Обновить"
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(STATUS_OPTIONS) { (key, label) ->
                FilterChip(
                    selected = uiState.statusFilter == key,
                    onClick = { viewModel.setStatusFilter(key) },
                    label = { Text(label) },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when {
                list.isLoading && list.items.isEmpty() -> LoadingBlock()

                list.error != null && list.items.isEmpty() -> ErrorBlock(
                    message = list.error,
                    onRetry = viewModel::refresh
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (visibleOrders.isEmpty()) {
                        item {
                            EmptyBlock(
                                text = if (uiState.statusFilter == null) {
                                    "Заказов пока нет"
                                } else {
                                    "Заказов с таким статусом нет"
                                }
                            )
                        }
                    }

                    items(
                        items = visibleOrders,
                        key = { it.id ?: it.toString() }
                    ) { order ->
                        OrderCard(
                            order = order,
                            isBusy = uiState.actionOrderId == order.id,
                            onStatus = { statusOrder = order },
                            onPartner = { partnerOrder = order }
                        )
                    }

                    item {
                        LoadMoreRow(
                            isLoading = list.isLoading,
                            isEndReached = list.isEndReached,
                            onLoadMore = viewModel::loadMore
                        )
                    }
                }
            }
        }
    }

    statusOrder?.let { order ->
        StatusPickerDialog(
            order = order,
            onPick = { status ->
                order.id?.let { viewModel.updateStatus(it, status) }
                statusOrder = null
            },
            onDismiss = { statusOrder = null }
        )
    }

    partnerOrder?.let { order ->
        PartnerDialog(
            order = order,
            onConfirm = { partnerId ->
                order.id?.let { viewModel.assignPartner(it, partnerId) }
                partnerOrder = null
            },
            onDismiss = { partnerOrder = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OrderCard(
    order: OrderDto,
    isBusy: Boolean,
    onStatus: () -> Unit,
    onPartner: () -> Unit
) {
    AdminCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Заказ #${order.id?.take(8)?.uppercase() ?: "—"}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = order.passengerName.orDash(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                StatusChip(
                    text = order.status.orderStatusRu(),
                    tone = statusTone(order.status)
                )
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        InfoRow(label = "Сумма", value = order.totalPrice.adminMoney(order.currency))
        InfoRow(label = "Почта", value = order.passengerEmail.orDash())
        InfoRow(label = "Телефон", value = order.passengerPhone.orDash())
        InfoRow(label = "Дата поездки", value = order.travelDate.adminDate())
        InfoRow(
            label = "Ночей / взрослых / детей",
            value = "${order.nights ?: 0} / ${order.adults ?: 0} / ${order.children ?: 0}"
        )
        InfoRow(label = "Тур", value = order.tourId.orDash())
        InfoRow(label = "Направление", value = order.destinationId.orDash())
        InfoRow(label = "Партнёр", value = order.partnerId.orDash())
        InfoRow(label = "Создан", value = order.createdAt.adminDateTime())

        FlowRow(
            modifier = Modifier.padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(onClick = onStatus) {
                Text("Изменить статус")
            }
            TextButton(onClick = onPartner) {
                Text("Назначить партнёра")
            }
        }
    }
}

@Composable
private fun StatusPickerDialog(
    order: OrderDto,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Статус заказа") },
        text = {
            Column {
                Text(
                    text = "Сейчас: ${order.status.orderStatusRu()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                ORDER_STATUSES.forEach { (key, label) ->
                    FilterChip(
                        selected = order.status == key,
                        onClick = { onPick(key) },
                        label = { Text(label) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть")
            }
        }
    )
}

@Composable
private fun PartnerDialog(
    order: OrderDto,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var partnerId by remember { mutableStateOf(order.partnerId.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Назначить партнёра") },
        text = {
            Column {
                Text(
                    text = "Заказ #${order.id?.take(8)?.uppercase() ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = partnerId,
                    onValueChange = { partnerId = it },
                    label = { Text("ID партнёра") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(partnerId) }) {
                Text("Назначить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

private fun statusTone(status: String?): ChipTone = when (status) {
    "paid" -> ChipTone.Positive
    "pending" -> ChipTone.Warning
    "cancelled" -> ChipTone.Negative
    "completed" -> ChipTone.Info
    else -> ChipTone.Neutral
}

private val ORDER_STATUSES = listOf(
    "pending" to "В ожидании",
    "paid" to "Оплачен",
    "cancelled" to "Отменён",
    "completed" to "Завершён"
)

private val STATUS_OPTIONS = listOf<Pair<String?, String>>(
    null to "Все"
) + ORDER_STATUSES
