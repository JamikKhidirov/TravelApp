package com.example.gotravel.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelImages
import com.example.gotravel.common.GotravelTag
import com.example.gotravel.common.GotravelText
import com.example.gotravel.common.ShimmerBlock
import com.example.gotravel.common.rememberPressScale
import com.example.gotravel.common.asRub
import com.example.gotravel.common.asShortDate
import com.example.gotravel.common.asTime
import com.example.gotravel.common.daysRu
import com.example.gotravel.common.revealOnAppear
import com.example.gotravel.common.nightsRu
import com.example.gotravel.common.pluralRu
import com.example.gotravel.common.ticketTypeRu
import com.example.gotravel.common.travelClassRu
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.TicketDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.VoucherDto

/*
 * Крупные карточки для главной ленты GoTravel.
 *
 * Обложки каталога (ссылки picsum.photos) детерминированно заменяются
 * на фирменные иллюстрации, вшитые в APK: они рисуются мгновенно, без сети
 * и без shimmer. Если сервер отдаст собственную ссылку на фото — её грузит
 * Coil (SubcomposeAsyncImage) с shimmer при загрузке и заглушкой при ошибке.
 * Поверх фото используется затемнение только для читаемости белого текста.
 */

private val PhotoInk = Color(0xFF101828)

@Composable
fun FeedImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = Icons.Outlined.Public,
    fallbackTint: Color = GotravelAccents.Blue,
    fallbackBackground: Color = GotravelAccents.BlueSoft
) {
    val resolved = remember(model) { GotravelImages.coverModel(model) }
    // Всегда есть локальная обложка: она рисуется, пока Coil грузит фото,
    // и если ссылки нет или внешний URL не загрузился. Битых картинок не бывает.
    val fallbackRes = remember(model, contentDescription) {
        GotravelImages.fallbackCover(model, contentDescription)
    }
    val dataModel: Any = when {
        resolved == null -> fallbackRes
        resolved is String && resolved.isBlank() -> fallbackRes
        else -> resolved
    }
    val context = LocalContext.current
    val imageLoader = remember(context) { GotravelImages.loader(context) }
    val request = remember(context, dataModel) {
        ImageRequest.Builder(context)
            .data(dataModel)
            .crossfade(220)
            .build()
    }

    // Все обложки (и локальные, и сетевые) идут через Coil: единый кэш,
    // плавный crossfade и моментальный fallback из bundled-фото.
    SubcomposeAsyncImage(
        model = request,
        contentDescription = contentDescription,
        imageLoader = imageLoader,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = {
            if (dataModel is Int) {
                Image(
                    painter = painterResource(dataModel),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ShimmerBlock(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(0.dp)
                )
            }
        },
        error = {
            Image(
                painter = painterResource(fallbackRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    )
}

@Composable
fun DestinationPosterCard(
    destination: DestinationDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .width(176.dp)
            .height(220.dp)
            .revealOnAppear()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            FeedImage(
                model = destination.imageUrl,
                contentDescription = GotravelText.cityRu(destination.name),
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.06f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )

            destination.rating?.let { rating ->
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.94f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = GotravelAccents.Star,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = String.format(java.util.Locale.US, "%.1f", rating),
                            color = PhotoInk,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 3.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Text(
                    text = GotravelText.cityRu(destination.name) ?: "Направление",
                    color = Color.White,
                    fontSize = 17.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = GotravelText.placeLine(destination.country, destination.city),
                    color = Color.White.copy(alpha = 0.82f),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )

                if (destination.priceFrom != null) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "от",
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(end = 4.dp, bottom = 1.dp)
                        )
                        Text(
                            text = destination.priceFrom.asRub(destination.currency),
                            color = Color.White,
                            fontSize = 14.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TourPosterCard(
    tour: TourDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .revealOnAppear()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
            ) {
                FeedImage(
                    model = tour.imageUrl,
                    contentDescription = GotravelText.tourTitle(tour.title),
                    modifier = Modifier.fillMaxSize(),
                    fallbackIcon = Icons.Outlined.Luggage,
                    fallbackTint = GotravelAccents.Violet,
                    fallbackBackground = GotravelAccents.VioletSoft
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.18f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.22f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tour.durationDays?.takeIf { it > 0 }?.let { days ->
                        PhotoPill("$days дн.")
                    }
                    tour.startDate?.let { date ->
                        PhotoPill(date.asShortDate())
                    }
                }

                if (tour.available == false) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.94f)
                    ) {
                        Text(
                            text = "Мест нет",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = GotravelText.tourTitle(tour.title) ?: "Тур",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                tour.description?.takeIf { it.isNotBlank() }?.let { description ->
                    Text(
                        text = GotravelText.localizeCatalogText(description) ?: description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val durationText = tour.durationDays?.takeIf { it > 0 }?.let { days ->
                            "$days ${pluralRu(days, "день", "дня", "дней")}"
                        }
                        val datesText = tour.startDate?.let { start ->
                            "${start.asShortDate()} — ${tour.endDate.asShortDate()}"
                        }
                        Text(
                            text = listOfNotNull(durationText, datesText)
                                .joinToString(" · ")
                                .ifBlank { daysRu(tour.durationDays) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tour.price.asRub(tour.currency),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TicketPreviewCard(
    ticket: TicketDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = ticketAccent(ticket.type)
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .width(256.dp)
            .revealOnAppear()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    FeedImage(
                        model = GotravelImages.ticketCover(ticket),
                        contentDescription = GotravelText.cityRu(ticket.destinationCity) ?: ticket.type.ticketTypeRu(),
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(2.dp)
                            .size(19.dp)
                            .background(accent.soft, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = accent.icon,
                            contentDescription = null,
                            tint = accent.tint,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        text = ticket.type.ticketTypeRu(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = listOfNotNull(
                            ticket.carrier?.takeIf { it.isNotBlank() },
                            ticket.number?.takeIf { it.isNotBlank() }
                        ).joinToString(" · ").ifBlank { ticket.provider.orEmpty().ifBlank { "Рейс" } },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = ticket.price.asRub(ticket.currency),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = GotravelText.cityRu(ticket.originCity) ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ticket.departureAt.asTime(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = GotravelText.cityRu(ticket.destinationCity) ?: "—",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ticket.arrivalAt.asTime(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            val classRu = ticket.travelClass.travelClassRu()
            if (classRu != null || ticket.availableSeats != null) {
                Row(
                    modifier = Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (classRu != null) {
                        GotravelTag(
                            text = classRu,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ticket.availableSeats?.let { seats ->
                        GotravelTag(
                            text = "$seats мест",
                            containerColor = GotravelAccents.GreenSoft,
                            contentColor = GotravelAccents.Green
                        )
                    }
                }
            }
        }
    }
}

/**
 * Компактная карточка тура для горизонтальных подборок («Рекомендуем»)
 * на главной и в списке туров.
 */
@Composable
fun FeaturedTourCard(
    tour: TourDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .width(236.dp)
            .revealOnAppear()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
            ) {
                FeedImage(
                    model = tour.imageUrl,
                    contentDescription = GotravelText.tourTitle(tour.title),
                    modifier = Modifier.fillMaxSize(),
                    fallbackIcon = Icons.Outlined.Luggage,
                    fallbackTint = GotravelAccents.Violet,
                    fallbackBackground = GotravelAccents.VioletSoft
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.18f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.26f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tour.durationDays?.takeIf { it > 0 }?.let { days ->
                        PhotoPill(daysRu(days))
                    }
                    if (tour.available == false) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.White.copy(alpha = 0.94f)
                        ) {
                            Text(
                                text = "Мест нет",
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = GotravelText.tourTitle(tour.title) ?: "Тур",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = tour.startDate?.let { "Старт ${it.asShortDate()}" } ?: "Даты уточняются",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 5.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tour.price.asRub(tour.currency),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Карточка готового предложения (ваучера): ночи, включённые услуги и цена.
 */
@Composable
fun VoucherPreviewCard(
    voucher: VoucherDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = modifier
            .width(268.dp)
            .revealOnAppear()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            ) {
                FeedImage(
                    model = voucher.imageUrl,
                    contentDescription = GotravelText.voucherTitleRu(voucher.title),
                    modifier = Modifier.fillMaxSize(),
                    fallbackIcon = Icons.Outlined.LocalOffer,
                    fallbackTint = GotravelAccents.Amber,
                    fallbackBackground = GotravelAccents.AmberSoft
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.24f)
                                )
                            )
                        )
                )
                voucher.durationNights?.takeIf { it > 0 }?.let { nights ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.94f)
                    ) {
                        Text(
                            text = nightsRu(nights),
                            color = PhotoInk,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                voucher.price?.let { price ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.94f)
                    ) {
                        Text(
                            text = price.asRub(voucher.currency),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = GotravelText.voucherTitleRu(voucher.title) ?: "Готовое предложение",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val included = buildList {
                    if (voucher.includesFlight == true) add("Перелёт")
                    if (voucher.includesHotel == true) add("Отель")
                    if (voucher.includesMeal == true) add("Питание")
                }
                if (included.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        included.forEach { label ->
                            GotravelTag(
                                text = label,
                                containerColor = GotravelAccents.GreenSoft,
                                contentColor = GotravelAccents.Green
                            )
                        }
                    }
                }
                voucher.description?.takeIf { it.isNotBlank() }?.let { description ->
                    Text(
                        text = GotravelText.localizeCatalogText(description) ?: description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoPill(text: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.White.copy(alpha = 0.94f)
    ) {
        Text(
            text = text,
            color = PhotoInk,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
