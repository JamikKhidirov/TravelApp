package com.example.gotravel.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Luggage
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gotravel.GotravelRoute
import com.example.gotravel.common.GotravelBottomBarHeight
import com.example.gotravel.common.pressScaleClickable

/**
 * Нижняя навигация мини-приложения: белая панель с тонким разделителем,
 * активный раздел подсвечивается синим и пружинящей пилюлей под иконкой.
 *
 * Панель плавающая: она лежит поверх контента и плавно уезжает вниз при
 * скролле, не меняя размеры экрана. Разделы: Главная, Туры, Билеты,
 * Корзина, Профиль.
 */
@Composable
fun GotravelBottomBar(
    currentRoute: GotravelRoute?,
    onSelect: (GotravelRoute) -> Unit
) {
    val items = remember {
        listOf(
            BottomItem(
                route = GotravelRoute.Home,
                label = "Главная",
                icon = Icons.Outlined.Home,
                selectedIcon = Icons.Filled.Home
            ),
            BottomItem(
                route = GotravelRoute.Tours(),
                label = "Туры",
                icon = Icons.Outlined.Luggage,
                selectedIcon = Icons.Filled.Luggage
            ),
            BottomItem(
                route = GotravelRoute.Tickets(),
                label = "Билеты",
                icon = Icons.Outlined.Flight,
                selectedIcon = Icons.Filled.Flight
            ),
            BottomItem(
                route = GotravelRoute.Cart,
                label = "Корзина",
                icon = Icons.Outlined.ShoppingCart,
                selectedIcon = Icons.Filled.ShoppingCart
            ),
            BottomItem(
                route = GotravelRoute.Security,
                label = "Профиль",
                icon = Icons.Outlined.Person,
                selectedIcon = Icons.Filled.Person
            )
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(GotravelBottomBarHeight)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    BottomBarButton(
                        item = item,
                        selected = isSelected(currentRoute, item.route),
                        onClick = { onSelect(item.route) },
                        modifier = Modifier.weight(1f)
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        label = "bottomItemColor"
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0f)
        },
        label = "bottomItemPill"
    )
    val pillWidth by animateDpAsState(
        targetValue = if (selected) 52.dp else 42.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "bottomItemPillWidth"
    )

    Column(
        modifier = modifier
            .height(56.dp)
            .semantics { this.selected = selected }
            .pressScaleClickable(
                onClick = onClick,
                pressedScale = 0.92f,
                shape = RoundedCornerShape(16.dp),
                role = Role.Tab
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(pillWidth)
                .height(28.dp)
                .background(pillColor, RoundedCornerShape(50)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (selected) item.selectedIcon else item.icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
        }
        Text(
            text = item.label,
            color = contentColor,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}

private fun isSelected(current: GotravelRoute?, route: GotravelRoute): Boolean =
    when (route) {
        is GotravelRoute.Home -> current is GotravelRoute.Home
        is GotravelRoute.Tours -> current is GotravelRoute.Tours
        is GotravelRoute.Tickets -> current is GotravelRoute.Tickets
        is GotravelRoute.Cart -> current is GotravelRoute.Cart
        is GotravelRoute.Security -> current is GotravelRoute.Security
        else -> false
    }

private data class BottomItem(
    val route: GotravelRoute,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)
