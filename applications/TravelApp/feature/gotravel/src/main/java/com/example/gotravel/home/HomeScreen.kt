package com.example.gotravel.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.gotravel.GotravelRoute
import com.example.gotravel.common.GotravelAccents
import com.example.gotravel.common.GotravelErrorBanner
import com.example.gotravel.common.SectionHeader
import com.example.gotravel.common.pressScaleClickable
import com.example.gotravel.common.rememberPressScale
import com.example.gotravel.common.shimmer
import com.example.gotravel.components.DestinationPosterCard
import com.example.gotravel.components.TicketPreviewCard
import com.example.gotravel.components.TourPosterCard

/**
 * Главная GoTravel в стиле Ozon Travel: крупный поиск, плитки сервисов,
 * подборки направлений, туров и билетов с обложками из Coil.
 */
@Composable
fun HomeScreen(
    navController: NavHostController,
    onClose: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.syncAuth() }

    val initialLoading = uiState.isLoading &&
        uiState.destinations.isEmpty() &&
        uiState.tours.isEmpty() &&
        uiState.tickets.isEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            HomeHeader(
                isAuthorized = uiState.isAuthorized,
                onClose = onClose,
                onProfile = {
                    navController.navigate(
                        if (uiState.isAuthorized) GotravelRoute.Security else GotravelRoute.Auth
                    ) {
                        launchSingleTop = true
                    }
                }
            )
        }

        item {
            HomeSearchBlock(
                onSearch = { navController.navigate(GotravelRoute.Destinations) }
            )
        }

        item {
            ServiceTiles(
                onTours = { navController.navigate(GotravelRoute.Tours()) },
                onTickets = { navController.navigate(GotravelRoute.Tickets) },
                onDestinations = { navController.navigate(GotravelRoute.Destinations) },
                onCart = { navController.navigate(GotravelRoute.Cart) }
            )
        }

        if (uiState.error != null) {
            item {
                GotravelErrorBanner(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::refresh,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        item {
            SectionHeader(
                title = "Направления",
                actionText = "Все",
                onAction = { navController.navigate(GotravelRoute.Destinations) }
            )
        }

        item {
            when {
                initialLoading -> PosterRowShimmer(count = 3, width = 176, height = 220)

                uiState.destinations.isNotEmpty() -> LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.destinations,
                        key = { it.id ?: it.hashCode().toString() }
                    ) { destination ->
                        DestinationPosterCard(
                            destination = destination,
                            onClick = {
                                navController.navigate(
                                    GotravelRoute.Tours(
                                        destinationId = destination.id,
                                        city = destination.city ?: destination.name
                                    )
                                )
                            }
                        )
                    }
                }

                else -> FeedEmptyHint("Направления появятся после синхронизации каталога")
            }
        }

        item {
            SectionHeader(
                title = "Туры",
                subtitle = "Подборка для вдохновения",
                actionText = "Все",
                onAction = { navController.navigate(GotravelRoute.Tours()) }
            )
        }

        if (initialLoading) {
            repeat(2) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .height(286.dp)
                            .shimmer(RoundedCornerShape(20.dp))
                    )
                }
            }
        } else if (uiState.tours.isEmpty()) {
            item { FeedEmptyHint("Туры скоро появятся") }
        } else {
            items(
                items = uiState.tours,
                key = { it.id ?: it.hashCode().toString() }
            ) { tour ->
                TourPosterCard(
                    tour = tour,
                    onClick = {
                        tour.id?.let { navController.navigate(GotravelRoute.TourDetail(it)) }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        item {
            SectionHeader(
                title = "Билеты",
                subtitle = "Самолёты, поезда и автобусы",
                actionText = "Все",
                onAction = { navController.navigate(GotravelRoute.Tickets) }
            )
        }

        item {
            when {
                initialLoading -> PosterRowShimmer(count = 3, width = 256, height = 158)

                uiState.tickets.isNotEmpty() -> LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = uiState.tickets,
                        key = { it.id ?: it.hashCode().toString() }
                    ) { ticket ->
                        TicketPreviewCard(
                            ticket = ticket,
                            onClick = { navController.navigate(GotravelRoute.Tickets) }
                        )
                    }
                }

                else -> FeedEmptyHint("Билеты появятся после синхронизации")
            }
        }

        item {
            TravelCta(
                onClick = { navController.navigate(GotravelRoute.Tours()) }
            )
        }
    }
}

@Composable
private fun HomeHeader(
    isAuthorized: Boolean,
    onClose: () -> Unit,
    onProfile: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 6.dp, top = 10.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.NearMe,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "GoTravel",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Туры и билеты онлайн",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = onProfile,
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            if (isAuthorized) GotravelAccents.Green else Color.Transparent,
                            CircleShape
                        )
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp)
                )
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = if (isAuthorized) "Профиль" else "Войти",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Закрыть",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HomeSearchBlock(
    onSearch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp)
    ) {
        Text(
            text = "Куда отправимся?",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Найдём туры, билеты и впечатления",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )

        val searchInteraction = remember { MutableInteractionSource() }
        val searchScale = rememberPressScale(searchInteraction, pressedScale = 0.985f)
        Surface(
            onClick = onSearch,
            interactionSource = searchInteraction,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .graphicsLayer {
                    scaleX = searchScale
                    scaleY = searchScale
                },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Город, тур или билет",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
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

@Composable
private fun ServiceTiles(
    onTours: () -> Unit,
    onTickets: () -> Unit,
    onDestinations: () -> Unit,
    onCart: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ServiceTile(
            label = "Туры",
            icon = Icons.Outlined.Luggage,
            tint = GotravelAccents.Blue,
            background = GotravelAccents.BlueSoft,
            onClick = onTours,
            modifier = Modifier.weight(1f)
        )
        ServiceTile(
            label = "Билеты",
            icon = Icons.Outlined.Flight,
            tint = GotravelAccents.Pink,
            background = GotravelAccents.PinkSoft,
            onClick = onTickets,
            modifier = Modifier.weight(1f)
        )
        ServiceTile(
            label = "Направления",
            icon = Icons.Outlined.Public,
            tint = GotravelAccents.Violet,
            background = GotravelAccents.VioletSoft,
            onClick = onDestinations,
            modifier = Modifier.weight(1f)
        )
        ServiceTile(
            label = "Корзина",
            icon = Icons.Outlined.ShoppingCart,
            tint = GotravelAccents.Green,
            background = GotravelAccents.GreenSoft,
            onClick = onCart,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ServiceTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    background: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .pressScaleClickable(
                onClick = onClick,
                pressedScale = 0.94f,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .background(background, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 7.dp)
        )
    }
}

@Composable
private fun FeedEmptyHint(text: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun TravelCta(
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction, pressedScale = 0.985f)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 26.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF005BFF),
                            Color(0xFF2E7BFF),
                            Color(0xFF5B9BFF)
                        )
                    )
                )
        ) {
            // Мягкие декоративные круги для глубины баннера.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 28.dp, y = (-30).dp)
                    .size(136.dp)
                    .background(Color.White.copy(alpha = 0.10f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 36.dp, y = 46.dp)
                    .size(112.dp)
                    .background(Color.White.copy(alpha = 0.08f), CircleShape)
            )
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "Соберите идеальное путешествие",
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    text = "Туры на любой вкус и бюджет — от коротких поездок до больших приключений.",
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Surface(
                    modifier = Modifier.padding(top = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.onPrimary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Смотреть туры",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(6.dp))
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

@Composable
private fun PosterRowShimmer(
    count: Int,
    width: Int,
    height: Int
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(count) {
            item {
                Box(
                    modifier = Modifier
                        .width(width.dp)
                        .height(height.dp)
                        .shimmer(RoundedCornerShape(20.dp))
                )
            }
        }
    }
}
