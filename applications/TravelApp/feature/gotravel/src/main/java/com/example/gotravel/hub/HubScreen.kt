package com.example.gotravel.hub

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.gotravel.GotravelRoute
import com.example.network.gotravel.GotravelConfig

/**
 * Меню фичи — единственный экран, который видно сразу после перехода
 * по роуту GotravelRoot. Отсюда открываются все остальные экраны.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubScreen(
    navController: NavHostController,
    onClose: () -> Unit,
    viewModel: HubViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val items = listOf(
        HubItem(
            title = "Вход и регистрация",
            subtitle = "POST /auth/register · /auth/login",
            icon = Icons.Default.Person,
            onClick = { navController.navigate(GotravelRoute.Auth) }
        ),
        HubItem(
            title = "Направления",
            subtitle = "GET /destinations · /destinations/search",
            icon = Icons.Default.Public,
            onClick = { navController.navigate(GotravelRoute.Destinations) }
        ),
        HubItem(
            title = "Туры",
            subtitle = "GET /tours · /tours/search · /tours/{id}",
            icon = Icons.Default.Luggage,
            onClick = { navController.navigate(GotravelRoute.Tours()) }
        ),
        HubItem(
            title = "Билеты",
            subtitle = "GET /tickets · самолёт / поезд / автобус",
            icon = Icons.Default.Flight,
            onClick = { navController.navigate(GotravelRoute.Tickets) }
        ),
        HubItem(
            title = "Корзина",
            subtitle = "GET /cart · POST /cart/checkout",
            icon = Icons.Default.ShoppingCart,
            onClick = { navController.navigate(GotravelRoute.Cart) }
        ),
        HubItem(
            title = "Заказы",
            subtitle = "GET /orders · POST /orders/{id}/cancel",
            icon = Icons.Default.ReceiptLong,
            onClick = { navController.navigate(GotravelRoute.Orders) }
        ),
        HubItem(
            title = "Профиль и безопасность",
            subtitle = "GET /auth/profile · /auth/sessions · /auth/devices",
            icon = Icons.Default.Security,
            onClick = { navController.navigate(GotravelRoute.Security) }
        )
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        topBar = {
            TopAppBar(
                title = { Text("GoTravel API", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть")
                    }
                },
                actions = {
                    if (uiState.isCheckingServer) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(end = 16.dp)
                                .size(20.dp),
                            strokeWidth = 2.dp
                        )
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
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ServerCard(
                    uiState = uiState,
                    onRetry = viewModel::refresh
                )
            }

            item {
                Text(
                    text = if (uiState.isAuthorized) "Вы вошли в аккаунт" else "Вы не авторизованы",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (uiState.isAuthorized) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            items(items) { item ->
                HubRow(item)
            }
        }
    }
}

@Composable
private fun ServerCard(
    uiState: HubUiState,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        onClick = onRetry
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Сервер",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = GotravelConfig.baseUrl,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            when {
                uiState.serverError != null -> Text(
                    text = "❌ ${uiState.serverError}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )

                uiState.serverStatus != null -> Text(
                    text = "✅ /health: ${uiState.serverStatus}" +
                        (uiState.sourcesCount?.let { " · источников: $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )

                else -> Text(
                    text = "Проверяем…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "Нажмите, чтобы проверить снова",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun HubRow(item: HubItem) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = item.onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 17.sp
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class HubItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)
