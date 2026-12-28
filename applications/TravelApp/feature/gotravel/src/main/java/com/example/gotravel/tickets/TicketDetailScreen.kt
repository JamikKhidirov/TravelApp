package com.example.gotravel.tickets

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.DetailCircleButton
import com.example.gotravel.common.DetailFactRow
import com.example.gotravel.common.DetailFactTile
import com.example.gotravel.common.DetailHeroBadge
import com.example.gotravel.common.DetailInfoRow
import com.example.gotravel.common.DetailSectionTitle
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelDeepLink
import com.example.gotravel.common.GotravelHeroHeight
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelText
import com.example.gotravel.common.asDate
import com.example.gotravel.common.asRub
import com.example.gotravel.common.asTime
import com.example.gotravel.common.pluralRu
import com.example.gotravel.common.rememberPressScale
import com.example.gotravel.common.shimmer
import com.example.gotravel.common.ticketTypeRu
import com.example.gotravel.common.travelClassRu
import com.example.gotravel.common.travelDuration
import com.example.gotravel.common.GotravelImages
import com.example.gotravel.components.FeedImage
import com.example.gotravel.components.TicketAccent
import com.example.gotravel.components.ticketAccent
import com.example.network.gotravel.dto.TicketDto

/**
 * Детальный экран билета в стиле посадочного талона:
 *  - обложка-градиент с типом транспорта, маршрутом и датой;
 *  - карточка-талон с временем отправления/прибытия и длительностью;
 *  - факты рейса, полная информация, заметка о бронировании;
 *  - другие рейсы этого маршрута (GET /tickets?origin=&destination=).
 */
@Composable
fun TicketDetailScreen(
    ticketId: String,
    onBack: () -> Unit,
    onOpenTicket: (String) -> Unit,
    viewModel: TicketDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(ticketId) { viewModel.start(ticketId) }

    val ticket = uiState.ticket

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (ticket != null) {
                TicketBottomBar(
                    ticket = ticket,
                    onShare = {
                        shareTicket(context, ticket)
                    }
                )
            }
        }
    ) { padding ->
        val bottomInset = padding.calculateBottomPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isLoading && ticket == null -> TicketDetailSkeleton()

                uiState.error != null && ticket == null -> ErrorState(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::retry,
                    modifier = Modifier.padding(top = 72.dp)
                )

                ticket != null -> TicketDetailContent(
                    ticket = ticket,
                    related = uiState.related,
                    bottomInset = bottomInset,
                    onOpenTicket = onOpenTicket
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DetailCircleButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    onClick = onBack
                )
                if (ticket != null) {
                    DetailCircleButton(
                        icon = Icons.Outlined.Share,
                        contentDescription = "Поделиться",
                        onClick = { shareTicket(context, ticket) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TicketDetailContent(
    ticket: TicketDto,
    related: List<TicketDto>,
    bottomInset: androidx.compose.ui.unit.Dp,
    onOpenTicket: (String) -> Unit
) {
    val accent = ticketAccent(ticket.type)
    val classRu = ticket.travelClass.travelClassRu()
    val origin = GotravelText.cityRu(ticket.originCity?.takeIf { it.isNotBlank() }) ?: "Откуда"
    val destination = GotravelText.cityRu(ticket.destinationCity?.takeIf { it.isNotBlank() }) ?: "Куда"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = bottomInset + 20.dp)
    ) {
        // ------------------------------------------------------------- HERO
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(GotravelHeroHeight)
                .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
        ) {
            FeedImage(
                model = remember(ticket.id, ticket.destinationCity, ticket.type) {
                    GotravelImages.ticketCover(ticket)
                },
                contentDescription = "$origin — $destination",
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                accent.tint.copy(alpha = 0.68f),
                                accent.tint.copy(alpha = 0.52f),
                                Color(0xFF0B1B3F).copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            // Декоративные круги и крупная иконка транспорта.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 44.dp, y = 12.dp)
                    .size(190.dp)
                    .background(Color.White.copy(alpha = 0.07f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-36).dp, y = 46.dp)
                    .size(150.dp)
                    .background(Color.White.copy(alpha = 0.06f), CircleShape)
            )
            Icon(
                imageVector = accent.icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.16f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 70.dp, end = 18.dp)
                    .size(150.dp)
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 116.dp, bottom = 42.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DetailHeroBadge(
                        icon = accent.icon,
                        text = ticket.type.ticketTypeRu()
                    )
                    classRu?.let { value ->
                        DetailHeroBadge(icon = null, text = value)
                    }
                    ticket.availableSeats?.takeIf { it > 0 }?.let { seats ->
                        DetailHeroBadge(
                            icon = Icons.Outlined.CheckCircle,
                            iconTint = Color(0xFF7AF0B0),
                            text = "$seats ${pluralRu(seats, "место", "места", "мест")}"
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = origin,
                        color = Color.White,
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.86f),
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .size(20.dp)
                    )
                    Text(
                        text = destination,
                        color = Color.White,
                        fontSize = 26.sp,
                        lineHeight = 31.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }

                val subtitle = buildList {
                    ticket.departureAt?.takeIf { it.length >= 10 }?.let { add(it.asDate()) }
                    ticket.departureAt?.takeIf { it.length >= 16 }?.let { add(it.asTime()) }
                    ticket.carrier?.takeIf { it.isNotBlank() }?.let { add(it) }
                    ticket.number?.takeIf { it.isNotBlank() }?.let { add("рейс $it") }
                }.joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }

        // ------------------------------------------------------- CONTENT SHEET
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-28).dp)
                .padding(horizontal = 20.dp)
        ) {
            BoardingPassCard(ticket = ticket, accent = accent)

            Spacer(Modifier.height(16.dp))

            DetailFactRow {
                DetailFactTile(
                    icon = Icons.Outlined.FlightTakeoff,
                    label = "Транспорт",
                    value = ticket.type.ticketTypeRu(),
                    tint = accent.tint,
                    soft = accent.soft,
                    modifier = Modifier.weight(1f)
                )
                DetailFactTile(
                    icon = Icons.Outlined.ConfirmationNumber,
                    label = "Класс",
                    value = classRu ?: "Не указан",
                    tint = GotravelAccents.Violet,
                    soft = GotravelAccents.VioletSoft,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            DetailFactRow {
                DetailFactTile(
                    icon = Icons.Outlined.Place,
                    label = "Перевозчик",
                    value = ticket.carrier?.takeIf { it.isNotBlank() }
                        ?: ticket.provider?.takeIf { it.isNotBlank() }
                        ?: "Не указан",
                    tint = GotravelAccents.Blue,
                    soft = GotravelAccents.BlueSoft,
                    modifier = Modifier.weight(1f)
                )
                DetailFactTile(
                    icon = Icons.Outlined.LocalOffer,
                    label = "Свободно мест",
                    value = ticket.availableSeats?.toString() ?: "Нет данных",
                    tint = GotravelAccents.Green,
                    soft = GotravelAccents.GreenSoft,
                    modifier = Modifier.weight(1f)
                )
            }

            DetailSectionTitle(title = "Информация о рейсе")
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    DetailInfoRow(label = "Тип транспорта", value = ticket.type.ticketTypeRu())
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    DetailInfoRow(
                        label = "Перевозчик",
                        value = listOfNotNull(ticket.carrier, ticket.provider)
                            .map { it.trim() }
                            .filter { it.isNotBlank() }
                            .distinct()
                            .joinToString(" · ")
                            .ifBlank { "—" }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    DetailInfoRow(
                        label = "Рейс",
                        value = ticket.number?.takeIf { it.isNotBlank() } ?: "—"
                    )
                    if (classRu != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        DetailInfoRow(label = "Класс", value = classRu)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    DetailInfoRow(
                        label = "Отправление",
                        value = ticket.departureAt?.takeIf { it.length >= 16 }
                            ?.let { "${it.asDate()} ${it.asTime()}" } ?: "—"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    DetailInfoRow(
                        label = "Прибытие",
                        value = ticket.arrivalAt?.takeIf { it.length >= 16 }
                            ?.let { "${it.asDate()} ${it.asTime()}" } ?: "—"
                    )
                    ticket.source?.takeIf { it.isNotBlank() }?.let { source ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        DetailInfoRow(label = "Источник", value = source)
                    }
                }
            }

            // Честная заметка: в API нет покупки билета, только каталог.
            Surface(
                modifier = Modifier.padding(top = 14.dp),
                shape = RoundedCornerShape(18.dp),
                color = accent.soft
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = accent.tint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Цена и наличие мест приходят из каталога GoTravel. " +
                            "Оформление и оплата билета выполняются у перевозчика.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
            }

            if (related.isNotEmpty()) {
                DetailSectionTitle(
                    title = "Другие рейсы",
                    subtitle = "Похожие варианты из каталога"
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = related,
                        key = { it.id ?: it.hashCode().toString() }
                    ) { item ->
                        RelatedTicketCard(
                            ticket = item,
                            onClick = { item.id?.let(onOpenTicket) }
                        )
                    }
                }
            }
        }
    }
}

/** Карточка-талон: время отправления и прибытия, города, длительность и дата. */
@Composable
private fun BoardingPassCard(
    ticket: TicketDto,
    accent: TicketAccent
) {
    val duration = travelDuration(ticket.departureAt, ticket.arrivalAt)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ticket.departureAt?.takeIf { it.length >= 16 }?.asTime() ?: "--:--",
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = GotravelText.cityRu(ticket.originCity?.takeIf { it.isNotBlank() }) ?: "Откуда",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    ticket.originCountry?.takeIf { it.isNotBlank() }?.let { country ->
                        Text(
                            text = GotravelText.countryRu(country) ?: country,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(accent.soft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = accent.icon,
                            contentDescription = null,
                            tint = accent.tint,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (duration != null) {
                        Text(
                            text = duration,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = ticket.arrivalAt?.takeIf { it.length >= 16 }?.asTime() ?: "--:--",
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = GotravelText.cityRu(ticket.destinationCity?.takeIf { it.isNotBlank() }) ?: "Куда",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    ticket.destinationCountry?.takeIf { it.isNotBlank() }?.let { country ->
                        Text(
                            text = GotravelText.countryRu(country) ?: country,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 14.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Дата отправления",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = ticket.departureAt?.asDate() ?: "—",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Перевозчик",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = ticket.carrier?.takeIf { it.isNotBlank() }
                            ?: ticket.provider?.takeIf { it.isNotBlank() }
                            ?: "—",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Цена",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = ticket.price.asRub(ticket.currency),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RelatedTicketCard(
    ticket: TicketDto,
    onClick: () -> Unit
) {
    val accent = ticketAccent(ticket.type)
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.97f)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier
            .width(248.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(accent.soft, RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = accent.icon,
                        contentDescription = null,
                        tint = accent.tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 9.dp)
                ) {
                    Text(
                        text = ticket.departureAt?.asTime() ?: "--:--",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = ticket.departureAt?.asDate() ?: "—",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = ticket.price.asRub(ticket.currency),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = listOfNotNull(
                        GotravelText.cityRu(ticket.originCity?.takeIf { it.isNotBlank() }),
                        GotravelText.cityRu(ticket.destinationCity?.takeIf { it.isNotBlank() })
                    ).joinToString(" → ").ifBlank { "Маршрут" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                text = listOfNotNull(
                    ticket.carrier?.takeIf { it.isNotBlank() },
                    ticket.number?.takeIf { it.isNotBlank() }?.let { "рейс $it" },
                    ticket.travelClass.travelClassRu()
                ).joinToString(" · ").ifBlank { ticket.type.ticketTypeRu() },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun TicketBottomBar(
    ticket: TicketDto,
    onShare: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Стоимость",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = ticket.price.asRub(ticket.currency),
                    fontSize = 21.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GotravelPrimaryButton(
                text = "Поделиться рейсом",
                onClick = onShare,
                leadingIcon = Icons.Outlined.Share
            )
        }
    }
}

@Composable
private fun TicketDetailSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(GotravelHeroHeight)
                .shimmer(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
        )
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .offset(y = (-28).dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .shimmer(RoundedCornerShape(24.dp))
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .shimmer(RoundedCornerShape(16.dp))
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .shimmer(RoundedCornerShape(16.dp))
                )
            }
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .shimmer(RoundedCornerShape(20.dp))
            )
        }
    }
}

private fun shareTicket(context: Context, ticket: TicketDto) {
    val route = listOfNotNull(
        GotravelText.cityRu(ticket.originCity?.takeIf { it.isNotBlank() }),
        GotravelText.cityRu(ticket.destinationCity?.takeIf { it.isNotBlank() })
    ).joinToString(" → ").ifBlank { "Билет GoTravel" }
    val lines = buildList {
        add(route)
        listOfNotNull(
            GotravelText.countryRu(ticket.originCountry?.takeIf { it.isNotBlank() }),
            GotravelText.countryRu(ticket.destinationCountry?.takeIf { it.isNotBlank() })
        ).distinct().takeIf { it.isNotEmpty() }?.let { add(it.joinToString(" → ")) }
        add("${ticket.type.ticketTypeRu()}${ticket.number?.let { ", рейс $it" }.orEmpty()}")
        ticket.departureAt?.takeIf { it.length >= 16 }?.let {
            add("Отправление: ${it.asDate()} ${it.asTime()}")
        }
        add("Цена: ${ticket.price.asRub(ticket.currency)}")
        ticket.id?.takeIf { it.isNotBlank() }?.let { add(GotravelDeepLink.ticketUrl(it)) }
        add("Найдено в приложении GoTravel")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, route)
        putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n"))
    }
    context.startActivity(Intent.createChooser(intent, "Поделиться рейсом"))
}
