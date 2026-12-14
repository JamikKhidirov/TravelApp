package com.example.gotravel.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gotravel.GotravelRoute

/**
 * Нижняя навигация мини-приложения — как в современных travel-приложениях.
 * Пять вкладок: главная, туры, билеты, корзина, профиль.
 * Направления открываются с главной, а также доступны по поиску.
 */
@Composable
fun GotravelBottomBar(
    currentRoute: GotravelRoute?,
    onSelect: (GotravelRoute) -> Unit
) {
    val items = listOf(
        BottomItem(GotravelRoute.Hub, "Главная", Icons.Default.Home),
        BottomItem(GotravelRoute.Tours(), "Туры", Icons.Default.Luggage),
        BottomItem(GotravelRoute.Tickets, "Билеты", Icons.Default.Flight),
        BottomItem(GotravelRoute.Cart, "Корзина", Icons.Default.ShoppingCart),
        BottomItem(GotravelRoute.Security, "Профиль", Icons.Default.Person)
    )

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    ) {
        items.forEach { item ->
            val selected = isSelected(currentRoute, item.route)
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(item.route) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(text = item.label, fontSize = 11.sp)
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

private fun isSelected(current: GotravelRoute?, route: GotravelRoute): Boolean =
    when (route) {
        GotravelRoute.Hub -> current is GotravelRoute.Hub
        GotravelRoute.Tours -> current is GotravelRoute.Tours
        GotravelRoute.Tickets -> current is GotravelRoute.Tickets
        GotravelRoute.Cart -> current is GotravelRoute.Cart
        GotravelRoute.Security -> current is GotravelRoute.Security
        else -> false
    }

private data class BottomItem(
    val route: GotravelRoute,
    val label: String,
    val icon: ImageVector
)
