package com.example.gotravel.cart

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.EmptyState
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelListSkeleton
import com.example.gotravel.common.GotravelTopBar
import com.example.gotravel.common.LoginRequiredState
import com.example.gotravel.common.asMoney
import com.example.uikit.uicomponents.buttons.MainButton

/**
 * Корзина + форма оформления заказа.
 *
 * Всё оформление живёт на одном экране: список позиций сверху,
 * форма пассажира снизу, одна кнопка «Оформить заказ».
 */
@Composable
fun CartScreen(
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    onOpenOrders: () -> Unit,
    viewModel: CartViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Заказ создан — уводим на список заказов.
    LaunchedEffect(uiState.createdOrder) {
        if (uiState.createdOrder != null) {
            onOpenOrders()
            viewModel.consumeOrder()
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        topBar = { GotravelTopBar(title = "Корзина", onBack = onBack) }
    ) { padding ->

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
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.lines) { line ->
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Итого",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = uiState.totalPrice.asMoney(uiState.currency),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                item {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }

                item {
                    Text(
                        text = "Данные пассажира",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    OutlinedTextField(
                        value = uiState.passengerName,
                        onValueChange = viewModel::onPassengerNameChange,
                        label = { Text("Имя и фамилия") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = uiState.passengerEmail,
                        onValueChange = viewModel::onPassengerEmailChange,
                        label = { Text("Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    OutlinedTextField(
                        value = uiState.passengerPhone,
                        onValueChange = viewModel::onPassengerPhoneChange,
                        label = { Text("Телефон (необязательно)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    // travel_date обязателен на сервере — без него 400.
                    OutlinedTextField(
                        value = uiState.travelDate,
                        onValueChange = viewModel::onTravelDateChange,
                        label = { Text("Дата поездки (ГГГГ-ММ-ДД)") },
                        placeholder = { Text("2027-08-14") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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

                if (uiState.checkoutError != null) {
                    item {
                        Text(
                            text = uiState.checkoutError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                item {
                    MainButton(
                        textButton = if (uiState.isCheckingOut) "Оформляем…" else "Оформить заказ",
                        onClickButton = viewModel::checkout,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 24.dp)
                    )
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = line.tour?.title ?: "Тур без названия",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Удалить",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            line.tour?.let { tour ->
                Text(
                    text = "${tour.durationDays ?: 0} дн. · ${tour.startDate?.take(10).orEmpty()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = line.price.asMoney(line.currency),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onMinus) {
                        Icon(Icons.Default.Remove, contentDescription = "Меньше")
                    }
                    Text(
                        text = "${line.item.quantity ?: 1}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = onPlus) {
                        Icon(Icons.Default.Add, contentDescription = "Больше")
                    }
                }
            }

            Text(
                text = "Сумма: ${line.total.asMoney(line.currency)}",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 2.dp)
            )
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
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}
