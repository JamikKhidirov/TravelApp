package com.example.gotravel.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.uikit.uicomponents.buttons.MainButton

/*
 * Одинаковые состояния для всех экранов фичи:
 * загрузка, ошибка, пустой список, «нужен вход».
 * Так пользователь везде видит один и тот же язык интерфейса.
 */

@Composable
fun FullScreenLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun FullScreenMessage(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontSize = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (actionText != null && onAction != null) {
            MainButton(
                textButton = actionText,
                onClickButton = onAction,
                modifier = Modifier.padding(top = 20.dp)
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
        icon = Icons.Default.CloudOff,
        title = "Не удалось загрузить",
        subtitle = message,
        actionText = "Повторить",
        onAction = onRetry,
        modifier = modifier
    )
}

@Composable
fun EmptyState(
    title: String = "Пока пусто",
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    FullScreenMessage(
        icon = Icons.Default.SearchOff,
        title = title,
        subtitle = subtitle,
        modifier = modifier
    )
}

@Composable
fun LoginRequiredState(
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FullScreenMessage(
        icon = Icons.Default.Lock,
        title = "Нужен вход",
        subtitle = "Этот раздел доступен после входа в аккаунт. " +
            "Зарегистрируйтесь — сервер сразу выдаст токен.",
        actionText = "Войти",
        onAction = onLoginClick,
        modifier = modifier
    )
}
