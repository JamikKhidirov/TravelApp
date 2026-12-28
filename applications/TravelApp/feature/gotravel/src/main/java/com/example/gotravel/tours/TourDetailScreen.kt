package com.example.gotravel.tours

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gotravel.common.ErrorState
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelDeepLink
import com.example.gotravel.common.GotravelPrimaryButton
import com.example.gotravel.common.GotravelTag
import com.example.gotravel.common.GotravelText
import com.example.gotravel.common.GotravelTextField
import com.example.gotravel.common.GotravelTonalButton
import com.example.gotravel.common.IconTile
import com.example.gotravel.common.asDate
import com.example.gotravel.common.asRub
import com.example.gotravel.common.asShortDate
import com.example.gotravel.common.daysRu
import com.example.gotravel.common.nightsRu
import com.example.gotravel.common.pluralRu
import com.example.gotravel.common.rememberPressScale
import com.example.gotravel.common.shimmer
import com.example.gotravel.components.FeedImage
import com.example.network.gotravel.dto.DestinationDto
import com.example.network.gotravel.dto.ReviewDto
import com.example.network.gotravel.dto.TourDto
import com.example.network.gotravel.dto.VoucherDto
import java.util.Locale
import kotlin.math.roundToInt

/*
 * Экран детального просмотра тура GoTravel.
 *
 * Визуально это полноценная карточка предложения:
 *  - полноэкранная обложка с параллаксом, затемнением и плавающими кнопками
 *    «назад» / «поделиться»;
 *  - заголовок, направление, рейтинг и быстрые факты (длительность, даты, наличие);
 *  - описание, условия бронирования, карточка направления;
 *  - готовые предложения (ваучеры) и похожие туры;
 *  - отзывы со сводной оценкой, распределением по звёздам и формой отзыва;
 *  - закреплённая нижняя панель с ценой и кнопкой «В корзину» / «Открыть корзину».
 *
 * Все данные — из реальных ручек GoTravel, без выдуманных значений.
 */

private val DetailInk = Color(0xFF101828)
private val HeroHeight = 404.dp

@Composable
fun TourDetailScreen(
    tourId: String,
    onBack: () -> Unit,
    onLoginClick: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenTour: (tourId: String) -> Unit,
    onOpenDestination: (destinationId: String, city: String?) -> Unit,
    onOpenVoucher: (voucherId: String) -> Unit,
    viewModel: TourDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(tourId) { viewModel.start(tourId) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.syncAuth() }

    LaunchedEffect(uiState.message) {
        val message = uiState.message ?: return@LaunchedEffect
        if (uiState.requireLogin) {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "Войти"
            )
            viewModel.consumeMessage()
            if (result == SnackbarResult.ActionPerformed) onLoginClick()
        } else {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessage()
        }
    }

    val tour = uiState.tour

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (tour != null) {
                Column {
                    AnimatedVisibility(
                        visible = uiState.requireLogin,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        LoginRequiredBanner(
                            onLoginClick = onLoginClick,
                            onDismiss = viewModel::dismissLoginPrompt
                        )
                    }
                    BookingBar(
                        tour = tour,
                        isAddingToCart = uiState.isAddingToCart,
                        isInCart = uiState.isInCart,
                        onAddToCart = viewModel::addToCart,
                        onOpenCart = onOpenCart
                    )
                }
            }
        }
    ) { padding ->
        // Верхний отступ Scaffold игнорируем осознанно: обложка должна уходить
        // под статус-бар (edge-to-edge), а кнопки поверх неё получают statusBarsPadding.
        val bottomInset = padding.calculateBottomPadding()

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isLoading && tour == null -> DetailSkeleton()

                uiState.error != null && tour == null -> ErrorState(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::retry,
                    modifier = Modifier.padding(top = 72.dp)
                )

                tour != null -> TourDetailContent(
                    tour = tour,
                    uiState = uiState,
                    bottomInset = bottomInset,
                    onOpenDestination = onOpenDestination,
                    onOpenTour = onOpenTour,
                    onOpenVoucher = onOpenVoucher,
                    onLoginClick = onLoginClick,
                    onToggleReviewForm = viewModel::toggleReviewForm,
                    onRatingChange = viewModel::onRatingChange,
                    onCommentChange = viewModel::onCommentChange,
                    onSubmitReview = viewModel::submitReview,
                    onDeleteReview = viewModel::deleteReview
                )
            }

            // Плавающие кнопки поверх обложки: всегда на одном месте при скролле.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeroCircleButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Назад",
                    onClick = onBack
                )
                if (tour != null) {
                    HeroCircleButton(
                        icon = Icons.Outlined.Share,
                        contentDescription = "Поделиться",
                        onClick = {
                            shareTour(
                                context = context,
                                tour = tour,
                                destinationName = uiState.destination?.name
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.96f),
        contentColor = DetailInk,
        shadowElevation = 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun DetailSkeleton() {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HeroHeight)
                .shimmer(RoundedCornerShape(0.dp))
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.74f)
                    .height(24.dp)
                    .shimmer(RoundedCornerShape(8.dp))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .height(14.dp)
                    .shimmer(RoundedCornerShape(6.dp))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(92.dp)
                            .shimmer(RoundedCornerShape(18.dp))
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .shimmer(RoundedCornerShape(18.dp))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .shimmer(RoundedCornerShape(18.dp))
            )
        }
    }
}

@Composable
private fun TourDetailContent(
    tour: TourDto,
    uiState: TourDetailUiState,
    bottomInset: Dp,
    onOpenDestination: (destinationId: String, city: String?) -> Unit,
    onOpenTour: (tourId: String) -> Unit,
    onOpenVoucher: (voucherId: String) -> Unit,
    onLoginClick: () -> Unit,
    onToggleReviewForm: () -> Unit,
    onRatingChange: (Int) -> Unit,
    onCommentChange: (String) -> Unit,
    onSubmitReview: () -> Unit,
    onDeleteReview: (String) -> Unit
) {
    val scrollState = rememberScrollState()
    val parallax by remember {
        derivedStateOf { scrollState.value * 0.42f }
    }

    val reviews = uiState.reviews
    val averageRating = remember(reviews) {
        reviews.mapNotNull { it.rating }.takeIf { it.isNotEmpty() }?.average()
    }
    val destination = uiState.destination
    val available = tour.available != false

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = bottomInset)
    ) {
        // ------------------------------------------------------------------ HERO
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(HeroHeight)
                .clipToBounds()
        ) {
            FeedImage(
                model = tour.imageUrl,
                contentDescription = GotravelText.tourTitle(tour.title),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = parallax
                        scaleX = 1.08f
                        scaleY = 1.08f
                    },
                fallbackIcon = Icons.Outlined.Luggage,
                fallbackTint = GotravelAccents.Violet,
                fallbackBackground = GotravelAccents.VioletSoft
            )

            // Затемнение: сверху — под статус-бар и кнопки, снизу — под заголовок.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.36f),
                            0.28f to Color.Transparent,
                            0.52f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.80f)
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 112.dp, bottom = 46.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroBadge(
                        icon = Icons.Outlined.Schedule,
                        text = tour.durationDays
                            ?.takeIf { it > 0 }
                            ?.let { daysRu(it) }
                            ?: "Даты уточняются"
                    )
                    if (available) {
                        HeroBadge(
                            icon = Icons.Outlined.CheckCircle,
                            text = "Доступен",
                            iconTint = GotravelAccents.Green
                        )
                    } else {
                        HeroBadge(
                            icon = null,
                            text = "Мест нет",
                            textColor = MaterialTheme.colorScheme.error
                        )
                    }
                    if (averageRating != null) {
                        HeroBadge(
                            icon = Icons.Filled.Star,
                            iconTint = GotravelAccents.Star,
                            text = String.format(Locale.US, "%.1f", averageRating) +
                                " · ${reviews.size}"
                        )
                    }
                }

                Text(
                    text = GotravelText.tourTitle(tour.title) ?: "Тур",
                    color = Color.White,
                    fontSize = 28.sp,
                    lineHeight = 33.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 12.dp)
                )

                val location = listOfNotNull(
                    GotravelText.cityRu(
                        destination?.name?.takeIf { it.isNotBlank() } ?: destination?.city
                    ),
                    GotravelText.countryRu(destination?.country?.takeIf { it.isNotBlank() })
                ).distinct().joinToString(", ")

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

        // ----------------------------------------------------------- CONTENT SHEET
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-28).dp),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 28.dp)
            ) {
                QuickFactsCard(tour = tour)

                // --- О туре
                val tourDescription = GotravelText.localizeCatalogText(tour.description)
                    ?.takeIf { it.isNotBlank() }
                if (tourDescription != null) {
                    DetailSectionHeader(title = "О туре")
                    Text(
                        text = tourDescription,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f),
                        lineHeight = 23.sp
                    )
                }

                // --- Направление
                val destinationId = destination?.id?.takeIf { it.isNotBlank() }
                if (destination != null && destinationId != null) {
                    val destinationCity = destination.city?.takeIf { it.isNotBlank() }
                        ?: destination.name
                    DetailSectionHeader(
                        title = "Направление",
                        subtitle = "Где проходит тур",
                        actionText = "Туры города",
                        onAction = { onOpenDestination(destinationId, destinationCity) }
                    )
                    DestinationCard(
                        destination = destination,
                        onClick = { onOpenDestination(destinationId, destinationCity) }
                    )
                }

                // --- Условия
                DetailSectionHeader(title = "Условия бронирования")
                ConditionsCard(available = available)

                // --- Готовые предложения (ваучеры направления)
                if (uiState.vouchers.isNotEmpty()) {
                    DetailSectionHeader(
                        title = "Готовые предложения",
                        subtitle = "Пакеты с проживанием и перелётом"
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.vouchers,
                            key = { it.id ?: it.hashCode().toString() }
                        ) { voucher ->
                            VoucherCard(
                                voucher = voucher,
                                onClick = { voucher.id?.let(onOpenVoucher) }
                            )
                        }
                    }
                }

                // --- Похожие туры
                if (uiState.similarTours.isNotEmpty()) {
                    DetailSectionHeader(
                        title = "Похожие туры",
                        subtitle = "Ещё варианты для вдохновения"
                    )
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            items = uiState.similarTours,
                            key = { it.id ?: it.hashCode().toString() }
                        ) { similar ->
                            SimilarTourCard(
                                tour = similar,
                                onClick = { similar.id?.let(onOpenTour) }
                            )
                        }
                    }
                }

                // --- Отзывы
                DetailSectionHeader(
                    title = "Отзывы",
                    subtitle = if (reviews.isEmpty()) {
                        "Пока никто не оставил отзыв"
                    } else {
                        "${reviews.size} ${pluralRu(reviews.size, "отзыв", "отзыва", "отзывов")} " +
                            "от путешественников"
                    },
                    actionText = if (uiState.isReviewFormOpen) "Свернуть" else "Написать отзыв",
                    onAction = onToggleReviewForm
                )

                if (averageRating != null) {
                    ReviewsSummaryCard(reviews = reviews, average = averageRating)
                }

                AnimatedVisibility(
                    visible = uiState.isReviewFormOpen,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Box(modifier = Modifier.padding(top = if (averageRating != null) 12.dp else 0.dp)) {
                        ReviewFormCard(
                            rating = uiState.rating,
                            comment = uiState.comment,
                            isSubmitting = uiState.isSubmittingReview,
                            requireLogin = uiState.requireLogin,
                            onRatingChange = onRatingChange,
                            onCommentChange = onCommentChange,
                            onSubmit = onSubmitReview,
                            onLoginClick = onLoginClick
                        )
                    }
                }

                if (reviews.isEmpty()) {
                    if (!uiState.isReviewFormOpen) {
                        EmptyReviewsCard(
                            onWrite = onToggleReviewForm,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        reviews.forEach { review ->
                            val isMine = review.userId != null && review.userId == uiState.myUserId
                            ReviewItem(
                                review = review,
                                canDelete = isMine,
                                isDeleting = uiState.deletingReviewId != null &&
                                    uiState.deletingReviewId == review.id,
                                onDelete = { review.id?.let(onDeleteReview) }
                            )
                        }
                    }
                }

                Text(
                    text = "Данные о туре, цене и наличии загружены с сервера GoTravel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                )
            }
        }
    }
}

/* ------------------------------------------------------------------ HERO BADGES */

@Composable
private fun HeroBadge(
    icon: ImageVector?,
    text: String,
    textColor: Color = DetailInk,
    iconTint: Color = DetailInk
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = Color.White.copy(alpha = 0.94f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = text,
                color = textColor,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

/* --------------------------------------------------------------- QUICK FACTS */

@Composable
private fun QuickFactsCard(tour: TourDto) {
    val start = tour.startDate
    val end = tour.endDate
    val datesText = when {
        start.isNullOrBlank() -> "—"
        end.isNullOrBlank() -> start.asShortDate()
        else -> "${start.asShortDate()} — ${end.asShortDate()}"
    }
    val available = tour.available != false

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            QuickFact(
                icon = Icons.Outlined.Schedule,
                tint = GotravelAccents.Blue,
                background = GotravelAccents.BlueSoft,
                label = "Длительность",
                value = tour.durationDays?.takeIf { it > 0 }?.let { daysRu(it) } ?: "—",
                modifier = Modifier.weight(1f)
            )
            QuickFact(
                icon = Icons.Outlined.CalendarMonth,
                tint = GotravelAccents.Violet,
                background = GotravelAccents.VioletSoft,
                label = "Даты",
                value = datesText,
                modifier = Modifier.weight(1f)
            )
            QuickFact(
                icon = Icons.Outlined.ConfirmationNumber,
                tint = if (available) GotravelAccents.Green else MaterialTheme.colorScheme.error,
                background = if (available) GotravelAccents.GreenSoft else MaterialTheme.colorScheme.errorContainer,
                label = "Наличие",
                value = if (available) "Свободно" else "Мест нет",
                valueColor = if (available) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QuickFact(
    icon: ImageVector,
    tint: Color,
    background: Color,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconTile(
            icon = icon,
            tint = tint,
            background = background,
            size = 38.dp,
            iconSize = 19.dp,
            shape = RoundedCornerShape(12.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/* ----------------------------------------------------------- SECTION HEADER */

@Composable
private fun DetailSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 26.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        if (actionText != null && onAction != null) {
            Surface(
                onClick = onAction,
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

/* --------------------------------------------------------------- DESTINATION */

@Composable
private fun DestinationCard(
    destination: DestinationDto,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FeedImage(
                    model = destination.imageUrl,
                    contentDescription = GotravelText.cityRu(destination.name),
                    modifier = Modifier
                        .size(92.dp)
                        .clip(RoundedCornerShape(16.dp)),
                    fallbackIcon = Icons.Outlined.Public
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 14.dp)
                ) {
                    Text(
                        text = GotravelText.cityRu(
                            destination.name?.takeIf { it.isNotBlank() } ?: destination.city
                        ) ?: "Направление",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = GotravelText.placeLine(destination.country, destination.city)
                            .ifBlank { "Город и страна" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        destination.rating?.let { rating ->
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = GotravelAccents.Star,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f", rating),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 3.dp, end = 10.dp)
                            )
                        }
                        destination.priceFrom?.let { price ->
                            Text(
                                text = "от ${price.asRub(destination.currency)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(18.dp)
                )
            }

            val destinationDescription = GotravelText.localizeCatalogText(destination.description)
                ?.takeIf { it.isNotBlank() }
            if (destinationDescription != null) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Text(
                    text = destinationDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(
                        start = 14.dp,
                        end = 14.dp,
                        top = 10.dp,
                        bottom = 12.dp
                    )
                )
            }
        }
    }
}

/* ---------------------------------------------------------------- CONDITIONS */

@Composable
private fun ConditionsCard(available: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
            ConditionRow(
                icon = Icons.Outlined.EventAvailable,
                tint = GotravelAccents.Green,
                background = GotravelAccents.GreenSoft,
                title = if (available) "Свободное бронирование" else "Мест пока нет",
                subtitle = if (available) {
                    "Тур можно добавить в корзину и оформить заказ сразу после входа."
                } else {
                    "Когда места появятся, кнопка бронирования снова станет активной."
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ConditionRow(
                icon = Icons.Outlined.CreditCard,
                tint = GotravelAccents.Blue,
                background = GotravelAccents.BlueSoft,
                title = "Оплата после подтверждения",
                subtitle = "Сначала заказ в корзине, затем оплата в приложении — до оплаты заказ можно отменить."
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            ConditionRow(
                icon = Icons.Outlined.Lock,
                tint = GotravelAccents.Violet,
                background = GotravelAccents.VioletSoft,
                title = "Цена фиксируется",
                subtitle = "Стоимость тура сохраняется в корзине на момент добавления."
            )
        }
    }
}

@Composable
private fun ConditionRow(
    icon: ImageVector,
    tint: Color,
    background: Color,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        IconTile(
            icon = icon,
            tint = tint,
            background = background,
            size = 38.dp,
            iconSize = 19.dp,
            shape = RoundedCornerShape(12.dp)
        )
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
                lineHeight = 17.sp,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}

/* ------------------------------------------------------------------- VOUCHERS */

@Composable
private fun VoucherCard(
    voucher: VoucherDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.width(248.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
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
                                listOf(
                                    Color.Black.copy(alpha = 0.16f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.22f)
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
                            color = DetailInk,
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
                    overflow = TextOverflow.Ellipsis
                )
                voucher.description?.takeIf { it.isNotBlank() }?.let { description ->
                    Text(
                        text = GotravelText.localizeCatalogText(description) ?: description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                val included = buildList {
                    if (voucher.includesFlight == true) add("перелёт")
                    if (voucher.includesHotel == true) add("отель")
                    if (voucher.includesMeal == true) add("питание")
                }
                if (included.isNotEmpty()) {
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = GotravelAccents.Green,
                            modifier = Modifier
                                .padding(top = 1.dp)
                                .size(14.dp)
                        )
                        Text(
                            text = "Включено: ${included.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

/* -------------------------------------------------------------- SIMILAR TOURS */

@Composable
private fun SimilarTourCard(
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
            .width(232.dp)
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
                    .height(132.dp)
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
                                listOf(
                                    Color.Black.copy(alpha = 0.18f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.24f)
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
                        HeroBadge(icon = null, text = daysRu(days))
                    }
                    if (tour.available == false) {
                        HeroBadge(
                            icon = null,
                            text = "Мест нет",
                            textColor = MaterialTheme.colorScheme.error
                        )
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

/* -------------------------------------------------------------------- REVIEWS */

@Composable
private fun ReviewsSummaryCard(
    reviews: List<ReviewDto>,
    average: Double
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format(Locale.US, "%.1f", average),
                    fontSize = 40.sp,
                    lineHeight = 44.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    val rounded = average.roundToInt().coerceIn(0, 5)
                    repeat(5) { index ->
                        Icon(
                            imageVector = if (index < rounded) Icons.Filled.Star else Icons.Filled.StarBorder,
                            contentDescription = null,
                            tint = if (index < rounded) {
                                GotravelAccents.Star
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                Text(
                    text = "${reviews.size} ${pluralRu(reviews.size, "отзыв", "отзыва", "отзывов")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (star in 5 downTo 1) {
                    val count = reviews.count { (it.rating ?: 0) == star }
                    val fraction = count.toFloat() / reviews.size
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = star.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(12.dp)
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .background(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    RoundedCornerShape(3.dp)
                                )
                        ) {
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(6.dp)
                                        .background(GotravelAccents.Star, RoundedCornerShape(3.dp))
                                )
                            }
                        }
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyReviewsCard(
    onWrite: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            IconTile(
                icon = Icons.Outlined.RateReview,
                tint = GotravelAccents.Blue,
                background = GotravelAccents.BlueSoft,
                size = 48.dp,
                iconSize = 24.dp
            )
            Text(
                text = "Пока нет отзывов",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                text = "Станьте первым, кто поделится впечатлениями об этом туре",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            GotravelTonalButton(
                text = "Оставить отзыв",
                onClick = onWrite,
                modifier = Modifier.padding(top = 14.dp)
            )
        }
    }
}

@Composable
private fun ReviewFormCard(
    rating: Int,
    comment: String,
    isSubmitting: Boolean,
    requireLogin: Boolean,
    onRatingChange: (Int) -> Unit,
    onCommentChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onLoginClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = Icons.Outlined.RateReview,
                    tint = GotravelAccents.Blue,
                    background = GotravelAccents.BlueSoft,
                    size = 40.dp,
                    iconSize = 20.dp,
                    shape = RoundedCornerShape(13.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        text = "Оставить отзыв",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Ваша оценка и впечатления от тура",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = "Ваша оценка",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 14.dp)
            )
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                (1..5).forEach { star ->
                    Icon(
                        imageVector = if (star <= rating) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = "Оценка $star",
                        tint = if (star <= rating) {
                            GotravelAccents.Star
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { onRatingChange(star) }
                            .padding(6.dp)
                    )
                }
                Text(
                    text = ratingLabel(rating),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            GotravelTextField(
                value = comment,
                onValueChange = onCommentChange,
                placeholder = "Поделитесь впечатлениями о туре",
                singleLine = false,
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
            Text(
                text = "${comment.length} / 1000",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, end = 4.dp)
            )

            if (requireLogin) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Войдите, чтобы опубликовать отзыв",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp)
                    )
                    TextButton(onClick = onLoginClick) {
                        Text(
                            text = "Войти",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            GotravelPrimaryButton(
                text = if (isSubmitting) "Отправляем…" else "Отправить отзыв",
                onClick = onSubmit,
                loading = isSubmitting,
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
            )
        }
    }
}

private fun ratingLabel(rating: Int): String = when (rating) {
    5 -> "Отлично"
    4 -> "Хорошо"
    3 -> "Нормально"
    2 -> "Так себе"
    else -> "Плохо"
}

@Composable
private fun ReviewItem(
    review: ReviewDto,
    canDelete: Boolean = false,
    isDeleting: Boolean = false,
    onDelete: () -> Unit = {}
) {
    val rating = review.rating?.coerceIn(0, 5) ?: 0
    val palette = listOf(
        GotravelAccents.Blue to GotravelAccents.BlueSoft,
        GotravelAccents.Violet to GotravelAccents.VioletSoft,
        GotravelAccents.Pink to GotravelAccents.PinkSoft,
        GotravelAccents.Green to GotravelAccents.GreenSoft,
        GotravelAccents.Amber to GotravelAccents.AmberSoft
    )
    val accent = palette[(review.userId?.hashCode()?.let { kotlin.math.abs(it) } ?: 0) % palette.size]

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(accent.second, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = accent.first,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        text = "Путешественник",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        repeat(5) { index ->
                            Icon(
                                imageVector = if (index < rating) {
                                    Icons.Filled.Star
                                } else {
                                    Icons.Filled.StarBorder
                                },
                                contentDescription = null,
                                tint = if (index < rating) {
                                    GotravelAccents.Star
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Text(
                    text = review.createdAt.asDate(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        enabled = !isDeleting,
                        modifier = Modifier.padding(start = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Удалить отзыв",
                            tint = MaterialTheme.colorScheme.error.copy(
                                alpha = if (isDeleting) 0.4f else 0.9f
                            ),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            val reviewComment = review.comment?.takeIf { it.isNotBlank() }
            if (reviewComment != null) {
                Text(
                    text = reviewComment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
    }
}

/* --------------------------------------------------------- LOGIN PROMPT BANNER */

@Composable
private fun LoginRequiredBanner(
    onLoginClick: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            ) {
                Text(
                    text = "Нужен вход в аккаунт",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Войдите, чтобы бронировать туры и оставлять отзывы",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                onClick = onLoginClick,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text(
                    text = "Войти",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                )
            }
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Скрыть",
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                modifier = Modifier
                    .padding(start = 2.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .padding(9.dp)
            )
        }
    }
}

/* ---------------------------------------------------------------- BOOKING BAR */

@Composable
private fun BookingBar(
    tour: TourDto,
    isAddingToCart: Boolean,
    isInCart: Boolean,
    onAddToCart: () -> Unit,
    onOpenCart: () -> Unit
) {
    val available = tour.available != false

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isInCart -> "Уже в корзине"
                            available -> "Цена за тур"
                            else -> "Бронирование недоступно"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tour.price.asRub(tour.currency),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (available) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 1.dp)
                    )
                }

                if (isInCart) {
                    Surface(
                        onClick = onOpenCart,
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Row(
                            modifier = Modifier
                                .height(50.dp)
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Открыть корзину",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onOpenCart,
                        modifier = Modifier.size(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingCart,
                                contentDescription = "Открыть корзину",
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        onClick = onAddToCart,
                        enabled = available && !isAddingToCart,
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (available) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (available) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .height(50.dp)
                                .padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isAddingToCart) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Добавляем…",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            } else {
                                if (available) {
                                    Icon(
                                        imageVector = Icons.Outlined.ShoppingCart,
                                        contentDescription = null,
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = if (available) "В корзину" else "Мест нет",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ----------------------------------------------------------------------- SHARE */

private fun shareTour(context: Context, tour: TourDto, destinationName: String?) {
    val title = GotravelText.tourTitle(tour.title) ?: "Тур"
    val text = buildList {
        add(title)
        GotravelText.cityRu(destinationName?.takeIf { it.isNotBlank() })
            ?.let { add("Направление: $it") }
        tour.durationDays?.takeIf { it > 0 }?.let { add(daysRu(it)) }
        tour.startDate?.let { start ->
            add("Даты: ${start.asDate()} — ${tour.endDate.asDate()}")
        }
        add("Цена: ${tour.price.asRub(tour.currency)}")
        add(GotravelText.localizeCatalogText(tour.description).orEmpty())
        tour.id?.takeIf { it.isNotBlank() }?.let { add(GotravelDeepLink.tourUrl(it)) }
        add("Смотрю в GoTravel")
    }.filter { it.isNotBlank() }.joinToString("\n")

    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    try {
        context.startActivity(Intent.createChooser(sendIntent, "Поделиться туром"))
    } catch (_: Exception) {
        // На устройстве без приложений «Поделиться» просто ничего не делаем.
    }
}
