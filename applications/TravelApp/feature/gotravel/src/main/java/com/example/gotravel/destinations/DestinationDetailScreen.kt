package com.example.gotravel.destinations

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.DetailCircleButton
import com.example.gotravel.common.DetailFactRow
import com.example.gotravel.common.DetailFactTile
import com.example.gotravel.common.DetailHeroBadge
import com.example.gotravel.common.DetailSectionTitle
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelDeepLink
import com.example.gotravel.common.GotravelHeroHeight
import com.example.gotravel.common.GotravelText
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.asRub
import com.example.gotravel.common.asShortDate
import com.example.gotravel.common.shimmer
import com.example.gotravel.components.FeedImage
import com.example.gotravel.components.FeaturedTourCard
import com.example.gotravel.components.TicketPreviewCard
import com.example.gotravel.components.VoucherPreviewCard
import com.example.network.gotravel.dto.DestinationDto
import java.util.Locale

/**
 * Детальный экран направления — «город как направление»:
 *  - обложка с рейтингом и ценой «от»;
 *  - описание, факты, туры, готовые предложения и билеты в город;
 *  - нижняя кнопка ведёт в полный список туров направления.
 */
@Composable
fun DestinationDetailScreen(
    destinationId: String,
    cityHint: String?,
    onBack: () -> Unit,
    onOpenTour: (String) -> Unit,
    onOpenVoucher: (String) -> Unit,
    onOpenTicket: (String) -> Unit,
    onOpenTours: (destinationId: String?, city: String?) -> Unit,
    viewModel: DestinationDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current

    LaunchedEffect(destinationId) { viewModel.start(destinationId) }

    val destination = uiState.destination
    val city = destination?.city?.takeIf { it.isNotBlank() }
        ?: destination?.name?.takeIf { it.isNotBlank() }
        ?: cityHint

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (destination != null) {
                DestinationBottomBar(
                    destination = destination,
                    onOpenTours = { onOpenTours(destinationId, city) }
                )
            }
        }
    ) { padding ->
        val bottomInset = padding.calculateBottomPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isLoading && destination == null -> DestinationDetailSkeleton()

                uiState.error != null && destination == null -> ErrorState(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::retry,
                    modifier = Modifier.padding(top = 72.dp)
                )

                destination != null -> DestinationDetailContent(
                    destination = destination,
                    uiState = uiState,
                    bottomInset = bottomInset,
                    onOpenTour = onOpenTour,
                    onOpenVoucher = onOpenVoucher,
                    onOpenTicket = onOpenTicket,
                    onOpenTours = onOpenTours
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
                if (destination != null) {
                    DetailCircleButton(
                        icon = Icons.Outlined.Share,
                        contentDescription = "Поделиться",
                        onClick = { shareDestination(context, destination) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DestinationDetailContent(
    destination: DestinationDto,
    uiState: DestinationDetailUiState,
    bottomInset: androidx.compose.ui.unit.Dp,
    onOpenTour: (String) -> Unit,
    onOpenVoucher: (String) -> Unit,
    onOpenTicket: (String) -> Unit,
    onOpenTours: (destinationId: String?, city: String?) -> Unit
) {
    val scrollState = rememberScrollState()
    val parallax by remember { derivedStateOf { scrollState.value * 0.42f } }
    val city = destination.city?.takeIf { it.isNotBlank() }
    val title = GotravelText.cityRu(destination.name)?.takeIf { it.isNotBlank() }
        ?: GotravelText.cityRu(city)
        ?: "Направление"
    val location = listOfNotNull(
        GotravelText.cityRu(city)?.takeIf { it.isNotBlank() },
        GotravelText.countryRu(destination.country)?.takeIf { it.isNotBlank() }
    ).distinct().joinToString(", ")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = bottomInset + 20.dp)
    ) {
        // ------------------------------------------------------------- HERO
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(GotravelHeroHeight)
                .clipToBounds()
        ) {
            FeedImage(
                model = destination.imageUrl,
                contentDescription = title,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = parallax
                        scaleX = 1.08f
                        scaleY = 1.08f
                    },
                fallbackIcon = Icons.Outlined.Place,
                fallbackTint = GotravelAccents.Blue
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.38f),
                            0.28f to Color.Transparent,
                            0.5f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.82f)
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 116.dp, bottom = 46.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DetailHeroBadge(
                        icon = Icons.Outlined.Place,
                        text = "Направление"
                    )
                    destination.rating?.takeIf { it > 0 }?.let { rating ->
                        DetailHeroBadge(
                            icon = Icons.Filled.Star,
                            iconTint = GotravelAccents.Star,
                            text = String.format(Locale.US, "%.1f", rating)
                        )
                    }
                    destination.priceFrom?.takeIf { it > 0 }?.let { price ->
                        DetailHeroBadge(
                            icon = Icons.Outlined.LocalOffer,
                            text = "от ${price.asRub(destination.currency)}"
                        )
                    }
                }

                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 28.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 12.dp)
                )

                if (location.isNotBlank()) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Place,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = location,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 5.dp)
                        )
                    }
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
            DetailFactRow {
                DetailFactTile(
                    icon = Icons.Filled.Star,
                    label = "Рейтинг",
                    value = destination.rating?.takeIf { it > 0 }
                        ?.let { String.format(Locale.US, "%.1f из 5", it) }
                        ?: "Нет оценок",
                    tint = GotravelAccents.Amber,
                    soft = GotravelAccents.AmberSoft,
                    modifier = Modifier.weight(1f)
                )
                DetailFactTile(
                    icon = Icons.Outlined.LocalOffer,
                    label = "Цена от",
                    value = destination.priceFrom?.takeIf { it > 0 }
                        ?.let { it.asRub(destination.currency) }
                        ?: "Не указана",
                    tint = GotravelAccents.Blue,
                    soft = GotravelAccents.BlueSoft,
                    modifier = Modifier.weight(1f)
                )
                DetailFactTile(
                    icon = Icons.Outlined.CalendarMonth,
                    label = "Туров",
                    value = uiState.tours.size.toString(),
                    tint = GotravelAccents.Green,
                    soft = GotravelAccents.GreenSoft,
                    modifier = Modifier.weight(1f)
                )
            }

            val description = GotravelText.localizeCatalogText(destination.description)
                ?.takeIf { it.isNotBlank() }
            if (description != null) {
                DetailSectionTitle(title = "О направлении")
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                    lineHeight = 23.sp
                )
            }

            // --- Туры направления
            DetailSectionTitle(
                title = "Туры направления",
                subtitle = if (uiState.tours.isNotEmpty()) {
                    "Найдено в каталоге: ${uiState.tours.size}"
                } else {
                    "Подборка из каталога"
                },
                actionText = "Все туры",
                onAction = { onOpenTours(destination.id, city) }
            )
            if (uiState.tours.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.tours,
                        key = { it.id ?: it.hashCode().toString() }
                    ) { tour ->
                        FeaturedTourCard(
                            tour = tour,
                            onClick = { tour.id?.let(onOpenTour) }
                        )
                    }
                }
            } else {
                DestinationEmptyHint(
                    text = "Для этого направления пока нет туров в каталоге"
                )
            }

            // --- Готовые предложения
            if (uiState.vouchers.isNotEmpty()) {
                DetailSectionTitle(
                    title = "Готовые предложения",
                    subtitle = "Пакеты с перелётом, отелем и питанием"
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.vouchers,
                        key = { it.id ?: it.hashCode().toString() }
                    ) { voucher ->
                        VoucherPreviewCard(
                            voucher = voucher,
                            onClick = { voucher.id?.let(onOpenVoucher) }
                        )
                    }
                }
            }

            // --- Пакеты города (агрегированная ручка /cities/{city}/packages)
            uiState.packages?.let { pkg ->
                val pkgCity = GotravelText.cityRu(pkg.city?.takeIf { it.isNotBlank() } ?: city)
                if (pkgCity != null) {
                    DetailSectionTitle(
                        title = "Пакеты города",
                        subtitle = "Город: $pkgCity · сводка предложений"
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            PackageCount("Направлений", pkg.destinations?.size ?: 0)
                            PackageCount("Туров", pkg.tours?.size ?: 0)
                            PackageCount("Предложений", pkg.vouchers?.size ?: 0)
                            PackageCount("Билетов", pkg.tickets?.size ?: 0)
                        }
                    }
                }
            }

            // --- Билеты в город
            if (uiState.tickets.isNotEmpty()) {
                DetailSectionTitle(
                    title = "Билеты в город",
                    subtitle = GotravelText.cityRu(city)?.let { "Рейсы до $it" } ?: "Рейсы до направления"
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.tickets,
                        key = { it.id ?: it.hashCode().toString() }
                    ) { ticket ->
                        TicketPreviewCard(
                            ticket = ticket,
                            onClick = { ticket.id?.let(onOpenTicket) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DestinationChip(
                    text = GotravelText.countryRu(destination.country)?.takeIf { it.isNotBlank() }
                        ?: "Каталог GoTravel"
                )
                destination.updatedAt?.takeIf { it.length >= 10 }?.let { updated ->
                    DestinationChip(text = "Обновлено ${updated.asShortDate()}")
                }
            }
        }
    }
}

@Composable
private fun PackageCount(label: String, count: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DestinationChip(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun DestinationEmptyHint(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}

@Composable
private fun DestinationBottomBar(
    destination: DestinationDto,
    onOpenTours: () -> Unit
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
                    text = "Цена от",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = destination.priceFrom?.takeIf { it > 0 }
                        ?.let { it.asRub(destination.currency) } ?: "По запросу",
                    fontSize = 21.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            GotravelPrimaryButton(
                text = "Смотреть туры",
                onClick = onOpenTours,
                leadingIcon = Icons.AutoMirrored.Filled.ArrowForward
            )
        }
    }
}

@Composable
private fun DestinationDetailSkeleton() {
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(84.dp)
                            .shimmer(RoundedCornerShape(16.dp))
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .shimmer(RoundedCornerShape(20.dp))
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .shimmer(RoundedCornerShape(20.dp))
            )
        }
    }
}

private fun shareDestination(context: Context, destination: DestinationDto) {
    val title = GotravelText.cityRu(destination.name?.takeIf { it.isNotBlank() })
        ?: GotravelText.cityRu(destination.city?.takeIf { it.isNotBlank() })
        ?: "Направление GoTravel"
    val lines = buildList {
        add(title)
        listOfNotNull(
            GotravelText.cityRu(destination.city?.takeIf { it.isNotBlank() }),
            GotravelText.countryRu(destination.country?.takeIf { it.isNotBlank() })
        ).distinct().takeIf { it.isNotEmpty() }?.let { add(it.joinToString(", ")) }
        destination.rating?.takeIf { it > 0 }?.let {
            add("Рейтинг: ${String.format(Locale.US, "%.1f", it)} из 5")
        }
        destination.priceFrom?.takeIf { it > 0 }?.let {
            add("Цены от ${it.asRub(destination.currency)}")
        }
        add(GotravelText.localizeCatalogText(destination.description).orEmpty())
        destination.id?.takeIf { it.isNotBlank() }?.let { add(GotravelDeepLink.destinationUrl(it)) }
        add("Найдено в приложении GoTravel")
    }.filter { it.isNotBlank() }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n"))
    }
    context.startActivity(Intent.createChooser(intent, "Поделиться направлением"))
}
