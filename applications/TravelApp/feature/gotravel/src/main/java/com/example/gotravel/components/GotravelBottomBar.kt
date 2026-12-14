package com.example.gotravel.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gotravel.GotravelRoute

/**
 * Нижняя навигация мини-приложения — «плавающая» капсула, как в современных
 * travel-приложениях. Выбранная вкладка подсвечивается градиентной пилюлей,
 * а иконка плавно увеличивается.
 *
 * Пять вкладок: главная, туры, билеты, корзина, профиль.
 * Направления открываются с главной, а также доступны по поиску.
 */
@Composable
fun GotravelBottomBar(
    currentRoute: GotravelRoute?,
    onSelect: (GotravelRoute) -> Unit
) {
    val items = listOf(
        BottomItem(GotravelRoute.Home, "Главная", Icons.Default.Home),
        BottomItem(GotravelRoute.Tours(), "Туры", Icons.Default.Luggage),
        BottomItem(GotravelRoute.Tickets, "Билеты", Icons.Default.Flight),
        BottomItem(GotravelRoute.Cart, "Корзина", Icons.Default.ShoppingCart),
        BottomItem(GotravelRoute.Security, "Профиль", Icons.Default.Person)
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 6.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 14.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    BottomBarButton(
                        item = item,
                        selected = isSelected(currentRoute, item.route),
                        onClick = { onSelect(item.route) }
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBarButton(
    item: BottomItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        label = "bottomIconScale"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "bottomLabelColor"
    )
    val pillHeight by animateDpAsState(
        targetValue = if (selected) 38.dp else 30.dp,
        label = "bottomPillHeight"
    )

    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .width(62.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .height(pillHeight)
                .width(if (selected) 52.dp else 40.dp)
                .clip(CircleShape)
                .background(
                    if (selected) {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    } else {
                        Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .size(21.dp)
                    .scale(iconScale)
            )
        }

        Text(
            text = item.label,
            color = labelColor,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

private fun isSelected(current: GotravelRoute?, route: GotravelRoute): Boolean =
    when (route) {
        GotravelRoute.Home -> current is GotravelRoute.Home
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
