package com.example.gotravel.vouchers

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WifiOff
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.DetailFactRow
import com.example.gotravel.common.DetailFactTile
import com.example.gotravel.common.DetailHeroBadge
import com.example.gotravel.common.DetailSectionTitle
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelDeepLink
import com.example.gotravel.common.GotravelHeroHeight
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTag
import com.example.gotravel.common.GotravelText
import com.example.gotravel.common.asRub
import com.example.gotravel.common.nightsRu
import com.example.gotravel.common.shimmer
import com.example.gotravel.components.DestinationCard
import com.example.gotravel.components.FeedImage
import com.example.gotravel.components.FeaturedTourCard
import com.example.gotravel.components.VoucherPreviewCard
import com.example.network.gotravel.dto.VoucherDto

/**
 * Детальный экран готового предложения (ваучера):
 *  - обложка с ценой и количеством ночей;
 *  - состав пакета (перелёт / отель / питание);
 *  - описание, направление, туры направления и другие предложения.
 */
@Composable
fun VoucherDetailScreen(
    voucherId: String,
    onBack: () -> Unit,
    onOpenTour: (String) -> Unit,
    onOpenVoucher: (String) -> Unit,
    onOpenDestination: (destinationId: String, city: String?) -> Unit,
    onOpenTours: (destinationId: String?, city: String?) -> Unit,
    viewModel: VoucherDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(voucherId) { viewModel.start(voucherId) }

    val voucher = uiState.voucher

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (voucher != null) {
                VoucherBottomBar(
                    voucher = voucher,
                    hasDestination = !voucher.destinationId.isNullOrBlank(),
                    onOpenTours = {
                        onOpenTours(
                            voucher.destinationId,
                            uiState.destination?.city ?: uiState.destination?.name
                        )
                    }
                )
            }
        }
    ) { padding ->
        val bottomInset = padding.calculateBottomPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isLoading && voucher == null -> VoucherDetailSkeleton()

                uiState.error != null && voucher == null -> ErrorState(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::retry,
                    modifier = Modifier.padding(top = 72.dp)
                )

                voucher != null -> VoucherDetailContent(
                    voucher = voucher,
                    uiState = uiState,
                    bottomInset = bottomInset,
                    onOpenTour = onOpenTour,
                    onOpenVoucher = onOpenVoucher,
                    onOpenDestination = onOpenDestination,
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
                com.example.gotravel.common.DetailCircleButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    onClick = onBack
                )
                if (voucher != null) {
                    com.example.gotravel.common.DetailCircleButton(
                        icon = Icons.Outlined.Share,
                        contentDescription = "Поделиться",
                        onClick = { shareVoucher(context, voucher, uiState.destination?.name) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VoucherDetailContent(
    voucher: VoucherDto,
    uiState: VoucherDetailUiState,
    bottomInset: androidx.compose.ui.unit.Dp,
    onOpenTour: (String) -> Unit,
    onOpenVoucher: (String) -> Unit,
    onOpenDestination: (destinationId: String, city: String?) -> Unit,
    onOpenTours: (destinationId: String?, city: String?) -> Unit
) {
    val scrollState = rememberScrollState()
    val parallax by remember { derivedStateOf { scrollState.value * 0.42f } }
    val destination = uiState.destination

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
                model = voucher.imageUrl,
                contentDescription = GotravelText.voucherTitleRu(voucher.title),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = parallax
                        scaleX = 1.08f
                        scaleY = 1.08f
                    },
                fallbackIcon = Icons.Outlined.LocalOffer,
                fallbackTint = GotravelAccents.Amber,
                fallbackBackground = GotravelAccents.AmberSoft
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.38f),
                            0.28f to Color.Transparent,
                            0.52f to Color.Transparent,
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
                        icon = Icons.Outlined.LocalOffer,
                        iconTint = Color(0xFFFFD37A),
                        text = "Готовое предложение"
                    )
                    voucher.durationNights?.takeIf { it > 0 }?.let { nights ->
                        DetailHeroBadge(
                            icon = Icons.Outlined.Schedule,
                            text = nightsRu(nights)
                        )
                    }
                }

                Text(
                    text = GotravelText.voucherTitleRu(voucher.title) ?: "Готовое предложение",
                    color = Color.White,
                    fontSize = 28.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 12.dp)
                )

                val location = destination?.let { dest ->
                    listOfNotNull(
                        GotravelText.cityRu(dest.name?.takeIf { it.isNotBlank() } ?: dest.city),
                        GotravelText.countryRu(dest.country?.takeIf { it.isNotBlank() })
                    ).distinct().joinToString(", ")
                }.orEmpty()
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
            val includedCount = listOf(
                voucher.includesFlight == true,
                voucher.includesHotel == true,
                voucher.includesMeal == true
            ).count { it }

            DetailFactRow {
                DetailFactTile(
                    icon = Icons.Outlined.LocalOffer,
                    label = "Стоимость",
                    value = voucher.price.asRub(voucher.currency),
                    tint = MaterialTheme.colorScheme.primary,
                    soft = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f)
                )
                DetailFactTile(
                    icon = Icons.Outlined.Schedule,
                    label = "Длительность",
                    value = voucher.durationNights?.takeIf { it > 0 }
                        ?.let { nightsRu(it) } ?: "Не указана",
                    tint = GotravelAccents.Violet,
                    soft = GotravelAccents.VioletSoft,
                    modifier = Modifier.weight(1f)
                )
                DetailFactTile(
                    icon = Icons.Outlined.CheckCircle,
                    label = "Включено",
                    value = "$includedCount из 3",
                    tint = GotravelAccents.Green,
                    soft = GotravelAccents.GreenSoft,
                    modifier = Modifier.weight(1f)
                )
            }

            // --- Что входит в пакет
            DetailSectionTitle(
                title = "Что входит в пакет",
                subtitle = "Состав готового предложения"
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(6.dp)) {
                    PackageFeatureRow(
                        icon = Icons.Outlined.Flight,
                        title = "Перелёт",
                        subtitle = if (voucher.includesFlight == true) {
                            "Авиаперелёт включён в стоимость"
                        } else {
                            "Перелёт не входит в пакет"
                        },
                        included = voucher.includesFlight == true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    PackageFeatureRow(
                        icon = Icons.Outlined.Hotel,
                        title = "Проживание",
                        subtitle = if (voucher.includesHotel == true) {
                            "Отель включён в стоимость"
                        } else {
                            "Отель не входит в пакет"
                        },
                        included = voucher.includesHotel == true
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    PackageFeatureRow(
                        icon = Icons.Outlined.Restaurant,
                        title = "Питание",
                        subtitle = if (voucher.includesMeal == true) {
                            "Питание включено в стоимость"
                        } else {
                            "Питание не входит в пакет"
                        },
                        included = voucher.includesMeal == true
                    )
                }
            }

            // --- Об предложении
            val description = GotravelText.localizeCatalogText(voucher.description)
                ?.takeIf { it.isNotBlank() }
            if (description != null) {
                DetailSectionTitle(title = "Об предложении")
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                    lineHeight = 23.sp
                )
            }

            // --- Направление
            val destinationId = destination?.id?.takeIf { it.isNotBlank() }
                ?: voucher.destinationId?.takeIf { it.isNotBlank() }
            if (destination != null && destinationId != null) {
                val destinationCity = destination.city?.takeIf { it.isNotBlank() }
                    ?: destination.name
                DetailSectionTitle(
                    title = "Направление",
                    subtitle = "Где действует предложение",
                    actionText = "Все туры",
                    onAction = { onOpenTours(destinationId, destinationCity) }
                )
                DestinationCard(
                    destination = destination,
                    onClick = { onOpenDestination(destinationId, destinationCity) }
                )
            }

            // --- Туры направления
            if (uiState.tours.isNotEmpty()) {
                DetailSectionTitle(
                    title = "Туры направления",
                    subtitle = "Можно совместить с готовым предложением"
                )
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
            }

            // --- Другие предложения
            if (uiState.otherVouchers.isNotEmpty()) {
                DetailSectionTitle(
                    title = "Другие предложения",
                    subtitle = "Ещё пакеты этого направления"
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.otherVouchers,
                        key = { it.id ?: it.hashCode().toString() }
                    ) { other ->
                        VoucherPreviewCard(
                            voucher = other,
                            onClick = { other.id?.let(onOpenVoucher) }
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
                GotravelTag(
                    text = "Данные каталога GoTravel",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val createdAt = voucher.createdAt?.takeIf { it.isNotBlank() }
                if (createdAt != null) {
                    GotravelTag(
                        text = "Обновлено ${createdAt.take(10)}",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PackageFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    included: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    if (included) GotravelAccents.GreenSoft else MaterialTheme.colorScheme.surfaceVariant,
                    RoundedCornerShape(12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (included) GotravelAccents.Green else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        Icon(
            imageVector = if (included) Icons.Outlined.CheckCircle else Icons.Outlined.WifiOff,
            contentDescription = if (included) "Включено" else "Не включено",
            tint = if (included) GotravelAccents.Green else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(21.dp)
        )
    }
}

@Composable
private fun VoucherBottomBar(
    voucher: VoucherDto,
    hasDestination: Boolean,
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
                    text = "Стоимость пакета",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = voucher.price.asRub(voucher.currency),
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
                enabled = hasDestination,
                leadingIcon = Icons.AutoMirrored.Filled.ArrowForward
            )
        }
    }
}

@Composable
private fun VoucherDetailSkeleton() {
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
                    .height(180.dp)
                    .shimmer(RoundedCornerShape(20.dp))
            )
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .shimmer(RoundedCornerShape(20.dp))
            )
        }
    }
}

private fun shareVoucher(context: Context, voucher: VoucherDto, destinationName: String?) {
    val title = GotravelText.voucherTitleRu(voucher.title) ?: "Готовое предложение GoTravel"
    val lines = buildList {
        add(title)
        GotravelText.cityRu(destinationName?.takeIf { it.isNotBlank() })
            ?.let { add("Направление: $it") }
        voucher.durationNights?.takeIf { it > 0 }?.let { add("Длительность: ${nightsRu(it)}") }
        add("Цена: ${voucher.price.asRub(voucher.currency)}")
        GotravelText.localizeCatalogText(voucher.description)?.takeIf { it.isNotBlank() }?.let { add(it) }
        voucher.id?.takeIf { it.isNotBlank() }?.let { add(GotravelDeepLink.voucherUrl(it)) }
        add("Найдено в приложении GoTravel")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, lines.joinToString("\n"))
    }
    context.startActivity(Intent.createChooser(intent, "Поделиться предложением"))
}
