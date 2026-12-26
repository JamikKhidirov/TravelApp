package com.example.gotravel.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/*
 * Состояния экранов GoTravel: загрузка, ошибка, пустой список, «нужен вход».
 * Визуально это цветная иконка-плитка, заголовок, подпись и синяя кнопка.
 */

@Composable
fun FullScreenLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp
        )
    }
}

@Composable
fun FullScreenMessage(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconBackground: Color = MaterialTheme.colorScheme.primaryContainer
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconTile(
            icon = icon,
            tint = iconTint,
            background = iconBackground,
            size = 84.dp,
            iconSize = 38.dp,
            shape = RoundedCornerShape(26.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 18.dp)
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .widthIn(max = 320.dp)
            )
        }
        if (actionText != null && onAction != null) {
            GotravelPrimaryButton(
                text = actionText,
                onClick = onAction,
                modifier = Modifier
                    .padding(top = 22.dp)
                    .widthIn(min = 180.dp)
            )
        }
    }
}

@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    FullScreenMessage(
        icon = Icons.Outlined.CloudOff,
        title = "Не удалось загрузить",
        subtitle = message,
        actionText = "Повторить",
        onAction = onRetry,
        modifier = modifier
    )
}

@Composable
fun EmptyState(
    title: String = "Ничего нет",
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    FullScreenMessage(
        icon = Icons.Outlined.SearchOff,
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        iconTint = MaterialTheme.colorScheme.primary,
        iconBackground = MaterialTheme.colorScheme.primaryContainer
    )
}

@Composable
fun LoginRequiredState(
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FullScreenMessage(
        icon = Icons.Outlined.Lock,
        title = "Нужен вход",
        subtitle = "Войдите в аккаунт GoTravel, чтобы бронировать туры, " +
            "управлять корзиной и видеть свои заказы.",
        actionText = "Войти",
        onAction = onLoginClick,
        modifier = modifier
    )
}
