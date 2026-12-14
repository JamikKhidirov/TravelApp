package com.example.gotravel.hub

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.gotravel.GotravelRoute
import com.example.gotravel.common.GotravelHeroSkeleton

/**
 * Главный экран GoTravel.
 *
 * Современный «дашборд»: градиентный герой со статусом сервера,
 * плитки разделов и быстрый переход в любой сценарий.
 * Кнопка X (слева сверху) закрывает отдельную активити мини-приложения.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubScreen(
    navController: NavHostController,
    onClose: () -> Unit,
    viewModel: HubViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val tiles = listOf(
        HubTile(
            title = "Направления",
            subtitle = "Города и страны",
            icon = Icons.Default.Public,
            gradient = listOf(Color(0xFF0F8F8B), Color(0xFF38BDF8)),
            onClick = { navController.navigate(GotravelRoute.Destinations) }
        ),
        HubTile(
            title = "Туры",
            subtitle = "Готовые путешествия",
            icon = Icons.Default.Luggage,
            gradient = listOf(Color(0xFF3B6FE0), Color(0xFF8B5CF6)),
            onClick = { navController.navigate(GotravelRoute.Tours()) }
        ),
        HubTile(
            title = "Билеты",
            subtitle = "Самолёт · поезд · автобус",
            icon = Icons.Default.Flight,
            gradient = listOf(Color(0xFFFF6B5E), Color(0xFFFFB86B)),
            onClick = { navController.navigate(GotravelRoute.Tickets) }
        ),
        HubTile(
            title = "Корзина",
            subtitle = "Оформление заказа",
            icon = Icons.Default.ShoppingCart,
            gradient = listOf(Color(0xFF0EA5E9), Color(0xFF22D3EE)),
            onClick = { navController.navigate(GotravelRoute.Cart) }
        ),
        HubTile(
            title = "Заказы",
            subtitle = "Мои поездки",
            icon = Icons.Default.ReceiptLong,
            gradient = listOf(Color(0xFF10B981), Color(0xFF84CC16)),
            onClick = { navController.navigate(GotravelRoute.Orders) }
        ),
        HubTile(
            title = if (uiState.isAuthorized) "Профиль" else "Вход",
            subtitle = if (uiState.isAuthorized) "Сессии и безопасность" else "Регистрация за минуту",
            icon = if (uiState.isAuthorized) Icons.Default.Security else Icons.Default.Person,
            gradient = listOf(Color(0xFF64748B), Color(0xFF334155)),
            onClick = {
                navController.navigate(
                    if (uiState.isAuthorized) GotravelRoute.Security else GotravelRoute.Auth
                )
            }
        )
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "GoTravel",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Закрыть",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        if (uiState.isCheckingServer) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Обновить",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                if (uiState.isCheckingServer && uiState.serverStatus == null) {
                    GotravelHeroSkeleton()
                } else {
                    HeroCard(
                        uiState = uiState,
                        onRetry = viewModel::refresh
                    )
                }
            }

            item {
                Text(
                    text = "Разделы",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(tiles.chunked(2)) { rowTiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowTiles.forEach { tile ->
                        HubTileCard(
                            tile = tile,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowTiles.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroCard(
    uiState: HubUiState,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0F8F8B), Color(0xFF3B6FE0))
                )
            )
            .clickable(onClick = onRetry)
            .padding(20.dp)
    ) {
        Column {
            Text(
                text = "Куда отправимся?",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Направления, туры и билеты в одном приложении",
                color = Color.White.copy(alpha = 0.82f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(Modifier.height(16.dp))

            val connected = uiState.serverStatus != null && uiState.serverError == null
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    uiState.serverError != null -> Color(0xFFFECACA)
                                    connected -> Color(0xFF4ADE80)
                                    else -> Color.White.copy(alpha = 0.7f)
                                }
                            )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            connected -> "Сервер онлайн" +
                                (uiState.sourcesCount?.let { " · источников: $it" } ?: "")
                            uiState.serverError != null -> "Нет связи с сервером"
                            else -> "Проверяем соединение…"
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            if (uiState.serverError != null) {
                Text(
                    text = uiState.serverError,
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun HubTileCard(
    tile: HubTile,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(128.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(tile.gradient))
            .clickable(onClick = tile.onClick)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tile.icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Column {
                Text(
                    text = tile.title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tile.subtitle,
                    color = Color.White.copy(alpha = 0.82f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1
                )
            }
        }
    }
}

private data class HubTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val gradient: List<Color>,
    val onClick: () -> Unit
)
