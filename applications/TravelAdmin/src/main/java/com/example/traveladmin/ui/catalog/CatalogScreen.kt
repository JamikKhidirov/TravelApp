package com.example.traveladmin.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.traveladmin.ui.components.AdminCard
import com.example.traveladmin.ui.components.SectionHeader

/**
 * Каталог: ручное создание направлений, туров, ваучеров и билетов.
 *
 * Один универсальный экран с переключателем типа записи: набор полей
 * меняется, а отправка идёт в соответствующую админскую ручку.
 */
@Composable
fun CatalogScreen(
    onToast: (String) -> Unit,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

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

    val fields = FIELDS[uiState.kind].orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Каталог",
                subtitle = "Создание записей через админские ручки"
            )
        }

        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CatalogKind.values().toList()) { kind ->
                    FilterChip(
                        selected = uiState.kind == kind,
                        onClick = { viewModel.setKind(kind) },
                        label = { Text(kind.title) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }

        item {
            AdminCard {
                SectionHeader(
                    title = "Новый объект: ${uiState.kind.title.lowercase()}",
                    subtitle = "Заполните поля и отправьте на сервер"
                )

                fields.forEachIndexed { index, field ->
                    OutlinedTextField(
                        value = uiState.values[field.key].orEmpty(),
                        onValueChange = { viewModel.onValueChange(field.key, it) },
                        label = { Text(field.label) },
                        placeholder = if (field.hint.isNotBlank()) {
                            { Text(field.hint) }
                        } else {
                            null
                        },
                        singleLine = !field.multiline,
                        minLines = if (field.multiline) 2 else 1,
                        maxLines = if (field.multiline) 5 else 1,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = if (field.numeric) {
                            KeyboardOptions(keyboardType = KeyboardType.Number)
                        } else {
                            KeyboardOptions.Default
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = if (index == 0) 12.dp else 10.dp)
                    )
                }

                if (uiState.error != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Text(
                            text = uiState.error.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = viewModel::submit,
                    enabled = !uiState.isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                ) {
                    if (uiState.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Создать",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Созданные записи сразу доступны клиентскому приложению " +
                    "и будут подтянуты синхронизацией каталога.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

private data class CatalogFieldSpec(
    val key: String,
    val label: String,
    val hint: String = "",
    val numeric: Boolean = false,
    val multiline: Boolean = false
)

private val FIELDS: Map<CatalogKind, List<CatalogFieldSpec>> = mapOf(
    CatalogKind.Destination to listOf(
        CatalogFieldSpec("name", "Название *", "Например, Стамбул"),
        CatalogFieldSpec("country", "Страна", "Турция"),
        CatalogFieldSpec("city", "Город", "Стамбул"),
        CatalogFieldSpec("description", "Описание", multiline = true),
        CatalogFieldSpec("imageUrl", "URL изображения", "https://…"),
        CatalogFieldSpec("priceFrom", "Цена от", "199.99", numeric = true),
        CatalogFieldSpec("currency", "Валюта", "USD")
    ),
    CatalogKind.Tour to listOf(
        CatalogFieldSpec("destinationId", "ID направления", "UUID направления"),
        CatalogFieldSpec("title", "Название тура *", "Экскурсия по городу"),
        CatalogFieldSpec("description", "Описание", multiline = true),
        CatalogFieldSpec("price", "Цена", "499.00", numeric = true),
        CatalogFieldSpec("currency", "Валюта", "USD"),
        CatalogFieldSpec("durationDays", "Длительность, дней", "7", numeric = true),
        CatalogFieldSpec("startDate", "Начало (ISO)", "2027-08-14T00:00:00Z"),
        CatalogFieldSpec("endDate", "Конец (ISO)", "2027-08-21T00:00:00Z"),
        CatalogFieldSpec("imageUrl", "URL изображения", "https://…")
    ),
    CatalogKind.Voucher to listOf(
        CatalogFieldSpec("title", "Название ваучера *", "Стамбул на выходные"),
        CatalogFieldSpec("description", "Описание", multiline = true),
        CatalogFieldSpec("destinationId", "ID направления", "UUID направления"),
        CatalogFieldSpec("price", "Цена", "399.00", numeric = true),
        CatalogFieldSpec("currency", "Валюта", "USD"),
        CatalogFieldSpec("durationNights", "Ночей", "2", numeric = true),
        CatalogFieldSpec("includesFlight", "Перелёт включён (да/нет)", "да"),
        CatalogFieldSpec("includesHotel", "Отель включён (да/нет)", "да"),
        CatalogFieldSpec("includesMeal", "Питание включено (да/нет)", "нет"),
        CatalogFieldSpec("imageUrl", "URL изображения", "https://…")
    ),
    CatalogKind.Ticket to listOf(
        CatalogFieldSpec("type", "Тип", "flight / train / bus"),
        CatalogFieldSpec("provider", "Провайдер", "Система бронирования"),
        CatalogFieldSpec("originCity", "Город отправления *", "Москва"),
        CatalogFieldSpec("originCountry", "Страна отправления", "Россия"),
        CatalogFieldSpec("destinationCity", "Город прибытия *", "Стамбул"),
        CatalogFieldSpec("destinationCountry", "Страна прибытия", "Турция"),
        CatalogFieldSpec("departureAt", "Отправление (ISO)", "2027-08-14T10:00:00Z"),
        CatalogFieldSpec("arrivalAt", "Прибытие (ISO)", "2027-08-14T14:00:00Z"),
        CatalogFieldSpec("price", "Цена", "199.00", numeric = true),
        CatalogFieldSpec("currency", "Валюта", "USD"),
        CatalogFieldSpec("carrier", "Перевозчик", "Turkish Airlines"),
        CatalogFieldSpec("number", "Номер рейса", "TK414"),
        CatalogFieldSpec("travelClass", "Класс", "economy"),
        CatalogFieldSpec("availableSeats", "Свободных мест", "42", numeric = true)
    )
)
