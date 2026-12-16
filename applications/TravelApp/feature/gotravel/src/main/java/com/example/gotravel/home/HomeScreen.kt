package com.example.gotravel.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.gotravel.GotravelRoute
import com.example.gotravel.common.shimmer
import com.example.gotravel.components.DestinationPosterCard
import com.example.gotravel.components.TicketGlowCard
import com.example.gotravel.components.TourPosterCard

/**
 * Главная GoTravel — полноценная лента, а не экран-меню.
 *
 * Сверху градиентный герой с поиском, дальше направления, туры и билеты,
 * которые подгружаются с сервера и показывают обложки через Coil.
 */
@Composable
fun HomeScreen(
    navController: NavHostController,
    onClose: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val initialLoading = uiState.isLoading &&
        uiState.destinations.isEmpty() &&
        uiState.tours.isEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            HomeTopBar(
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
            if (initialLoading) {
                HomeHeroSkeleton()
            } else {
                HomeHero(
                    onSearch = { navController.navigate(GotravelRoute.Destinations) },
                    onDestinations = { navController.navigate(GotravelRoute.Destinations) },
                    onTours = { navController.navigate(GotravelRoute.Tours()) },
                    onTickets = { navController.navigate(GotravelRoute.Tickets) }
                )
            }
        }

        if (uiState.error != null) {
            item {
                FeedErrorBanner(
                    message = uiState.error.orEmpty(),
                    onRetry = viewModel::refresh
                )
            }
        }

        item {
            FeedSectionHeader(
                title = "Направления",
                action = "Все",
                onAction = { navController.navigate(GotravelRoute.Destinations) }
            )
        }

        item {
            when {
                initialLoading -> DestinationShimmerRow()

                uiState.destinations.isNotEmpty() -> LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = uiState.destinations) { destination ->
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
            FeedSectionHeader(
                title = "Туры",
                action = "Все",
                onAction = { navController.navigate(GotravelRoute.Tours()) }
            )
        }

        if (initialLoading) {
            repeat(3) {
                item { TourShimmerCard() }
            }
        } else if (uiState.tours.isEmpty()) {
            item { FeedEmptyHint("Туры скоро появятся") }
        } else {
            items(items = uiState.tours) { tour ->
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
            FeedSectionHeader(
                title = "Билеты",
                action = "Все",
                onAction = { navController.navigate(GotravelRoute.Tickets) }
            )
        }

        item {
            when {
                initialLoading -> TicketShimmerRow()

                uiState.tickets.isNotEmpty() -> LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = uiState.tickets) { ticket ->
                        TicketGlowCard(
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
private fun HomeTopBar(
    isAuthorized: Boolean,
    onClose: () -> Unit,
    onProfile: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Public,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "GoTravel",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 22.sp
            )
            Text(
                text = "Путешествия без границ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(onClick = onProfile),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = if (isAuthorized) "Профиль" else "Войти",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(21.dp)
            )
        }

        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Закрыть",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HomeHero(
    onSearch: () -> Unit,
    onDestinations: () -> Unit,
    onTours: () -> Unit,
    onTickets: () -> Unit
) {
    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF0F8F8B),
                        Color(0xFF3B6FE0),
                        Color(0xFF8B5CF6)
                    )
                )
            )
            .padding(20.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Куда отправимся?",
                        color = Color.White,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Найдём туры, билеты и впечатления",
                        color = Color.White.copy(alpha = 0.84f),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Flight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(27.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onSearch),
                shape = RoundedCornerShape(20.dp),
                color = Color.White.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Город, тур или билет",
                        color = Color.White.copy(alpha = 0.94f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroQuickChip(text = "Направления", onClick = onDestinations)
                HeroQuickChip(text = "Туры", onClick = onTours)
                HeroQuickChip(text = "Билеты", onClick = onTickets)
            }
        }
    }
}

@Composable
private fun HeroQuickChip(
    text: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.18f),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun FeedSectionHeader(
    title: String,
    action: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 10.dp, top = 22.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onAction) {
            Text(
                text = action,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun FeedEmptyHint(text: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun FeedErrorBanner(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.errorContainer
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onRetry) {
                Text("Повторить", color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
}

@Composable
private fun TravelCta(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFFF6B5E), Color(0xFFFFB86B))
                )
            )
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Соберите идеальное путешествие",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Туры на любой вкус и бюджет",
                    color = Color.White.copy(alpha = 0.86f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = Color.White
            )
        }
    }
}

@Composable
private fun HomeHeroSkeleton() {
    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(228.dp)
            .clip(RoundedCornerShape(28.dp))
            .shimmer(RoundedCornerShape(28.dp))
    )
}

@Composable
private fun DestinationShimmerRow() {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(4) {
            item {
                Box(
                    modifier = Modifier
                        .width(184.dp)
                        .height(232.dp)
                        .shimmer(RoundedCornerShape(24.dp))
                )
            }
        }
    }
}

@Composable
private fun TourShimmerCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .height(198.dp)
            .shimmer(RoundedCornerShape(24.dp))
    )
}

@Composable
private fun TicketShimmerRow() {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(3) {
            item {
                Box(
                    modifier = Modifier
                        .width(252.dp)
                        .height(150.dp)
                        .shimmer(RoundedCornerShape(24.dp))
                )
            }
        }
    }
}
