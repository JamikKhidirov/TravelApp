package com.example.gotravel.cart

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelHideBarsOnScroll
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelOutlineButton
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTextField
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.GotravelTabBottomPadding
import com.example.gotravel.common.GotravelText
import com.example.gotravel.common.LoginRequiredState
import com.example.gotravel.common.asDate
import com.example.gotravel.common.asRub
import com.example.gotravel.common.daysRu
import com.example.gotravel.components.FeedImage

/**
 * Корзина и оформление заказа на одном экране:
 * позиции, итог, данные пассажира и кнопка «Оформить заказ».
 */
@Composable
fun CartScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    onOpenOrders: () -> Unit,
    viewModel: CartViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.syncAuth() }

    val listState = rememberLazyListState()
    listState.GotravelHideBarsOnScroll()
    val collapsed by remember(listState) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24
        }
    }

    // Заказ создан — уводим на список заказов.
    LaunchedEffect(uiState.createdOrder) {
        if (uiState.createdOrder != null) {
            onOpenOrders()
            viewModel.consumeOrder()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            GotravelTopBar(
                title = "Корзина",
                subtitle = "Проверьте состав и оформите заказ",
                collapsed = collapsed,
                onBack = onBack
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                !uiState.isAuthorized -> LoginRequiredState(onLoginClick = onLoginClick)

                uiState.isLoading -> GotravelListSkeleton(rows = 3)

                uiState.error != null && uiState.lines.isEmpty() -> ErrorState(
                    message = uiState.error!!,
                    onRetry = viewModel::refresh
                )

                uiState.isEmpty -> EmptyState(
                    title = "Корзина пуста",
                    subtitle = "Добавьте тур на экране деталей — он появится здесь"
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 16.dp,
                        end = 16.dp,
                        bottom = GotravelTabBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.lines,
                        key = { it.item.id ?: it.hashCode().toString() }
                    ) { line ->
                        CartLineCard(
                            line = line,
                            onPlus = {
                                viewModel.changeQuantity(
                                    itemId = line.item.id.orEmpty(),
                                    currentQuantity = line.item.quantity ?: 1,
                                    delta = 1
                                )
                            },
                            onMinus = {
                                viewModel.changeQuantity(
                                    itemId = line.item.id.orEmpty(),
                                    currentQuantity = line.item.quantity ?: 1,
                                    delta = -1
                                )
                            },
                            onRemove = { viewModel.remove(line.item.id.orEmpty()) }
                        )
                    }

                    item {
                        OrderSummaryCard(
                            linesCount = uiState.lines.size,
                            totalPrice = uiState.totalPrice,
                            currency = uiState.currency
                        )
                    }

                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Данные пассажира",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                GotravelTextField(
                                    value = uiState.passengerName,
                                    onValueChange = viewModel::onPassengerNameChange,
                                    label = "Имя и фамилия",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                GotravelTextField(
                                    value = uiState.passengerEmail,
                                    onValueChange = viewModel::onPassengerEmailChange,
                                    label = "Email",
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Email
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                GotravelTextField(
                                    value = uiState.passengerPhone,
                                    onValueChange = viewModel::onPassengerPhoneChange,
                                    label = "Телефон (необязательно)",
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Phone
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                GotravelTextField(
                                    value = uiState.travelDate,
                                    onValueChange = viewModel::onTravelDateChange,
                                    label = "Дата поездки (ГГГГ-ММ-ДД)",
                                    placeholder = "2027-08-14",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    NumberField(
                                        value = uiState.nights,
                                        onValueChange = viewModel::onNightsChange,
                                        label = "Ночей",
                                        modifier = Modifier.weight(1f)
                                    )
                                    NumberField(
                                        value = uiState.adults,
                                        onValueChange = viewModel::onAdultsChange,
                                        label = "Взрослых",
                                        modifier = Modifier.weight(1f)
                                    )
                                    NumberField(
                                        value = uiState.children,
                                        onValueChange = viewModel::onChildrenChange,
                                        label = "Детей",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.checkoutError != null) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = uiState.checkoutError!!,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GotravelOutlineButton(
                                text = if (uiState.isClearing) "Очищаем…" else "Очистить корзину",
                                onClick = viewModel::clearCart,
                                loading = uiState.isClearing,
                                enabled = !uiState.isCheckingOut && !uiState.isClearing,
                                contentColor = MaterialTheme.colorScheme.error,
                                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            )
                            GotravelPrimaryButton(
                                text = if (uiState.isCheckingOut) "Оформляем…" else "Оформить заказ",
                                onClick = viewModel::checkout,
                                loading = uiState.isCheckingOut,
                                enabled = !uiState.isCheckingOut && !uiState.isClearing,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartLineCard(
    line: CartLine,
    onPlus: () -> Unit,
    onMinus: () -> Unit,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            FeedImage(
                model = line.tour?.imageUrl,
                contentDescription = GotravelText.tourTitle(line.tour?.title),
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(14.dp)),
                fallbackIcon = Icons.Outlined.Luggage,
                fallbackTint = GotravelAccents.Violet,
                fallbackBackground = GotravelAccents.VioletSoft
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = GotravelText.tourTitle(line.tour?.title) ?: "Тур без названия",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 2.dp)
                    )
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Удалить",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Text(
                    text = listOfNotNull(
                        line.tour?.durationDays?.let { daysRu(it) },
                        line.tour?.startDate?.asDate()
                    ).joinToString(" · ").ifBlank { "Тур" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = line.total.asRub(line.currency),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )

                    QuantityButton(
                        icon = Icons.Filled.Remove,
                        contentDescription = "Уменьшить количество",
                        onClick = onMinus
                    )
                    Text(
                        text = "${line.item.quantity ?: 1}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .padding(horizontal = 10.dp)
                            .width(16.dp)
                    )
                    QuantityButton(
                        icon = Icons.Filled.Add,
                        contentDescription = "Увеличить количество",
                        onClick = onPlus
                    )
                }
            }
        }
    }
}

@Composable
private fun QuantityButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(32.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.primary
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun OrderSummaryCard(
    linesCount: Int,
    totalPrice: Double,
    currency: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Туры ($linesCount)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = totalPrice.asRub(currency),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Итого",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = totalPrice.asRub(currency),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    GotravelTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}
